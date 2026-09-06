package com.rekuro.app.ui.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.repository.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ManageTrackerViewModel(
    private val trackerRepository: TrackerRepository,
    private val trackerId: Long
) : ViewModel() {

    val tracker: StateFlow<TrackerWithDetails?> = trackerRepository.observeTracker(trackerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted

    fun rename(name: String) {
        val current = tracker.value?.tracker ?: return
        if (name.isBlank()) return
        viewModelScope.launch { trackerRepository.updateTracker(current.copy(name = name.trim())) }
    }

    fun updateIcon(icon: String) {
        val current = tracker.value?.tracker ?: return
        viewModelScope.launch { trackerRepository.updateTracker(current.copy(icon = icon)) }
    }

    fun updateColor(colorHex: String) {
        val current = tracker.value?.tracker ?: return
        viewModelScope.launch { trackerRepository.updateTracker(current.copy(colorHex = colorHex)) }
    }

    fun addReason(text: String) {
        val current = tracker.value ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            trackerRepository.addReason(
                ReasonDef(trackerId = current.tracker.id, text = text.trim(), sortOrder = current.reasons.size)
            )
        }
    }

    fun removeReason(reason: ReasonDef) {
        viewModelScope.launch { trackerRepository.deleteReason(reason) }
    }

    fun reorderReasonsList(ordered: List<ReasonDef>) {
        viewModelScope.launch { trackerRepository.reorderReasons(ordered) }
    }

    fun archive() {
        viewModelScope.launch { trackerRepository.archiveTracker(trackerId) }
    }

    fun deletePermanently() {
        val current = tracker.value?.tracker ?: return
        viewModelScope.launch {
            trackerRepository.deleteTracker(current)
            _deleted.value = true
        }
    }
}