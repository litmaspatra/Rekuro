package com.rekuro.app.domain

import com.rekuro.app.data.local.entity.Holiday
import com.rekuro.app.data.local.entity.Tracker
import com.rekuro.app.data.model.ScheduleType
import com.rekuro.app.data.model.SkipRuleType
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * Pure, stateless logic for "is this tracker active on this date". No DB or
 * Android dependencies -- takes the holiday list as a plain argument so it's
 * trivially unit-testable and reusable from both the calendar screen and the
 * widget (which can't share a ViewModel).
 */
object ScheduleEngine {

    /**
     * @param holidays only needed when the tracker's skipRules contains
     *   NATIONAL_HOLIDAYS; pass an empty list otherwise.
     */
    fun isScheduled(tracker: Tracker, date: LocalDate, holidays: List<Holiday> = emptyList()): Boolean {
        if (matchesAnySkipRule(tracker, date, holidays)) return false
        return matchesBaseSchedule(tracker, date)
    }

    private fun matchesBaseSchedule(tracker: Tracker, date: LocalDate): Boolean {
        return when (tracker.scheduleType) {
            ScheduleType.DAILY -> true

            ScheduleType.WEEKDAYS -> date.dayOfWeek !in WEEKEND

            ScheduleType.WEEKENDS -> date.dayOfWeek in WEEKEND

            ScheduleType.CUSTOM_WEEKDAYS ->
                isoOrdinal(date.dayOfWeek) in tracker.customWeekdays

            ScheduleType.ALTERNATE_DAYS -> {
                val anchor = tracker.scheduleAnchorDate ?: return true
                val diff = anchor.daysUntil(date)
                diff >= 0 && diff % 2 == 0
            }

            ScheduleType.EVERY_X_DAYS -> {
                val anchor = tracker.scheduleAnchorDate ?: return true
                val step = tracker.everyXDays ?: return true
                if (step <= 0) return true
                val diff = anchor.daysUntil(date)
                diff >= 0 && diff % step == 0
            }
        }
    }

    private fun matchesAnySkipRule(tracker: Tracker, date: LocalDate, holidays: List<Holiday>): Boolean {
        return tracker.skipRules.any { rule ->
            when (rule) {
                SkipRuleType.SUNDAYS -> date.dayOfWeek == DayOfWeek.SUNDAY

                SkipRuleType.SECOND_SATURDAY ->
                    date.dayOfWeek == DayOfWeek.SATURDAY && nthWeekdayOfMonth(date) == 2

                SkipRuleType.FOURTH_SATURDAY ->
                    date.dayOfWeek == DayOfWeek.SATURDAY && nthWeekdayOfMonth(date) == 4

                SkipRuleType.FIRST_MONDAY_OF_MONTH ->
                    date.dayOfWeek == DayOfWeek.MONDAY && nthWeekdayOfMonth(date) == 1

                SkipRuleType.CUSTOM_DATES -> date in tracker.customSkipDates

                SkipRuleType.SPECIFIC_WEEKDAYS -> isoOrdinal(date.dayOfWeek) in tracker.skipWeekdays

                SkipRuleType.NATIONAL_HOLIDAYS -> holidays.any { h ->
                    h.month == date.monthNumber && h.day == date.dayOfMonth &&
                        (h.year == null || h.year == date.year)
                }
            }
        }
    }

    /** Which occurrence of this weekday within the month this date is (1st, 2nd, 3rd...). */
    private fun nthWeekdayOfMonth(date: LocalDate): Int = (date.dayOfMonth - 1) / 7 + 1

    private fun isoOrdinal(day: DayOfWeek): Int = day.value // 1=Mon..7=Sun (matches java.time.DayOfWeek numbering)

    private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
}
