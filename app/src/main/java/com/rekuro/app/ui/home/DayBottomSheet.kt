@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.rekuro.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rekuro.app.data.local.entity.Entry
import com.rekuro.app.data.local.entity.Occurrence
import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.local.entity.StatusDef
import com.rekuro.app.data.local.entity.TrackerWithDetails
import kotlinx.datetime.LocalDate

@Composable
fun DayBottomSheet(
    tracker: TrackerWithDetails,
    date: LocalDate,
    entries: List<Entry>,
    onStatusSelected: (occurrenceId: Long, statusId: Long, reasonId: Long?) -> Unit,
    onClearEntry: (Entry) -> Unit,
    onDismiss: () -> Unit
) {
    val entryByOccurrence = entries.associateBy { it.occurrenceId }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = dateHeading(date),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${tracker.tracker.icon} ${tracker.tracker.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            tracker.occurrences.sortedBy { it.sortOrder }.forEachIndexed { index, occurrence ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                OccurrenceRow(
                    occurrence = occurrence,
                    statuses = tracker.statuses.sortedBy { it.sortOrder },
                    reasons = tracker.reasons.sortedBy { it.sortOrder },
                    currentEntry = entryByOccurrence[occurrence.id],
                    onStatusSelected = { statusId, reasonId ->
                        onStatusSelected(occurrence.id, statusId, reasonId)
                    },
                    onClearEntry = onClearEntry
                )
            }

            Spacer(modifier = Modifier.padding(bottom = 24.dp))
        }
    }
}

@Composable
private fun OccurrenceRow(
    occurrence: Occurrence,
    statuses: List<StatusDef>,
    reasons: List<ReasonDef>,
    currentEntry: Entry?,
    onStatusSelected: (statusId: Long, reasonId: Long?) -> Unit,
    onClearEntry: (Entry) -> Unit
) {
    var pendingStatusRequiringReason by remember(occurrence.id, currentEntry?.id) {
        mutableStateOf<StatusDef?>(null)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                occurrence.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            if (currentEntry != null) {
                TextButton(onClick = {
                    pendingStatusRequiringReason = null
                    onClearEntry(currentEntry)
                }) {
                    Text("Clear", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            statuses.forEach { status ->
                val isSelected = currentEntry?.statusId == status.id

                val scale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessHigh
                    ),
                    label = "chipBounce"
                )

                FilterChip(
                    modifier = Modifier.scale(scale),
                    selected = isSelected,
                    onClick = {
                        if (isSelected && currentEntry != null) {
                            pendingStatusRequiringReason = null
                            onClearEntry(currentEntry)
                        } else if (status.requiresReason) {
                            pendingStatusRequiringReason = status
                        } else {
                            pendingStatusRequiringReason = null
                            onStatusSelected(status.id, null)
                        }
                    },
                    label = { Text(status.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = parseColor(status.colorHex).copy(alpha = 0.3f)
                    )
                )
            }
        }

        val existingReasonText = currentEntry?.reasonId
            ?.let { id -> reasons.firstOrNull { it.id == id }?.text }
        if (existingReasonText != null && pendingStatusRequiringReason == null) {
            Text(
                "Reason: $existingReasonText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val statusNeedingReason = pendingStatusRequiringReason
        if (statusNeedingReason != null) {
            Text(
                "Reason for ${statusNeedingReason.name}:",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            LazyRow(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(reasons, key = { it.id }) { reason ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            onStatusSelected(statusNeedingReason.id, reason.id)
                            pendingStatusRequiringReason = null
                        },
                        label = { Text(reason.text) }
                    )
                }
            }
        }
    }
}

private fun dateHeading(date: LocalDate): String {
    val monthName = com.rekuro.app.domain.DateUtils.MONTH_NAMES[date.monthNumber - 1]
    return "${date.dayOfMonth} $monthName ${date.year}"
}
