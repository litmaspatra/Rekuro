package com.rekuro.app.ui.manage

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.model.PricingMode
import com.rekuro.app.ui.home.parseColor
import sh.calvin.reorderable.ReorderableColumn
import java.util.Locale

private val ACCENT_COLORS = listOf("#4CAF50", "#2196F3", "#9C27B0", "#FF9800", "#F44336", "#C86B4A")

@Composable
fun ManageTrackerScreen(viewModel: ManageTrackerViewModel, onBack: () -> Unit, onDeleted: () -> Unit) {
    val tracker by viewModel.tracker.collectAsStateWithLifecycle()
    val deleted by viewModel.deleted.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(deleted) { if (deleted) onDeleted() }

    var confirmingDelete by remember { mutableStateOf(false) }
    var newReasonText by remember { mutableStateOf("") }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            TextButton(onClick = onBack) { Text("‹ Back") }

            val current = tracker ?: return@Column

            var nameField by remember(current.tracker.id) { mutableStateOf(current.tracker.name) }

            Text("Manage tracker", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = nameField,
                onValueChange = { nameField = it },
                label = { Text("Name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 8.dp),
                singleLine = true
            )
            Button(onClick = { viewModel.rename(nameField) }) { Text("Save name") }

            Text("Color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 20.dp))
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ACCENT_COLORS.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(parseColor(hex), CircleShape)
                            .clickable { viewModel.updateColor(hex) }
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))

            // --- Prices & Reminders ---
            Text("Prices & reminders", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))

            if (current.tracker.pricingMode == PricingMode.PER_DAY) {
                var flatPriceText by remember(current.tracker.id, current.tracker.flatDayPrice) {
                    mutableStateOf(current.tracker.flatDayPrice?.let { formatPrice(it) } ?: "")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    OutlinedTextField(
                        value = flatPriceText,
                        onValueChange = { flatPriceText = it },
                        label = { Text("Flat price per day (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    TextButton(onClick = {
                        flatPriceText.toDoubleOrNull()?.let { viewModel.updateFlatDayPrice(it) }
                    }) { Text("Save") }
                }
            }

            current.occurrences.sortedBy { it.sortOrder }.forEach { occ ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(occ.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)

                    if (current.tracker.pricingMode == PricingMode.PER_OCCURRENCE) {
                        var priceText by remember(occ.id, occ.price) { mutableStateOf(formatPrice(occ.price)) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it },
                                label = { Text("Price (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            TextButton(onClick = {
                                priceText.toDoubleOrNull()?.let { viewModel.updateOccurrencePrice(occ, it) }
                            }) { Text("Save") }
                        }
                    }

                    val hasReminder = occ.reminderHour != null && occ.reminderMinute != null
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val timeLabel = if (hasReminder) {
                            String.format(Locale.US, "Reminder: %02d:%02d", occ.reminderHour, occ.reminderMinute)
                        } else {
                            "Daily reminder: Off"
                        }
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable {
                                val initH = occ.reminderHour ?: 8
                                val initM = occ.reminderMinute ?: 0
                                TimePickerDialog(context, { _, h, m ->
                                    viewModel.updateOccurrenceReminder(occ, h, m)
                                }, initH, initM, false).show()
                            }
                        )
                        Switch(
                            checked = hasReminder,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    TimePickerDialog(context, { _, h, m ->
                                        viewModel.updateOccurrenceReminder(occ, h, m)
                                    }, occ.reminderHour ?: 8, occ.reminderMinute ?: 0, false).show()
                                } else {
                                    viewModel.updateOccurrenceReminder(occ, null, null)
                                }
                            }
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))

            Text("Reasons", style = MaterialTheme.typography.titleSmall)
            Text(
                "Long-press ≡ and drag to reorder.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            DraggableReasonList(
                reasons = current.reasons.sortedBy { it.sortOrder },
                onReorder = { viewModel.reorderReasonsList(it) },
                onRemove = { viewModel.removeReason(it) }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                OutlinedTextField(
                    value = newReasonText,
                    onValueChange = { newReasonText = it },
                    label = { Text("New reason") },
                    modifier = Modifier.fillMaxWidth(0.7f),
                    singleLine = true
                )
                TextButton(onClick = {
                    viewModel.addReason(newReasonText)
                    newReasonText = ""
                }) { Text("Add") }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 20.dp))

            OutlinedButton(
                onClick = { viewModel.archive(); onBack() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Archive tracker")
            }
            Text(
                "Archiving hides it from the home screen but keeps all its history -- unarchive later from Archived.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            if (!confirmingDelete) {
                TextButton(onClick = { confirmingDelete = true }) {
                    Text("Delete permanently", color = MaterialTheme.colorScheme.error)
                }
            } else {
                Text(
                    "This deletes the tracker and ALL its history forever -- this cannot be undone.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
                Row(modifier = Modifier.padding(top = 8.dp)) {
                    TextButton(onClick = { confirmingDelete = false }) { Text("Cancel") }
                    Button(onClick = { viewModel.deletePermanently() }) { Text("Yes, delete forever") }
                }
            }
        }
    }
}

private fun formatPrice(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

@Composable
private fun DraggableReasonList(
    reasons: List<ReasonDef>,
    onReorder: (List<ReasonDef>) -> Unit,
    onRemove: (ReasonDef) -> Unit
) {
    var list by remember { mutableStateOf(reasons) }
    var isDragging by remember { mutableStateOf(false) }
    var pendingOrderIds by remember { mutableStateOf<List<Long>?>(null) }

    LaunchedEffect(reasons) {
        val incomingIds = reasons.map { it.id }
        if (!isDragging && (pendingOrderIds == null || pendingOrderIds == incomingIds)) {
            list = reasons
            if (pendingOrderIds == incomingIds) pendingOrderIds = null
        }
    }

    val haptic = LocalHapticFeedback.current

    ReorderableColumn(
        list = list,
        onSettle = { fromIndex, toIndex ->
            if (fromIndex in list.indices && toIndex in list.indices && fromIndex != toIndex) {
                val reordered = list.toMutableList().apply {
                    add(toIndex, removeAt(fromIndex))
                }
                list = reordered
                pendingOrderIds = reordered.map { it.id }
                onReorder(reordered)
            }
            isDragging = false
        },
        modifier = Modifier.fillMaxWidth()
    ) { _, reason, itemIsDragging ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .graphicsLayer {
                    val scale = if (itemIsDragging) 1.02f else 1f
                    scaleX = scale
                    scaleY = scale
                    alpha = if (itemIsDragging) 0.92f else 1f
                },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "≡",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .longPressDraggableHandle(
                        onDragStarted = {
                            isDragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragStopped = { isDragging = false }
                    )
            )
            Text(reason.text, modifier = Modifier.weight(1f))
            TextButton(onClick = { onRemove(reason) }) { Text("Remove") }
        }
    }
}
