package com.recuro.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.recuro.app.R
import com.recuro.app.domain.YearMonth

private val MONTH_KEYS = listOf(
    R.string.month_january, R.string.month_february, R.string.month_march,
    R.string.month_april, R.string.month_may, R.string.month_june,
    R.string.month_july, R.string.month_august, R.string.month_september,
    R.string.month_october, R.string.month_november, R.string.month_december
)

@Composable
fun localizedMonthLabel(yearMonth: YearMonth): String {
    val monthName = stringResource(MONTH_KEYS[yearMonth.month - 1])
    return "$monthName ${yearMonth.year}"
}