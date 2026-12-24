package com.ecualizador.global.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecualizador.global.update.UpdateInstaller
import com.ecualizador.global.update.UpdateState
import com.ecualizador.global.update.UpdateViewModel

@Composable
fun UpdateSection(viewModel: UpdateViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    SectionCard {
        Text(
            text = "Actualizaciones",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "Versión instalada: ${viewModel.currentVersion}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when (val s = state) {
            UpdateState.UpToDate -> Text(
                text = "Ya tienes la última versión.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            is UpdateState.Error -> Text(
                text = s.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
            else -> Unit
        }
        Button(
            onClick = viewModel::checkForUpdates,
            enabled = state != UpdateState.Checking,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state == UpdateState.Checking) "Buscando…" else "Buscar actualización")
        }
    }

    when (val s = state) {
        is UpdateState.Available -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text("Nueva versión ${s.release.version}") },
            text = {
                Text("Tienes la versión ${viewModel.currentVersion}. ¿Quieres descargar e instalar la actualización?")
            },
            confirmButton = {
                Button(onClick = { viewModel.downloadUpdate(s.release) }) {
                    Text("Descargar e instalar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismiss) {
                    Text("Más tarde")
                }
            }
        )
        is UpdateState.Downloading -> AlertDialog(
            onDismissRequest = {},
            title = { Text("Descargando actualización") },
            text = {
                Column {
                    LinearProgressIndicator(
                        progress = { s.percent / 100f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("${s.percent}%")
                }
            },
            confirmButton = {}
        )
        is UpdateState.Downloaded -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text("Actualización lista") },
            text = {
                Text(
                    "Versión ${s.version} descargada. Pulsa Instalar para abrir el instalador de Android. " +
                        "Si pide permiso para instalar apps desconocidas, actívalo y vuelve a pulsar Instalar."
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (UpdateInstaller.canInstallPackages(context)) {
                        UpdateInstaller.install(context, s.file)
                    } else {
                        UpdateInstaller.openInstallPermissionSettings(context)
                    }
                }) {
                    Text("Instalar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismiss) {
                    Text("Cerrar")
                }
            }
        )
        else -> Unit
    }
}
