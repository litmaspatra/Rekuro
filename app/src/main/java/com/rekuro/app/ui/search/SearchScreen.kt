package com.rekuro.app.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt

private val FILTER_LABELS = mapOf(
    SearchFilterType.MISSED to "Missed",
    SearchFilterType.PENDING to "Pending",
    SearchFilterType.SKIPPED to "Skipped",
    SearchFilterType.REASON to "By Reason"
)

@Composable
fun SearchScreen(viewModel: SearchViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold { padding ->
        Column(modifier = Modifier.padding(padding).padding(horizontal = 20.dp)) {
            TextButton(onClick = onBack) { Text("\u2039 Back") }

            Text(
                "Search -- ${state.tracker?.tracker?.name ?: ""}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FILTER_LABELS.entries.toList()) { (type, label) ->
                    FilterChip(
                        selected = state.filterType == type,
                        onClick = { viewModel.setFilterType(type) },
                        label = { Text(label) }
                    )
                }
            }

            if (state.filterType == SearchFilterType.REASON) {
                val reasons = state.tracker?.reasons.orEmpty()
                LazyRow(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(reasons) { reason ->
                        FilterChip(
                            selected = state.selectedReasonId == reason.id,
                            onClick = { viewModel.setReason(reason.id) },
                            label = { Text(reason.text) }
                        )
                    }
                }
            }

            Text(
                "Last 6 months, ${state.results.size} result${if (state.results.size == 1) "" else "s"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                items(state.results) { row ->
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("${row.date.dayOfMonth}/${row.date.monthNumber}/${row.date.year} -- ${row.occurrenceLabel}")
                                if (row.statusName != null || row.reasonText != null) {
                                    Text(
                                        listOfNotNull(row.statusName, row.reasonText).joinToString(" -- "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (row.amount > 0.0) {
                                Text("\u20B9${row.amount.roundToInt()}", fontWeight = FontWeight.Medium)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
