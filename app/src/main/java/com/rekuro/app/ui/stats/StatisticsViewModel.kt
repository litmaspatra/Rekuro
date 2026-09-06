package com.rekuro.app.ui.stats

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.MonthSummary
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.domain.YearMonth
import com.rekuro.app.export.CsvExporter
import com.rekuro.app.export.PdfExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime

data class ReasonFrequency(val reasonText: String, val averagePerMonth: Double)

data class MonthlyInsights(
    val avgAmountPerMonth: Double,
    val reasonFrequencies: List<ReasonFrequency>,
    val monthsCounted: Int
)

data class StatisticsUiState(
    val tracker: TrackerWithDetails? = null,
    val yearMonth: YearMonth = YearMonth.current(),
    val summary: MonthSummary? = null,
    val insights: MonthlyInsights? = null,
    val isLoading: Boolean = true
)

class StatisticsViewModel(
    private val trackerRepository: TrackerRepository,
    private val entryRepository: EntryRepository,
    private val trackerId: Long,
    initialYearMonth: YearMonth = YearMonth.current()
) : ViewModel() {

    private val _state = MutableStateFlow(StatisticsUiState(yearMonth = initialYearMonth))
    val state: StateFlow<StatisticsUiState> = _state.asStateFlow()
    private var loadJob: Job? = null
    private var cachedInsights: MonthlyInsights? = null

    init {
        load(initialYearMonth)
    }

    fun goToPreviousMonth() {
        load(_state.value.yearMonth.previous())
    }

    fun goToNextMonth() {
        load(_state.value.yearMonth.next())
    }

    fun exportCsv(context: Context, onReady: (Intent) -> Unit) = export(context, onReady, isPdf = false)
    fun exportPdf(context: Context, onReady: (Intent) -> Unit) = export(context, onReady, isPdf = true)

    private fun export(context: Context, onReady: (Intent) -> Unit, isPdf: Boolean) {
        val tracker = _state.value.tracker ?: return
        val ym = _state.value.yearMonth
        viewModelScope.launch {
            val entries = entryRepository.entriesInRange(trackerId, ym.firstDay(), ym.lastDay())
            val monthLabel = ym.displayLabel().replace(" ", "_")
            val intent = if (isPdf) {
                PdfExporter.export(context, tracker, entries, monthLabel)
            } else {
                CsvExporter.export(context, tracker, entries, monthLabel)
            }
            onReady(intent)
        }
    }

    private fun load(ym: YearMonth) {
        loadJob?.cancel()
        _state.update { it.copy(yearMonth = ym, isLoading = true) }
        loadJob = viewModelScope.launch(Dispatchers.Default) {
            val tracker = trackerRepository.observeTracker(trackerId).first()
                ?: return@launch _state.update { it.copy(isLoading = false) }
            val today = EntryRepository.todayInDeviceZone()

            val monthData = entryRepository.observeMonthData(tracker, ym.firstDay(), ym.lastDay(), today).first()
            val insights = cachedInsights ?: computeInsights(tracker, today).also { cachedInsights = it }

            _state.update {
                if (it.yearMonth != ym) it else it.copy(
                    tracker = tracker,
                    summary = monthData.summary,
                    insights = insights,
                    isLoading = false
                )
            }
        }
    }

    /** Averages amount and per-reason frequency across up to the last 6 months
     *  (or fewer if the tracker is newer) -- "you typically ate outside ~3
     *  times a month" is far more useful than a raw missed-count, since it
     *  tells you WHY, not just that something didn't happen. */
    private suspend fun computeInsights(tracker: TrackerWithDetails, today: LocalDate): MonthlyInsights {
        val createdDate = tracker.tracker.createdAt.toLocalDateTime(TimeZone.currentSystemDefault()).date

        val summaries = mutableListOf<MonthSummary>()
        var cursor = YearMonth.fromDate(today)
        var earliestMonthStart = cursor.firstDay()
        for (i in 0 until 6) {
            if (cursor.lastDay() < createdDate) break
            val data = entryRepository.observeMonthData(tracker, cursor.firstDay(), cursor.lastDay(), today).first()
            summaries.add(data.summary)
            earliestMonthStart = cursor.firstDay()
            cursor = cursor.previous()
        }

        val monthsCounted = summaries.size
        if (monthsCounted == 0) return MonthlyInsights(0.0, emptyList(), 0)

        val avgAmountPerMonth = summaries.map { it.totalAmount }.average()

        val rangeEntries = entryRepository.entriesInRange(tracker.tracker.id, earliestMonthStart, today)
        val reasonById = tracker.reasons.associateBy { it.id }
        val reasonCounts = countReasonRuns(rangeEntries)

        val reasonFrequencies = reasonCounts.entries
            .mapNotNull { (reasonId, count) ->
                val text = reasonById[reasonId]?.text ?: return@mapNotNull null
                ReasonFrequency(text, count.toDouble() / monthsCounted)
            }
            .sortedByDescending { it.averagePerMonth }
            .take(5)

        return MonthlyInsights(avgAmountPerMonth, reasonFrequencies, monthsCounted)
    }

    /**
     * Counts CONSECUTIVE-DAY runs of the same reason as one event, not one
     * per day - if you're travelling for 5 days straight, that's one trip,
     * not five separate decisions to skip. Grouped per occurrence first so a
     * run never bleeds across different occurrences (e.g. Morning vs Evening).
     * A gap of a day with no entry at all breaks the run, even if the same
     * reason resumes after - a reasonable simplification rather than trying
     * to guess whether a missed day belonged to the same trip.
     */
    private fun countReasonRuns(entries: List<com.rekuro.app.data.local.entity.Entry>): Map<Long, Int> {
        val byOccurrence = entries.filter { it.reasonId != null }.groupBy { it.occurrenceId }
        val runCounts = mutableMapOf<Long, Int>()

        for ((_, occurrenceEntries) in byOccurrence) {
            val sorted = occurrenceEntries.sortedBy { it.date }
            var previousDate: LocalDate? = null
            var previousReasonId: Long? = null

            for (entry in sorted) {
                val reasonId = entry.reasonId!!
                val isContinuation = previousDate != null &&
                        previousReasonId == reasonId &&
                        previousDate!!.daysUntil(entry.date) == 1
                if (!isContinuation) {
                    runCounts[reasonId] = (runCounts[reasonId] ?: 0) + 1
                }
                previousDate = entry.date
                previousReasonId = reasonId
            }
        }
        return runCounts
    }
}
