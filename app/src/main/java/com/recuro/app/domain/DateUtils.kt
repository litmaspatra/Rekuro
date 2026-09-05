package com.recuro.app.domain

import kotlinx.datetime.LocalDate

/** Plain (year, month) pair with no day component -- what the calendar screen navigates by. */
data class YearMonth(val year: Int, val month: Int) {

    fun firstDay(): LocalDate = LocalDate(year, month, 1)

    fun lastDay(): LocalDate = LocalDate(year, month, DateUtils.daysInMonth(year, month))

    fun next(): YearMonth = if (month == 12) YearMonth(year + 1, 1) else YearMonth(year, month + 1)

    fun previous(): YearMonth = if (month == 1) YearMonth(year - 1, 12) else YearMonth(year, month - 1)

    /** e.g. "July 2026" -- used as the home screen's month header. */
    fun displayLabel(): String = "${DateUtils.MONTH_NAMES[month - 1]} $year"

    companion object {
        fun current(): YearMonth {
            val today = com.recuro.app.data.repository.EntryRepository.todayInDeviceZone()
            return YearMonth(today.year, today.monthNumber)
        }

        fun fromDate(date: LocalDate): YearMonth = YearMonth(date.year, date.monthNumber)
    }
}

object DateUtils {

    val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val WEEKDAY_HEADERS_SUNDAY_FIRST = listOf("S", "M", "T", "W", "T", "F", "S")

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> error("Invalid month: $month")
    }

    /**
     * Sunday-first index of a date's weekday within a week row: Sunday=0 ... Saturday=6.
     * Used to work out how many leading blank cells a month's calendar grid needs.
     */
    fun sundayFirstIndex(date: LocalDate): Int = date.dayOfWeek.value % 7
}
