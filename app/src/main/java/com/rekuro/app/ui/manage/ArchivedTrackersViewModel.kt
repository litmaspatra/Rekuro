package com.rekuro.app.ui.manage

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.notification.ReminderScheduler
import com.rekuro.app.widget.WidgetRefresher
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArchivedTrackersViewModel(
    private val trackerRepository: TrackerRepository,
    private val appContext: Context
) : ViewModel() {

    val archivedTrackers: StateFlow<List<TrackerWithDetails>> = trackerRepository.observeArchivedTrackers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun unarchive(trackerId: Long) {
        viewModelScope.launch {
            trackerRepository.unarchiveTracker(trackerId)
            val tracker = trackerRepository.observeTracker(trackerId).first()
            tracker?.occurrences?.forEach { occ ->
                val h = occ.reminderHour
                val m = occ.reminderMinute
                if (h != null && m != null) {
                    ReminderScheduler.schedule(appContext, trackerId, occ.id, h, m)
                }
            }
            WidgetRefresher.refreshAll(appContext)
        }
    }
}
