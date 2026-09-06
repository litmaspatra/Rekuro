package com.rekuro.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.export.BackupManager
import com.rekuro.app.export.ImportResult
import com.rekuro.app.settings.SettingsRepository
import com.rekuro.app.settings.ThemeMode
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val trackerRepository: TrackerRepository,
    private val entryRepository: EntryRepository
) : ViewModel() {
    val settings = repository.settings

    fun setMode(mode: ThemeMode) = repository.setMode(mode)
    fun setAccentColor(hex: String) = repository.setAccentColor(hex)
    fun setBackgroundColor(hex: String?) = repository.setBackgroundColor(hex)
    fun exportBackup(context: Context, onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val intent = BackupManager.export(context, trackerRepository, entryRepository)
            onReady(intent)
        }
    }

    fun importBackup(context: Context, uri: Uri, onResult: (ImportResult) -> Unit) {
        viewModelScope.launch {
            val result = BackupManager.import(context, uri, trackerRepository, entryRepository)
            onResult(result)
        }
    }
}