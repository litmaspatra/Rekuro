package com.recuro.app.domain

import com.recuro.app.data.local.entity.Entry
import com.recuro.app.data.local.entity.Holiday
import com.recuro.app.data.local.entity.TrackerWithDetails
import com.recuro.app.data.model.DayColor
import kotlinx.datetime.LocalDate

/** One day's computed display state, ready for the calendar grid to render. */
data class DayStatus(
    val date: LocalDate,
    val color: DayColor,
    /** How many of this tracker's occurrences have a "counts=true" entry recorded for this date. */
    val countedOccurrences: Int,
    /** Total occurrences this tracker has (e.g. 2 for Morning+Evening). */
    val totalOccurrences: Int
)

object CalendarEngine {

    /**
     * @param entries all Entry rows for this tracker within [from, to] (inclusive) --
     *   the caller (repository) is expected to have already scoped the query to
     *   this range so this function doesn't need to filter a whole-history list.
     */
    fun computeRange(
        tracker: TrackerWithDetails,
        entries: List<Entry>,
        holidays: List<Holiday>,
        today: LocalDate,
        from: LocalDate,
        to: LocalDate
    ): List<DayStatus> {
        val entriesByDate = entries.groupBy { it.date }
        val statusById = tracker.statuses.associateBy { it.id }
        val totalOccurrences = tracker.occurrences.size.coerceAtLeast(1)

        return generateDateSequence(from, to).map { date ->
            computeSingleDay(tracker, entriesByDate[date].orEmpty(), statusById, holidays, today, date, totalOccurrences)
        }
    }

    fun computeSingleDay(
        tracker: TrackerWithDetails,
        entriesForDate: List<Entry>,
        statusById: Map<Long, com.recuro.app.data.local.entity.StatusDef>,
        holidays: List<Holiday>,
        today: LocalDate,
        date: LocalDate,
        totalOccurrences: Int
    ): DayStatus {
        val scheduled = ScheduleEngine.isScheduled(tracker.tracker, date, holidays)

        if (entriesForDate.isEmpty()) {
            if (!scheduled) return DayStatus(date, DayColor.NOT_SCHEDULED, 0, totalOccurrences)
            val color = if (date >= today) DayColor.PENDING else DayColor.MISSED
            return DayStatus(date, color, 0, totalOccurrences)
        }

        // Entries exist -- always shown, even on an off-schedule date. Recording
        // something (e.g. eating tiffin on a Saturday on a Weekdays-only tracker)
        // always takes precedence over the tracker's base schedule.
        val countedCount = entriesForDate.count { entry ->
            statusById[entry.statusId]?.counts == true
        }

        val color = when {
            countedCount == 0 -> DayColor.MISSED
            countedCount == entriesForDate.size && countedCount == totalOccurrences -> DayColor.RECEIVED
            else -> DayColor.PARTIAL
        }

        return DayStatus(date, color, countedCount, totalOccurrences)
    }

    private fun generateDateSequence(from: LocalDate, to: LocalDate): List<LocalDate> {
        val result = mutableListOf<LocalDate>()
        var cursor = from
        while (cursor <= to) {
            result.add(cursor)
            cursor = cursor.plusDays(1)
        }
        return result
    }

    private fun LocalDate.plusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(this.toEpochDays() + days)
}
