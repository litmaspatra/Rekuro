package com.rekuro.app.ui.manage

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.Occurrence
import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.notification.ReminderScheduler
import com.rekuro.app.widget.WidgetRefresher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ManageTrackerViewModel(
    private val trackerRepository: TrackerRepository,
    private val trackerId: Long,
    private val appContext: Context
) : ViewModel() {

    val tracker: StateFlow<TrackerWithDetails?> = trackerRepository.observeTracker(trackerId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _deleted = MutableStateFlow(false)
    val deleted: StateFlow<Boolean> = _deleted

    fun rename(name: String) {
        val current = tracker.value?.tracker ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            trackerRepository.updateTracker(current.copy(name = name.trim()))
            WidgetRefresher.refreshAll(appContext)
        }
    }

    fun updateIcon(icon: String) {
        val current = tracker.value?.tracker ?: return
        viewModelScope.launch {
            trackerRepository.updateTracker(current.copy(icon = icon))
            WidgetRefresher.refreshAll(appContext)
        }
    }

    fun updateColor(colorHex: String) {
        val current = tracker.value?.tracker ?: return
        viewModelScope.launch { trackerRepository.updateTracker(current.copy(colorHex = colorHex)) }
    }

    fun updateFlatDayPrice(price: Double) {
        val current = tracker.value?.tracker ?: return
        if (price < 0.0) return
        viewModelScope.launch {
            trackerRepository.updateTracker(current.copy(flatDayPrice = price))
            WidgetRefresher.refreshAll(appContext)
        }
    }

    fun updateOccurrencePrice(occurrence: Occurrence, price: Double) {
        if (price < 0.0) return
        viewModelScope.launch {
            trackerRepository.updateOccurrence(occurrence.copy(price = price))
            WidgetRefresher.refreshAll(appContext)
        }
    }

    fun updateOccurrenceReminder(occurrence: Occurrence, hour: Int?, minute: Int?) {
        viewModelScope.launch {
            trackerRepository.updateOccurrence(occurrence.copy(reminderHour = hour, reminderMinute = minute))
            if (hour != null && minute != null) {
                ReminderScheduler.schedule(appContext, trackerId, occurrence.id, hour, minute)
            } else {
                ReminderScheduler.cancel(appContext, trackerId, occurrence.id)
            }
        }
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
        val occurrences = tracker.value?.occurrences.orEmpty()
        viewModelScope.launch {
            occurrences.forEach { ReminderScheduler.cancel(appContext, trackerId, it.id) }
            trackerRepository.archiveTracker(trackerId)
            WidgetRefresher.refreshAll(appContext)
        }
    }

    fun deletePermanently() {
        val current = tracker.value ?: return
        viewModelScope.launch {
            current.occurrences.forEach { ReminderScheduler.cancel(appContext, trackerId, it.id) }
            trackerRepository.deleteTracker(current.tracker)
            WidgetRefresher.refreshAll(appContext)
            _deleted.value = true
        }
    }
}
