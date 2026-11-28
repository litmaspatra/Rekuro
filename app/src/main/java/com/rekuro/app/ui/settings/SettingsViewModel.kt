package com.rekuro.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.PaymentRepository
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.export.BackupManager
import com.rekuro.app.export.ImportResult
import com.rekuro.app.settings.SettingsRepository
import com.rekuro.app.settings.ThemeMode
import com.rekuro.app.update.UpdateCheckResult
import com.rekuro.app.update.UpdateInfo
import com.rekuro.app.update.UpdateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpdateUiState(
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val availableUpdate: UpdateInfo? = null,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val trackerRepository: TrackerRepository,
    private val entryRepository: EntryRepository,
    private val paymentRepository: PaymentRepository
) : ViewModel() {
    val settings = repository.settings

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    fun setMode(mode: ThemeMode) = repository.setMode(mode)
    fun setAccentColor(hex: String) = repository.setAccentColor(hex)
    fun setBackgroundColor(hex: String?) = repository.setBackgroundColor(hex)
    fun setShowBottomAnimation(enabled: Boolean) = repository.setShowBottomAnimation(enabled)

    fun exportBackup(context: Context, onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val intent = BackupManager.export(context, trackerRepository, entryRepository, paymentRepository)
            onReady(intent)
        }
    }

    fun importBackup(context: Context, uri: Uri, onResult: (ImportResult) -> Unit) {
        viewModelScope.launch {
            val result = BackupManager.import(context, uri, trackerRepository, entryRepository, paymentRepository)
            onResult(result)
        }
    }

    fun checkForUpdates(context: Context) {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return
        _updateState.update { it.copy(isChecking = true, statusMessage = "Checking for updates...", availableUpdate = null) }
        viewModelScope.launch {
            when (val result = UpdateManager.checkForUpdate(context)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = result.info,
                            statusMessage = "Update available: v${result.info.latestVersion}"
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = null,
                            statusMessage = "You're up to date (v${result.currentVersion})."
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(isChecking = false, statusMessage = result.message)
                    }
                }
            }
        }
    }

    fun downloadAndInstallUpdate(context: Context, onLaunchIntent: (Intent) -> Unit) {
        val info = _updateState.value.availableUpdate ?: return
        if (_updateState.value.isDownloading) return

        val apkUrl = info.apkDownloadUrl
        if (apkUrl == null) {
            onLaunchIntent(UpdateManager.openReleasePageIntent(info.releasePageUrl))
            return
        }

        _updateState.update { it.copy(isDownloading = true, downloadProgress = 0f, statusMessage = "Downloading v${info.latestVersion}...") }
        viewModelScope.launch {
            val result = UpdateManager.downloadApkAndBuildInstallIntent(
                context = context,
                downloadUrl = apkUrl,
                version = info.latestVersion,
                onProgress = { progress ->
                    _updateState.update { it.copy(downloadProgress = progress) }
                }
            )
            result.onSuccess { intent ->
                _updateState.update { it.copy(isDownloading = false, statusMessage = "Download complete. Ready to install.") }
                onLaunchIntent(intent)
            }.onFailure { err ->
                _updateState.update {
                    it.copy(isDownloading = false, statusMessage = err.message ?: "Download failed.")
                }
            }
        }
    }
}
