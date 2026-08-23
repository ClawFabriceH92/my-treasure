package com.treasuremy.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.treasuremy.app.export.ExportProgress
import com.treasuremy.app.util.formatBytes

@Composable
fun ResultScreen(
    progress: ExportProgress,
    onShare: () -> Unit,
    onSendNearby: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        when (progress) {
            is ExportProgress.Done -> {
                val result = progress.result
                Text("Export terminé", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                result.manifest.sections.forEach { section ->
                    Text("${section.source} : ${section.itemCount} élément(s), ${formatBytes(section.sizeBytes)}")
                }
                Spacer(Modifier.height(16.dp))
                Text("Taille totale : ${formatBytes(result.manifest.totalSizeBytes)}")
                Text("SHA-256 : ${result.sha256}")
                Spacer(Modifier.height(24.dp))
                Button(onClick = onShare, modifier = Modifier.fillMaxSize().height(48.dp)) {
                    Text("Partager")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onSendNearby, modifier = Modifier.fillMaxSize().height(48.dp)) {
                    Text("Envoyer à proximité")
                }
                Spacer(Modifier.height(8.dp))
                Text("Déjà sauvegardé dans Téléchargements/${result.zipFile.name}")
            }
            is ExportProgress.Failed -> {
                Text("Échec de l'export", style = MaterialTheme.typography.headlineSmall)
                Text(progress.message)
            }
            ExportProgress.Cancelled -> {
                Text("Export annulé", style = MaterialTheme.typography.headlineSmall)
            }
            is ExportProgress.Running -> {
                Text("Export en cours…")
            }
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxSize().height(48.dp)) {
            Text("Retour")
        }
    }
}
