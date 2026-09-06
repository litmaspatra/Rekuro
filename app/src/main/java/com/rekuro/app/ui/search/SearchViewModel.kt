package com.rekuro.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.Entry
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.model.DayColor
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.domain.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.datetime.LocalDate

enum class SearchFilterType { REASON, MISSED, PENDING, SKIPPED }

/** A single result row -- flattened for display regardless of whether it came
 *  from a real Entry (reason/skipped search) or a computed day status (missed/pending). */
data class SearchResultRow(
    val date: LocalDate,
    val occurrenceLabel: String,
    val statusName: String?,
    val reasonText: String?,
    val amount: Double
)

data class SearchUiState(
    val tracker: TrackerWithDetails? = null,
    val filterType: SearchFilterType = SearchFilterType.MISSED,
    val selectedReasonId: Long? = null,
    val results: List<SearchResultRow> = emptyList(),
    val isLoading: Boolean = true
)

class SearchViewModel(
    private val trackerRepository: TrackerRepository,
    private val entryRepository: EntryRepository,
    private val trackerId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            val tracker = trackerRepository.observeTracker(trackerId).first()
            _state.update { it.copy(tracker = tracker) }
            runSearch()
        }
    }

    fun setFilterType(type: SearchFilterType) {
        _state.update { it.copy(filterType = type, selectedReasonId = null) }
        runSearch()
    }

    fun setReason(reasonId: Long) {
        _state.update { it.copy(selectedReasonId = reasonId) }
        runSearch()
    }

    private fun runSearch() {
        val tracker = _state.value.tracker ?: return
        searchJob?.cancel()
        searchJob = viewModelScope.launch(Dispatchers.Default) {
            _state.update { it.copy(isLoading = true) }

            // Search exactly the same six-calendar-month window the app retains.
            val today = EntryRepository.todayInDeviceZone()
            val currentYm = YearMonth.fromDate(today)
            val from = EntryRepository.retentionCutoff(today)
            val to = currentYm.lastDay()

            val results = when (_state.value.filterType) {
                SearchFilterType.REASON -> {
                    val reasonId = _state.value.selectedReasonId
                    if (reasonId == null) emptyList()
                    else entryRepository.searchByReason(trackerId, reasonId, from, to).first()
                        .map { it.toRow(tracker) }
                }

                SearchFilterType.SKIPPED -> {
                    val skippedStatuses = tracker.statuses.filter { !it.counts }
                    skippedStatuses.flatMap { status ->
                        entryRepository.searchByStatus(trackerId, status.id, from, to).first()
                    }.map { it.toRow(tracker) }
                }

                SearchFilterType.MISSED, SearchFilterType.PENDING -> {
                    val targetColor = if (_state.value.filterType == SearchFilterType.MISSED) DayColor.MISSED else DayColor.PENDING
                    val days = entryRepository.computeDayStatusesInRange(tracker, from, to, today)
                    days.filter { it.color == targetColor }.flatMap { day ->
                        tracker.occurrences.map { occ ->
                            SearchResultRow(day.date, occ.label, null, null, 0.0)
                        }
                    }
                }
            }

            _state.update { it.copy(results = results.sortedByDescending { r -> r.date }, isLoading = false) }
        }
    }

    private fun Entry.toRow(tracker: TrackerWithDetails): SearchResultRow {
        val status = tracker.statuses.firstOrNull { it.id == statusId }
        val occurrence = tracker.occurrences.firstOrNull { it.id == occurrenceId }
        val reason = tracker.reasons.firstOrNull { it.id == reasonId }
        val amount = if (status != null && occurrence != null) {
            com.rekuro.app.domain.PricingEngine.amountForEntry(
                tracker.tracker, occurrence, status, tracker.occurrences.size.coerceAtLeast(1)
            )
        } else 0.0
        return SearchResultRow(
            date = date,
            occurrenceLabel = occurrence?.label ?: "?",
            statusName = status?.name,
            reasonText = reason?.text,
            amount = amount
        )
    }
}
