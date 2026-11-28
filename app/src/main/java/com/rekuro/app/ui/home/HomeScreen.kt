@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.rekuro.app.ui.home

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rekuro.app.R
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.model.DayColor
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.MonthData
import com.rekuro.app.domain.DateUtils
import com.rekuro.app.domain.DayStatus
import com.rekuro.app.domain.YearMonth
import com.rekuro.app.ui.common.localizedMonthLabel
import com.rekuro.app.ui.theme.RekuroMotion
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    showBottomAnimation: Boolean = true,
    onCreateTracker: () -> Unit,
    onImport: () -> Unit,
    onOpenStats: (Long, YearMonth) -> Unit,
    onOpenSearch: (Long) -> Unit,
    onOpenManage: (Long) -> Unit,
    onOpenArchived: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val selectedTracker by viewModel.selectedTracker.collectAsStateWithLifecycle()
    val yearMonth by viewModel.yearMonth.collectAsStateWithLifecycle()
    val monthData by viewModel.monthData.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val entriesForSelectedDate by viewModel.entriesForSelectedDate.collectAsStateWithLifecycle()
    val paymentReminder by viewModel.paymentReminder.collectAsStateWithLifecycle()

    val hasTrackers = trackers?.isNotEmpty() == true

    Scaffold(
        floatingActionButton = {
            if (hasTrackers) {
                FloatingActionButton(onClick = onCreateTracker) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                androidx.compose.material3.TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.home_settings)) }
                androidx.compose.material3.TextButton(onClick = onOpenArchived) { Text(stringResource(R.string.home_archived)) }
            }

            when {
                // Still loading from the database -- render nothing rather than
                // "No trackers yet", since that message flashing on every launch
                // looked like data loss even though nothing was actually lost.
                trackers == null -> Unit

                trackers!!.isEmpty() -> EmptyState(onCreateTracker, onImport)

                else -> {
                    TrackerSwitcherRow(
                        trackers = trackers!!,
                        selectedTrackerId = selectedTracker?.tracker?.id,
                        onSelect = viewModel::selectTracker
                    )

                    selectedTracker?.let { tracker ->
                        TrackerToolbarRow(
                            onStats = { onOpenStats(tracker.tracker.id, yearMonth) },
                            onSearch = { onOpenSearch(tracker.tracker.id) },
                            onManage = { onOpenManage(tracker.tracker.id) }
                        )
                    }

                    MonthHeader(
                        yearMonth = yearMonth,
                        onPrevious = viewModel::goToPreviousMonth,
                        onNext = viewModel::goToNextMonth,
                        onToday = viewModel::goToCurrentMonth
                    )

                    selectedTracker?.let { tracker ->
                        androidx.compose.animation.AnimatedContent(
                            targetState = tracker.tracker.id,
                            transitionSpec = {
                                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(RekuroMotion.DURATION_FAST))
                                    .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(RekuroMotion.DURATION_INSTANT)))
                            },
                            label = "trackerFade"
                        ) { _ ->
                            Column {
                                CalendarGrid(
                                    yearMonth = yearMonth,
                                    dayStatuses = monthData?.dayStatuses.orEmpty(),
                                    trackerColor = parseColor(tracker.tracker.colorHex),
                                    onDayClick = viewModel::onDayClicked
                                )

                                Spacer(modifier = Modifier.height(16.dp))
                                monthData?.let { data ->
                                    SummaryCard(data, trackerName = tracker.tracker.name, trackerColor = parseColor(tracker.tracker.colorHex))
                                }
                                paymentReminder?.let { reminder ->
                                    PaymentReminderCard(reminder, viewModel::markPaymentPaid)
                                }
                                Spacer(modifier = Modifier.height(110.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showBottomAnimation && hasTrackers) {
            selectedTracker?.let { tracker ->
                TrackerBottomAnimation(
                    trackerName = tracker.tracker.name,
                    trackerIcon = tracker.tracker.icon,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )
            }
        }
        }
    }

    if (selectedDate != null && selectedTracker != null) {
        DayBottomSheet(
            tracker = selectedTracker!!,
            date = selectedDate!!,
            entries = entriesForSelectedDate,
            onStatusSelected = viewModel::recordEntry,
            onClearEntry = viewModel::clearEntry,
            onDismiss = viewModel::dismissDaySheet
        )
    }
}

@Composable
private fun PaymentReminderCard(reminder: PaymentReminder, onMarkPaid: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(
                R.string.home_payment_prompt,
                reminder.totalAmount.roundToInt(),
                localizedMonthLabel(reminder.yearMonth)
            ),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Button(onClick = onMarkPaid, modifier = Modifier.padding(start = 12.dp)) {
            Text(stringResource(R.string.home_mark_paid))
        }
    }
}

@Composable
private fun EmptyState(onCreateTracker: () -> Unit, onImport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.home_no_trackers_title), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.home_no_trackers_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(onClick = onCreateTracker) { Text(stringResource(R.string.home_create_tracker)) }
        OutlinedButton(onClick = onImport) { Text(stringResource(R.string.home_import_backup)) }
    }
}

@Composable
private fun TrackerSwitcherRow(
    trackers: List<TrackerWithDetails>,
    selectedTrackerId: Long?,
    onSelect: (Long) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(trackers, key = { it.tracker.id }) { tracker ->
            FilterChip(
                selected = tracker.tracker.id == selectedTrackerId,
                onClick = { onSelect(tracker.tracker.id) },
                label = { Text("${tracker.tracker.icon} ${tracker.tracker.name}") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = parseColor(tracker.tracker.colorHex).copy(alpha = 0.25f)
                )
            )
        }
    }
}

@Composable
private fun TrackerToolbarRow(onStats: () -> Unit, onSearch: () -> Unit, onManage: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        androidx.compose.material3.TextButton(onClick = onStats) { Text(stringResource(R.string.home_stats)) }
        androidx.compose.material3.TextButton(onClick = onSearch) { Text(stringResource(R.string.home_search)) }
        androidx.compose.material3.TextButton(onClick = onManage) { Text(stringResource(R.string.home_manage)) }
    }
}

@Composable
private fun MonthHeader(
    yearMonth: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrevious) {
            Text("\u2039", fontSize = 24.sp)
        }
        Text(
            text = localizedMonthLabel(yearMonth),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onToday)
        )
        IconButton(onClick = onNext) {
            Text("\u203A", fontSize = 24.sp)
        }
    }
}

@Composable
private fun CalendarGrid(
    yearMonth: YearMonth,
    dayStatuses: List<DayStatus>,
    trackerColor: Color,
    onDayClick: (LocalDate) -> Unit
) {
    val statusByDate = dayStatuses.associateBy { it.date }
    val today = EntryRepository.todayInDeviceZone()

    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            DateUtils.WEEKDAY_HEADERS_SUNDAY_FIRST.forEach { label ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        androidx.compose.animation.AnimatedContent(
            targetState = yearMonth,
            transitionSpec = {
                val forward = targetState.year > initialState.year ||
                        (targetState.year == initialState.year && targetState.month > initialState.month)
                val slideDistance = if (forward) 1 else -1
                (androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(RekuroMotion.DURATION_BASE, easing = RekuroMotion.SNAP)
                ) { it * slideDistance } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(RekuroMotion.DURATION_BASE)))
                    .togetherWith(
                        androidx.compose.animation.slideOutHorizontally(
                            animationSpec = androidx.compose.animation.core.tween(RekuroMotion.DURATION_FAST, easing = RekuroMotion.SNAP)
                        ) { -it * slideDistance } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(RekuroMotion.DURATION_FAST))
                    )
            },
            label = "monthSwipe"
        ) { animatedYearMonth ->
            val animatedLeadingBlanks = DateUtils.sundayFirstIndex(animatedYearMonth.firstDay())
            val animatedTotalDays = DateUtils.daysInMonth(animatedYearMonth.year, animatedYearMonth.month)

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.height(((animatedLeadingBlanks + animatedTotalDays + 6) / 7 * 52).dp)
            ) {
                items(animatedLeadingBlanks) {
                    Box(modifier = Modifier.aspectRatio(1f))
                }
                items(animatedTotalDays) { index ->
                    val day = index + 1
                    val date = LocalDate(animatedYearMonth.year, animatedYearMonth.month, day)
                    val status = statusByDate[date]
                    DayCell(
                        day = day,
                        color = dayColorFor(status?.color, trackerColor),
                        isToday = date == today,
                        onClick = { onDayClick(date) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: Int, color: Color, isToday: Boolean, onClick: () -> Unit) {
    // Dot scale-in: pops from 0 to full size whenever the color changes (e.g.
    // just got marked Received), rather than snapping instantly -- the PRD's
    // "Dot Scale" micro-animation.
    val dotSize by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (color == Color.Transparent) 0.dp else 6.dp,
        animationSpec = androidx.compose.animation.core.tween(RekuroMotion.DURATION_FAST, easing = RekuroMotion.SNAP),
        label = "dotScale"
    )

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .padding(3.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .then(
                        if (isToday) Modifier.background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            CircleShape
                        ) else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(day.toString(), style = MaterialTheme.typography.bodyMedium)
            }
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(dotSize)
                    .background(color, CircleShape)
            )
        }
    }
}

private fun dayColorFor(color: DayColor?, trackerColor: Color): Color = when (color) {
    DayColor.RECEIVED -> trackerColor
    DayColor.PARTIAL -> Color(0xFFFFC107)
    DayColor.MISSED -> Color.Transparent // blank rather than red -- still counted in the summary below
    DayColor.PENDING -> Color(0xFFBDBDBD)
    DayColor.NOT_SCHEDULED, null -> Color.Transparent
}

@Composable
private fun SummaryCard(data: MonthData, trackerName: String, trackerColor: Color) {
    // Counter count-up (PRD section 14) -- numbers animate to their new value
    // instead of snapping, on every recomposition the underlying data changes.
    val animatedReceived by androidx.compose.animation.core.animateIntAsState(
        targetValue = data.summary.receivedOccurrences,
        animationSpec = androidx.compose.animation.core.tween(RekuroMotion.DURATION_BASE, easing = RekuroMotion.SNAP),
        label = "receivedCountUp"
    )
    val animatedSkipped by androidx.compose.animation.core.animateIntAsState(
        targetValue = data.summary.skippedOccurrences,
        animationSpec = androidx.compose.animation.core.tween(RekuroMotion.DURATION_BASE, easing = RekuroMotion.SNAP),
        label = "skippedCountUp"
    )
    val animatedAmount by androidx.compose.animation.core.animateIntAsState(
        targetValue = data.summary.totalAmount.roundToInt(),
        animationSpec = androidx.compose.animation.core.tween(RekuroMotion.DURATION_BASE, easing = RekuroMotion.SNAP),
        label = "amountCountUp"
    )

    // Flat/bordered, not an elevated Card -- matches the "flat by default,
    // cards only where separation is truly needed" direction. This is part of
    // the normal home flow, not an overlay, so it doesn't need a shadow.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(trackerColor.copy(alpha = 0.08f))
            .border(0.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SummaryStat("$trackerName ${stringResource(R.string.home_received)}", animatedReceived.toString(), trackerColor)
            SummaryStat(stringResource(R.string.home_skipped), animatedSkipped.toString(), MaterialTheme.colorScheme.onSurface)
            SummaryStat(stringResource(R.string.home_amount), "\u20B9$animatedAmount", trackerColor)
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Parses a "#RRGGBB" hex string into a Compose Color, falling back to the theme
 *  primary if the stored value is somehow malformed (never trust free-form config). */
internal fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: IllegalArgumentException) {
    Color(0xFF4CAF50)
}
