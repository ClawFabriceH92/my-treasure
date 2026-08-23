package com.treasuremy.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.treasuremy.app.nearby.NearbyState
import com.treasuremy.app.util.formatBytes

@Composable
fun ReceivingScreen(state: NearbyState?, onCancel: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Text("Mode réception", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(24.dp))
        when (state) {
            null, NearbyState.Idle -> Text("Initialisation…")
            NearbyState.Discovering -> {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("Recherche d'un émetteur à proximité…")
            }
            is NearbyState.Connecting -> Text("Connexion à ${state.endpointName}…")
            is NearbyState.Connected -> Text("Connecté à ${state.endpointName}, en attente du fichier…")
            is NearbyState.Transferring -> {
                Text("Réception en cours : ${formatBytes(state.bytesTransferred)} / ${formatBytes(state.totalBytes)}")
            }
            is NearbyState.Completed -> {
                Text("Fichier reçu : ${state.receivedFile?.name ?: "inconnu"}")
            }
            is NearbyState.Error -> Text("Erreur : ${state.message}")
            NearbyState.Advertising -> Text("En attente d'un pair…")
        }
        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Arrêter")
        }
    }
}
