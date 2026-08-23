package com.treasuremy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.OutputFormat
import com.treasuremy.app.ui.ConfigUiState
import com.treasuremy.app.util.formatBytes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    state: ConfigUiState,
    onToggleSource: (BackupSource, Boolean) -> Unit,
    onMaxSizeChange: (BackupSource, Int?) -> Unit,
    onOutputFormatChange: (OutputFormat) -> Unit,
    onEncryptChange: (Boolean) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSessionNameChange: (String) -> Unit,
    onExport: () -> Unit,
    onReceiveMode: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        item {
            Text("Treasure-My", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
            Text(
                "Sauvegarde 100% locale de vos données personnelles",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
        }

        items(state.sources) { sourceConfig ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(sourceConfig.source.label)
                        Switch(
                            checked = sourceConfig.enabled,
                            onCheckedChange = { onToggleSource(sourceConfig.source, it) }
                        )
                    }
                    if (sourceConfig.enabled) {
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = sourceConfig.maxSizeMb?.toString() ?: "",
                            onValueChange = { text ->
                                onMaxSizeChange(sourceConfig.source, text.toIntOrNull())
                            },
                            label = { Text("Limite (Mo, optionnel)") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.Number
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Format de sortie")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutputFormat.entries.forEach { format ->
                    FilterChip(
                        selected = state.outputFormat == format,
                        onClick = { onOutputFormatChange(format) },
                        label = { Text(format.name) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Chiffrer l'archive (AES-256)")
                Switch(checked = state.encrypt, onCheckedChange = onEncryptChange)
            }
            if (state.encrypt) {
                OutlinedTextField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    label = { Text("Mot de passe") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = state.sessionName,
                onValueChange = onSessionNameChange,
                label = { Text("Nom de session (à proximité)") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Text("Taille estimée avant export : ${formatBytes(state.estimatedSizeBytes)}")

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onExport,
                enabled = state.canExport,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Exporter") }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onReceiveMode, modifier = Modifier.fillMaxWidth()) {
                Text("Mode réception")
            }
        }
    }
}
