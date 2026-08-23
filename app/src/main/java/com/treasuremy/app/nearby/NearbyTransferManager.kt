package com.treasuremy.app.nearby

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File

private const val SERVICE_ID = "com.treasuremy.app.nearby"
private val STRATEGY = Strategy.P2P_STAR

sealed class NearbyState {
    data object Idle : NearbyState()
    data object Advertising : NearbyState()
    data object Discovering : NearbyState()
    data class Connecting(val endpointName: String) : NearbyState()
    data class Connected(val endpointName: String) : NearbyState()
    data class Transferring(val bytesTransferred: Long, val totalBytes: Long) : NearbyState()
    data class Completed(val receivedFile: File?) : NearbyState()
    data class Error(val message: String) : NearbyState()
}

class NearbyTransferManager(private val context: Context) {

    private val connectionsClient = Nearby.getConnectionsClient(context)

    /** Mode envoi : annonce l'appareil, accepte la première connexion, envoie [zipFile]. */
    fun startSending(zipFile: File, endpointName: String): Flow<NearbyState> = callbackFlow {
        val payloadCallback = object : PayloadCallback() {
            override fun onPayloadReceived(endpointId: String, payload: Payload) = Unit
            override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
                when (update.status) {
                    PayloadTransferUpdate.Status.IN_PROGRESS ->
                        trySend(NearbyState.Transferring(update.bytesTransferred, update.totalBytes))
                    PayloadTransferUpdate.Status.SUCCESS -> trySend(NearbyState.Completed(zipFile))
                    PayloadTransferUpdate.Status.FAILURE ->
                        trySend(NearbyState.Error("Échec du transfert"))
                    PayloadTransferUpdate.Status.CANCELED ->
                        trySend(NearbyState.Error("Transfert annulé"))
                }
            }
        }

        val connectionCallback = object : ConnectionLifecycleCallback() {
            override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
                trySend(NearbyState.Connecting(info.endpointName))
                connectionsClient.acceptConnection(endpointId, payloadCallback)
            }

            override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
                if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                    trySend(NearbyState.Connected(endpointName))
                    connectionsClient.sendPayload(endpointId, Payload.fromFile(zipFile))
                } else {
                    trySend(NearbyState.Error("Connexion refusée"))
                }
            }

            override fun onDisconnected(endpointId: String) = Unit
        }

        connectionsClient.startAdvertising(
            endpointName,
            SERVICE_ID,
            connectionCallback,
            AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        ).addOnSuccessListener {
            trySend(NearbyState.Advertising)
        }.addOnFailureListener {
            trySend(NearbyState.Error(it.message ?: "Impossible de démarrer l'envoi"))
        }

        awaitClose { connectionsClient.stopAdvertising(); connectionsClient.stopAllEndpoints() }
    }

    /** Mode réception : découvre les émetteurs à proximité, se connecte, reçoit un fichier dans [saveDir]. */
    fun startReceiving(saveDir: File, endpointName: String): Flow<NearbyState> = callbackFlow {
        val payloadCallback = object : PayloadCallback() {
            override fun onPayloadReceived(endpointId: String, payload: Payload) {
                if (payload.type != Payload.Type.FILE) return
                val uri = payload.asFile()?.asUri() ?: return
                runCatching {
                    val destFile = File(saveDir, "received_${System.currentTimeMillis()}.zip")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    trySend(NearbyState.Completed(destFile))
                }.onFailure { trySend(NearbyState.Error(it.message ?: "Échec de la réception")) }
            }

            override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
                if (update.status == PayloadTransferUpdate.Status.IN_PROGRESS) {
                    trySend(NearbyState.Transferring(update.bytesTransferred, update.totalBytes))
                }
            }
        }

        val connectionCallback = object : ConnectionLifecycleCallback() {
            override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
                connectionsClient.acceptConnection(endpointId, payloadCallback)
            }

            override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
                if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                    trySend(NearbyState.Connected(endpointName))
                }
            }

            override fun onDisconnected(endpointId: String) = Unit
        }

        val discoveryCallback = object : EndpointDiscoveryCallback() {
            override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
                trySend(NearbyState.Connecting(info.endpointName))
                connectionsClient.requestConnection(endpointName, endpointId, connectionCallback)
            }

            override fun onEndpointLost(endpointId: String) = Unit
        }

        connectionsClient.startDiscovery(
            SERVICE_ID,
            discoveryCallback,
            DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        ).addOnSuccessListener {
            trySend(NearbyState.Discovering)
        }.addOnFailureListener {
            trySend(NearbyState.Error(it.message ?: "Impossible de démarrer la réception"))
        }

        awaitClose { connectionsClient.stopDiscovery(); connectionsClient.stopAllEndpoints() }
    }

    fun stop() {
        connectionsClient.stopAllEndpoints()
    }
}
