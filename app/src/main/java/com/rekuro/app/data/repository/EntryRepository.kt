package com.rekuro.app.data.repository

import com.rekuro.app.data.local.dao.EntryDao
import com.rekuro.app.data.local.dao.HolidayDao
import com.rekuro.app.data.local.entity.Entry
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.domain.CalendarEngine
import com.rekuro.app.domain.DayStatus
import com.rekuro.app.domain.PricingEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

class EntryRepository(
    private val entryDao: EntryDao,
    private val holidayDao: HolidayDao
) {

    /**
     * Records (or updates, or clears) a single occurrence's status for a date.
     * This is the "Mark Received" / bottom-sheet-save operation -- no separate
     * Save button needed since the unique index on Entry makes this an upsert.
     */
    suspend fun recordEntry(
        trackerId: Long,
        occurrenceId: Long,
        date: LocalDate,
        statusId: Long,
        reasonId: Long?
    ) {
        entryDao.upsert(
            Entry(
                trackerId = trackerId,
                occurrenceId = occurrenceId,
                date = date,
                statusId = statusId,
                reasonId = reasonId,
                updatedAt = Clock.System.now()
            )
        )
    }

    suspend fun clearEntry(entry: Entry) = entryDao.deleteById(entry.id)

    fun observeEntriesForTrackerOnDate(trackerId: Long, date: LocalDate): Flow<List<Entry>> =
        entryDao.observeForTrackerOnDate(trackerId, date)
    suspend fun getEntryForOccurrenceOnDate(trackerId: Long, occurrenceId: Long, date: LocalDate): Entry? =
        entryDao.getForOccurrenceOnDate(trackerId, occurrenceId, date)
    /** One-shot entries fetch for a range -- used by CSV/PDF export. */
    suspend fun entriesInRange(trackerId: Long, from: LocalDate, to: LocalDate): List<Entry> =
        entryDao.observeForTrackerInRange(trackerId, from, to).first()

    // ---- Search / filter support (Search screen) ----
    /**
     * Retention policy: Rekuro keeps only the most recent 6 months of entries to
     * keep the local DB small. Run once per app start. Trackers, reasons, and
     * schedules are untouched -- only historical Entry rows older than 6 months
     * are deleted, so a tracker created in, say, March, still displays correctly
     * going forward; only its old logged entries roll off.
     */
    suspend fun pruneOldEntries(today: LocalDate = todayInDeviceZone()) {
        entryDao.deleteEntriesBefore(retentionCutoff(today))
    }
    fun searchByReason(trackerId: Long, reasonId: Long, from: LocalDate, to: LocalDate): Flow<List<Entry>> =
        entryDao.searchByReason(trackerId, reasonId, from, to)

    fun searchByStatus(trackerId: Long, statusId: Long, from: LocalDate, to: LocalDate): Flow<List<Entry>> =
        entryDao.searchByStatus(trackerId, statusId, from, to)

    /** Day-level statuses (for Missed/Pending filters, which have no backing
     *  Entry row to query -- they're the ABSENCE of one). */
    suspend fun computeDayStatusesInRange(
        tracker: TrackerWithDetails,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = todayInDeviceZone()
    ): List<DayStatus> {
        val entries = entryDao.observeForTrackerInRange(tracker.tracker.id, from, to).first()
        val holidays = holidayDao.observeAll().first()
        return CalendarEngine.computeRange(tracker, entries, holidays, today, from, to)
    }

    /**
     * The core feed for the home calendar: a computed [DayStatus] for every date
     * in [from, to] for the given tracker, combining its schedule, skip rules,
     * and whatever's actually been recorded. Reactive -- recomposes whenever
     * either the entries or the (rarely-changing) holiday list changes.
     */
    fun observeMonthStatuses(
        tracker: TrackerWithDetails,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = todayInDeviceZone()
    ): Flow<List<DayStatus>> =
        combine(
            entryDao.observeForTrackerInRange(tracker.tracker.id, from, to),
            holidayDao.observeAll()
        ) { entries, holidays ->
            CalendarEngine.computeRange(tracker, entries, holidays, today, from, to)
        }

    /**
     * Combines [observeMonthStatuses] and the monthly totals into one reactive
     * flow -- the home screen needs both at once (calendar dots + bottom summary
     * card) and this avoids running the entries query twice.
     */
    fun observeMonthData(
        tracker: TrackerWithDetails,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = todayInDeviceZone()
    ): Flow<MonthData> =
        combine(
            entryDao.observeForTrackerInRange(tracker.tracker.id, from, to),
            holidayDao.observeAll()
        ) { entries, holidays ->
            val days = CalendarEngine.computeRange(tracker, entries, holidays, today, from, to)
            MonthData(days, buildSummary(tracker, entries, days, today))
        }

    /**
     * Monthly totals (completed/missed/pending/skipped counts, amount payable,
     * completion %) for the Statistics screen (Part 3) and the home screen's
     * bottom summary card. Computed on demand rather than cached, since a
     * month's worth of entries is small and this keeps stats always correct
     * even after retroactive edits.
     */
    suspend fun computeMonthSummary(
        tracker: TrackerWithDetails,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = todayInDeviceZone()
    ): MonthSummary {
        val entries = entryDao.observeForTrackerInRange(tracker.tracker.id, from, to).first()
        val holidays = holidayDao.observeAll().first()
        val days = CalendarEngine.computeRange(tracker, entries, holidays, today, from, to)
        return buildSummary(tracker, entries, days, today)
    }
    suspend fun allEntriesForTracker(trackerId: Long): List<Entry> = entryDao.getAllForTracker(trackerId)
    /**
     * Counts at the OCCURRENCE level (each Morning/Evening slot counted
     * separately), not the day level -- a day with 2 occurrences both marked
     * Received contributes 2 to receivedOccurrences, matching the PRD's own
     * "Morning 30 / Evening 28 / Total 58" style reporting.
     *
     * Any day CalendarEngine has already flagged as non-NOT_SCHEDULED (which
     * now includes off-schedule days the user manually recorded something on)
     * is walked occurrence-by-occurrence here.
     */
    private fun buildSummary(
        tracker: TrackerWithDetails,
        entries: List<Entry>,
        days: List<DayStatus>,
        today: LocalDate
    ): MonthSummary {
        val statusById = tracker.statuses.associateBy { it.id }
        val occurrenceById = tracker.occurrences.associateBy { it.id }
        val occurrenceCount = tracker.occurrences.size.coerceAtLeast(1)
        val entryByDateAndOccurrence = entries.associateBy { it.date to it.occurrenceId }

        var totalAmount = 0.0
        for (entry in entries) {
            val status = statusById[entry.statusId] ?: continue
            val occurrence = occurrenceById[entry.occurrenceId] ?: continue
            totalAmount += PricingEngine.amountForEntry(tracker.tracker, occurrence, status, occurrenceCount)
        }

        var scheduledOccurrences = 0
        var receivedOccurrences = 0
        var skippedOccurrences = 0
        var missedOccurrences = 0
        var pendingOccurrences = 0

        for (day in days) {
            if (day.color == com.rekuro.app.data.model.DayColor.NOT_SCHEDULED) continue
            for (occurrence in tracker.occurrences) {
                scheduledOccurrences++
                val entry = entryByDateAndOccurrence[day.date to occurrence.id]
                when {
                    entry != null && statusById[entry.statusId]?.counts == true -> receivedOccurrences++
                    entry != null -> skippedOccurrences++
                    day.date >= today -> pendingOccurrences++
                    else -> missedOccurrences++
                }
            }
        }

        val completionPercent = if (scheduledOccurrences == 0) 0.0
        else receivedOccurrences.toDouble() / scheduledOccurrences * 100.0

        return MonthSummary(
            scheduledOccurrences = scheduledOccurrences,
            receivedOccurrences = receivedOccurrences,
            skippedOccurrences = skippedOccurrences,
            missedOccurrences = missedOccurrences,
            pendingOccurrences = pendingOccurrences,
            totalAmount = totalAmount,
            completionPercent = completionPercent
        )
    }

    companion object {
        fun todayInDeviceZone(): LocalDate =
            Clock.System.todayIn(TimeZone.currentSystemDefault())

        /** Current month plus five previous calendar months. September -> April 1. */
        fun retentionCutoff(today: LocalDate): LocalDate {
            var month = com.rekuro.app.domain.YearMonth.fromDate(today)
            repeat(5) { month = month.previous() }
            return month.firstDay()
        }
    }
}

data class MonthData(
    val dayStatuses: List<DayStatus>,
    val summary: MonthSummary
)

data class MonthSummary(
    val scheduledOccurrences: Int,
    val receivedOccurrences: Int,
    val skippedOccurrences: Int,
    val missedOccurrences: Int,
    val pendingOccurrences: Int,
    val totalAmount: Double,
    val completionPercent: Double
)
