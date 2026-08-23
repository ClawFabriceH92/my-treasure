package com.treasuremy.app.ui

import android.app.Application
import android.os.Build
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.treasuremy.app.backup.BackupManager
import com.treasuremy.app.export.ExportProgress
import com.treasuremy.app.model.BackupSource
import com.treasuremy.app.model.ExportConfig
import com.treasuremy.app.model.OutputFormat
import com.treasuremy.app.model.SourceConfig
import com.treasuremy.app.nearby.NearbyState
import com.treasuremy.app.nearby.NearbyTransferManager
import com.treasuremy.app.util.SizeEstimator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed class Screen {
    data object Config : Screen()
    data object Progress : Screen()
    data class Result(val progress: ExportProgress) : Screen()
    data object Receiving : Screen()
}

data class ConfigUiState(
    val sources: List<SourceConfig> = BackupSource.entries.map { SourceConfig(it) },
    val outputFormat: OutputFormat = OutputFormat.BOTH,
    val encrypt: Boolean = false,
    val password: String = "",
    val sessionName: String = "${Build.MANUFACTURER} ${Build.MODEL}".take(30),
    val estimatedSizeBytes: Long = 0L
) {
    val enabledSources get() = sources.filter { it.enabled }
    val canExport get() = enabledSources.isNotEmpty() && (!encrypt || password.isNotBlank())
}

class BackupViewModel(application: Application) : AndroidViewModel(application) {

    private val backupManager = BackupManager(application)
    private val nearbyManager = NearbyTransferManager(application)

    private val _configState = MutableStateFlow(ConfigUiState())
    val configState: StateFlow<ConfigUiState> = _configState.asStateFlow()

    private val _screen = MutableStateFlow<Screen>(Screen.Config)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _progress = MutableStateFlow<ExportProgress?>(null)
    val progress: StateFlow<ExportProgress?> = _progress.asStateFlow()

    private val _nearbyState = MutableStateFlow<NearbyState?>(null)
    val nearbyState: StateFlow<NearbyState?> = _nearbyState.asStateFlow()

    private var exportJob: Job? = null
    private var nearbyJob: Job? = null

    fun toggleSource(source: BackupSource, enabled: Boolean) {
        _configState.value = _configState.value.copy(
            sources = _configState.value.sources.map {
                if (it.source == source) it.copy(enabled = enabled) else it
            }
        )
        refreshEstimate()
    }

    fun setMaxSize(source: BackupSource, mb: Int?) {
        _configState.value = _configState.value.copy(
            sources = _configState.value.sources.map {
                if (it.source == source) it.copy(maxSizeMb = mb) else it
            }
        )
        refreshEstimate()
    }

    fun setOutputFormat(format: OutputFormat) {
        _configState.value = _configState.value.copy(outputFormat = format)
    }

    fun setEncrypt(enabled: Boolean) {
        _configState.value = _configState.value.copy(encrypt = enabled)
    }

    fun setPassword(password: String) {
        _configState.value = _configState.value.copy(password = password)
    }

    fun setSessionName(name: String) {
        _configState.value = _configState.value.copy(sessionName = name)
    }

    fun requiredPermissions(): Array<String> =
        _configState.value.enabledSources.mapNotNull { it.source.permission }.toTypedArray()

    fun nearbyPermissions(): Array<String> {
        val perms = mutableListOf(
            android.Manifest.permission.BLUETOOTH_SCAN,
            android.Manifest.permission.BLUETOOTH_ADVERTISE,
            android.Manifest.permission.BLUETOOTH_CONNECT,
            android.Manifest.permission.NEARBY_WIFI_DEVICES
        )
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.R) {
            perms += android.Manifest.permission.ACCESS_FINE_LOCATION
        }
        return perms.toTypedArray()
    }

    fun refreshEstimate() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val total = _configState.value.enabledSources.sumOf { SizeEstimator.estimate(app, it) }
            _configState.value = _configState.value.copy(estimatedSizeBytes = total)
        }
    }

    fun startExport() {
        val config = ExportConfig(
            sources = _configState.value.sources,
            outputFormat = _configState.value.outputFormat,
            encrypt = _configState.value.encrypt,
            password = _configState.value.password.ifBlank { null }
        )
        _screen.value = Screen.Progress
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            backupManager.export(config).collect { p ->
                _progress.value = p
                if (p is ExportProgress.Done || p is ExportProgress.Failed || p is ExportProgress.Cancelled) {
                    _screen.value = Screen.Result(p)
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
    }

    fun backToConfig() {
        exportJob?.cancel()
        _progress.value = null
        _screen.value = Screen.Config
    }

    fun startReceiving() {
        val app = getApplication<Application>()
        val saveDir = app.getExternalFilesDir(null) ?: app.filesDir
        _screen.value = Screen.Receiving
        nearbyJob?.cancel()
        nearbyJob = viewModelScope.launch {
            nearbyManager.startReceiving(saveDir, _configState.value.sessionName).collect {
                _nearbyState.value = it
            }
        }
    }

    fun sendNearby(zipFile: File) {
        nearbyJob?.cancel()
        nearbyJob = viewModelScope.launch {
            nearbyManager.startSending(zipFile, _configState.value.sessionName).collect {
                _nearbyState.value = it
            }
        }
    }

    fun stopNearby() {
        nearbyJob?.cancel()
        nearbyManager.stop()
        _nearbyState.value = null
    }

    override fun onCleared() {
        super.onCleared()
        nearbyManager.stop()
    }
}
