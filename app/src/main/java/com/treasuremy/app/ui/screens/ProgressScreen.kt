package com.treasuremy.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import com.treasuremy.app.export.ExportProgress
import com.treasuremy.app.util.formatBytes

@Composable
fun ProgressScreen(progress: ExportProgress?, onCancel: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(64.dp))
        CircularProgressIndicator()
        Spacer(Modifier.height(24.dp))
        when (progress) {
            is ExportProgress.Running -> {
                Text(progress.stage, style = MaterialTheme.typography.titleMedium)
                progress.currentSource?.let { Text("Section en cours : $it") }
                Text("Éléments traités : ${progress.itemsProcessed}")
                Text("Taille courante : ${formatBytes(progress.currentSizeBytes)}")
            }
            else -> Text("Préparation de l'export…")
        }
        Spacer(Modifier.height(32.dp))
        OutlinedButton(onClick = onCancel) { Text("Annuler") }
    }
}
