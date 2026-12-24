package com.ecualizador.global.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(val percent: Int) : UpdateState
    data class Downloaded(val file: File, val version: String) : UpdateState
    data class Error(val message: String) : UpdateState
}

class UpdateViewModel(application: Application) : AndroidViewModel(application) {

    val currentVersion: String =
        application.packageManager.getPackageInfo(application.packageName, 0).versionName ?: "0"

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun checkForUpdates() {
        val current = _state.value
        if (current == UpdateState.Checking || current is UpdateState.Downloading) return
        _state.value = UpdateState.Checking
        viewModelScope.launch {
            _state.value = try {
                val release = withContext(Dispatchers.IO) { UpdateChecker.fetchLatestRelease() }
                if (UpdateChecker.isNewer(release.version, currentVersion)) {
                    UpdateState.Available(release)
                } else {
                    UpdateState.UpToDate
                }
            } catch (e: Exception) {
                UpdateState.Error("No se pudo comprobar la actualización: ${e.message ?: "sin conexión"}")
            }
        }
    }

    fun downloadUpdate(release: ReleaseInfo) {
        viewModelScope.launch {
            _state.value = UpdateState.Downloading(0)
            _state.value = try {
                val file = withContext(Dispatchers.IO) {
                    UpdateChecker.download(getApplication<Application>(), release.apkUrl) { percent ->
                        _state.value = UpdateState.Downloading(percent)
                    }
                }
                UpdateState.Downloaded(file, release.version)
            } catch (e: Exception) {
                UpdateState.Error("La descarga falló: ${e.message ?: "error desconocido"}")
            }
        }
    }

    fun dismiss() {
        if (_state.value !is UpdateState.Downloading) _state.value = UpdateState.Idle
    }
}
