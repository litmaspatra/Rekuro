package com.recuro.app.ui.stats

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recuro.app.ui.common.localizedMonthLabel
import com.recuro.app.ui.home.parseColor
import kotlin.math.roundToInt

@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

// Copy delegated properties into local vals so Kotlin can smart-cast them.
    val summary = state.summary
    val tracker = state.tracker
    val insights = state.insights

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            TextButton(
                onClick = onBack
            ) {
                Text("‹ Back")
            }

            // ---------------------------------------------------------
            // MONTH NAVIGATION
            // ---------------------------------------------------------

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = viewModel::goToPreviousMonth
                ) {
                    Text(
                        "‹",
                        fontSize = 22.sp
                    )
                }

                Text(
                    localizedMonthLabel(state.yearMonth),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                IconButton(
                    onClick = viewModel::goToNextMonth
                ) {
                    Text(
                        "›",
                        fontSize = 22.sp
                    )
                }
            }

            // ---------------------------------------------------------
            // STATISTICS
            // ---------------------------------------------------------

            if (summary != null && tracker != null) {
                val accent = parseColor(tracker.tracker.colorHex)

                val daysInMonth =
                    com.recuro.app.domain.DateUtils.daysInMonth(
                        state.yearMonth.year,
                        state.yearMonth.month
                    )

                val avgPerDay =
                    summary.totalAmount /
                            daysInMonth.coerceAtLeast(1)

                val avgPerMonth =
                    insights?.avgAmountPerMonth ?: 0.0

                val stats = listOf(
                    "Completed" to summary.receivedOccurrences.toString(),
                    "Skipped" to summary.skippedOccurrences.toString(),
                    "Total Amount" to
                            "₹${summary.totalAmount.roundToInt()}",
                    "Average/day" to
                            "₹${avgPerDay.roundToInt()}",
                    "Average/month" to
                            "₹${avgPerMonth.roundToInt()}"
                )

                Column(
                    modifier = Modifier.padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    stats.chunked(2).forEach { rowStats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            rowStats.forEach { (label, value) ->
                                StatTile(label, value, accent, Modifier.weight(1f))
                            }
                            if (rowStats.size == 1) {
                                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                // -----------------------------------------------------
                // INSIGHTS
                // -----------------------------------------------------

                if (
                    insights != null &&
                    insights.reasonFrequencies.isNotEmpty()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 20.dp)
                    ) {
                        Text(
                            "Based on your last " +
                                    "${insights.monthsCounted} month" +
                                    if (insights.monthsCounted == 1) {
                                        ""
                                    } else {
                                        "s"
                                    } +
                                    ":",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        insights.reasonFrequencies.forEach { freq ->
                            Text(
                                "• ${freq.reasonText} -- " +
                                        formatFrequency(freq.averagePerMonth),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }

                // -----------------------------------------------------
                // EXPORT
                // -----------------------------------------------------

                val context = LocalContext.current

                Row(
                    modifier = Modifier.padding(top = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.exportCsv(context) { intent ->
                                context.startActivity(
                                    Intent.createChooser(
                                        intent,
                                        "Share CSV report"
                                    )
                                )
                            }
                        }
                    ) {
                        Text("Export CSV")
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.exportPdf(context) { intent ->
                                context.startActivity(
                                    Intent.createChooser(
                                        intent,
                                        "Share PDF report"
                                    )
                                )
                            }
                        }
                    ) {
                        Text("Export PDF")
                    }
                }
            }
        }
    }


}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )

        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }


}

/**

"~3 times a month", or "~12 times a month (~3/week)" once it's frequent

enough that a weekly figure is more intuitive than a monthly one.
 */
private fun formatFrequency(avgPerMonth: Double): String {
    val perMonth = avgPerMonth
        .roundToInt()
        .coerceAtLeast(1)

    return if (avgPerMonth >= 4) {
        val perWeek = (avgPerMonth / 4.345)
            .roundToInt()
            .coerceAtLeast(1)

        "~$perMonth times a month (~$perWeek/week)"


    } else {
        "~$perMonth times a month"
    }
}
