package com.treasuremy.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.FileProvider
import com.treasuremy.app.export.ExportProgress
import com.treasuremy.app.ui.BackupViewModel
import com.treasuremy.app.ui.Screen
import com.treasuremy.app.ui.screens.ConfigScreen
import com.treasuremy.app.ui.screens.ProgressScreen
import com.treasuremy.app.ui.screens.ReceivingScreen
import com.treasuremy.app.ui.screens.ResultScreen
import com.treasuremy.app.ui.theme.TreasureMyTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BackupViewModel by viewModels()

    private var pendingAction: (() -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        pendingAction?.invoke()
        pendingAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TreasureMyTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TreasureMyApp(
                        viewModel = viewModel,
                        onRequestExportPermissions = { action ->
                            pendingAction = action
                            permissionLauncher.launch(viewModel.requiredPermissions())
                        },
                        onRequestNearbyPermissions = { action ->
                            pendingAction = action
                            permissionLauncher.launch(viewModel.nearbyPermissions())
                        },
                        onShare = { result ->
                            val uri = FileProvider.getUriForFile(
                                this, "$packageName.fileprovider", result.zipFile
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/zip"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(intent, "Partager la sauvegarde"))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TreasureMyApp(
    viewModel: BackupViewModel,
    onRequestExportPermissions: (() -> Unit) -> Unit,
    onRequestNearbyPermissions: (() -> Unit) -> Unit,
    onShare: (com.treasuremy.app.model.ExportResult) -> Unit
) {
    val screen by viewModel.screen.collectAsState()
    val configState by viewModel.configState.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val nearbyState by viewModel.nearbyState.collectAsState()

    Scaffold { _ ->
        Surface(modifier = Modifier.fillMaxSize()) {
            when (val current = screen) {
                Screen.Config -> ConfigScreen(
                    state = configState,
                    onToggleSource = viewModel::toggleSource,
                    onMaxSizeChange = viewModel::setMaxSize,
                    onOutputFormatChange = viewModel::setOutputFormat,
                    onEncryptChange = viewModel::setEncrypt,
                    onPasswordChange = viewModel::setPassword,
                    onSessionNameChange = viewModel::setSessionName,
                    onExport = { onRequestExportPermissions { viewModel.startExport() } },
                    onReceiveMode = { onRequestNearbyPermissions { viewModel.startReceiving() } }
                )
                Screen.Progress -> ProgressScreen(
                    progress = progress,
                    onCancel = { viewModel.cancelExport() }
                )
                is Screen.Result -> {
                    val p = current.progress
                    ResultScreen(
                        progress = p,
                        onShare = { if (p is ExportProgress.Done) onShare(p.result) },
                        onSendNearby = {
                            if (p is ExportProgress.Done) {
                                onRequestNearbyPermissions { viewModel.sendNearby(p.result.zipFile) }
                            }
                        },
                        onBack = { viewModel.backToConfig() }
                    )
                }
                Screen.Receiving -> ReceivingScreen(
                    state = nearbyState,
                    onCancel = {
                        viewModel.stopNearby()
                        viewModel.backToConfig()
                    }
                )
            }
        }
    }
}
