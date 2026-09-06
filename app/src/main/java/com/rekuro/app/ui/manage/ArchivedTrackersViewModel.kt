package com.rekuro.app.ui.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.repository.TrackerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArchivedTrackersViewModel(
    private val trackerRepository: TrackerRepository
) : ViewModel() {

    val archivedTrackers: StateFlow<List<TrackerWithDetails>> = trackerRepository.observeArchivedTrackers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun unarchive(trackerId: Long) {
        viewModelScope.launch { trackerRepository.unarchiveTracker(trackerId) }
    }
}
