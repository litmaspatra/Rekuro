package com.recuro.app.data.repository

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RetentionPolicyTest {
    @Test
    fun keepsCurrentMonthAndPreviousFiveCalendarMonths() {
        assertEquals(LocalDate(2026, 4, 1), EntryRepository.retentionCutoff(LocalDate(2026, 9, 4)))
        assertEquals(LocalDate(2025, 8, 1), EntryRepository.retentionCutoff(LocalDate(2026, 1, 31)))
    }
}
