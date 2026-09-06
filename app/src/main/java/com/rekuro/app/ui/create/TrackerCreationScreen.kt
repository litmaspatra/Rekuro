@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.rekuro.app.ui.create

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rekuro.app.data.model.PricingMode
import com.rekuro.app.data.model.ScheduleType
import com.rekuro.app.data.model.SkipRuleType
import com.rekuro.app.ui.home.parseColor
import kotlinx.datetime.LocalDate

private val ACCENT_COLORS = listOf(
    "#4CAF50" to "Green", "#2196F3" to "Blue", "#9C27B0" to "Purple",
    "#FF9800" to "Orange", "#F44336" to "Red"
)

private val STEP_TITLES = listOf(
    "Name your tracker", "Pick an icon", "Occurrences", "Pricing", "Schedule", "Skip rules"
)

@Composable
fun TrackerCreationScreen(
    viewModel: TrackerCreationViewModel,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.createdTrackerId) {
        if (state.createdTrackerId != null) onDone()
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) { Text("Cancel") }
                Text(
                    "Step ${state.step + 1} of ${state.totalSteps}",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            LinearProgressIndicator(
                progress = { (state.step + 1) / state.totalSteps.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            Text(
                STEP_TITLES[state.step],
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                when (state.step) {
                    0 -> NameStep(state.name, viewModel::updateName)
                    1 -> IconStep(state.icon, state.colorHex, viewModel::updateIcon, viewModel::updateColor)
                    2 -> OccurrencesStep(state, viewModel)
                    3 -> PricingStep(state, viewModel)
                    4 -> ScheduleStep(state, viewModel)
                    5 -> SkipRulesStep(state, viewModel)
                }
            }

            if (state.error != null) {
                Text(
                    state.error!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = viewModel::previousStep,
                    enabled = state.step > 0
                ) { Text("Back") }

                if (state.step == state.totalSteps - 1) {
                    Button(
                        onClick = viewModel::submit,
                        enabled = state.canGoNext && !state.isSaving
                    ) { Text(if (state.isSaving) "Creating..." else "Create Tracker") }
                } else {
                    Button(
                        onClick = viewModel::nextStep,
                        enabled = state.canGoNext
                    ) { Text("Next") }
                }
            }
        }
    }
}

@Composable
private fun NameStep(name: String, onNameChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("Tracker name") },
        placeholder = { Text("e.g. Tiffin, Milk, Newspaper") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
    Text(
        "Tip: naming it \"Milk\", \"Tiffin\", or \"Maid\" auto-picks matching default statuses -- you can fine-tune these later in Settings.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
private fun IconStep(icon: String, colorHex: String, onIconChange: (String) -> Unit, onColorChange: (String) -> Unit) {
    Text("Icon", style = MaterialTheme.typography.titleSmall)
    Row(
        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PRESET_ICONS.forEach { preset ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (preset == icon) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape
                    )
                    .clickable { onIconChange(preset) },
                contentAlignment = Alignment.Center
            ) { Text(preset, style = MaterialTheme.typography.titleLarge) }
        }
    }
    OutlinedTextField(
        value = icon,
        onValueChange = onIconChange,
        label = { Text("Or type any emoji") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )

    Text("Color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 20.dp))
    Row(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ACCENT_COLORS.forEach { (hex, _) ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(parseColor(hex), CircleShape)
                    .then(
                        if (hex == colorHex) Modifier.background(
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f),
                            CircleShape
                        ) else Modifier
                    )
                    .clickable { onColorChange(hex) }
            )
        }
    }
}

@Composable
private fun OccurrencesStep(state: TrackerCreationState, vm: TrackerCreationViewModel) {
    val labels = state.occurrenceLabels

    Text(
        "How many times a day is this delivered/attended? (max $MAX_OCCURRENCES)",
        style = MaterialTheme.typography.bodyMedium
    )
    Row(
        modifier = Modifier.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = { vm.setOccurrenceCount(labels.size - 1) }, enabled = labels.size > 1) { Text("-") }
        Text(labels.size.toString(), style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = { vm.setOccurrenceCount(labels.size + 1) }, enabled = labels.size < MAX_OCCURRENCES) { Text("+") }
    }

    labels.forEachIndexed { index, label ->
        OutlinedTextField(
            value = label,
            onValueChange = { vm.updateOccurrenceLabel(index, it) },
            label = { Text("Occurrence ${index + 1} label") },
            placeholder = { Text("e.g. Morning, Evening, Lunch") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            singleLine = true
        )

        val remindOn = state.reminderEnabled.getOrElse(index) { false }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.toggleReminder(index) }
                .padding(bottom = if (remindOn) 4.dp else 12.dp)
        ) {
            androidx.compose.material3.Checkbox(checked = remindOn, onCheckedChange = { vm.toggleReminder(index) })
            Text("Remind me daily", style = MaterialTheme.typography.bodySmall)
        }

        if (remindOn) {
            ReminderTimeFields(
                hour = state.reminderHours.getOrElse(index) { 8 },
                minute = state.reminderMinutes.getOrElse(index) { 0 },
                onTimeChange = { h, m -> vm.setReminderTime(index, h, m) }
            )
        }
    }
}

@Composable
private fun ReminderTimeFields(hour: Int, minute: Int, onTimeChange: (Int, Int) -> Unit) {
    // Local string buffers, NOT bound directly to the (clamped) Int state --
    // otherwise every intermediate state while typing (empty, "0", a value
    // mid-edit) immediately snaps back to the old value, since the clamp logic
    // rejects it before the user finishes typing. Only commits upward once the
    // text is a genuinely valid, complete number.
    var hourText by remember { mutableStateOf(hour.toString()) }
    var minuteText by remember { mutableStateOf(minute.toString()) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 16.dp)
    ) {
        OutlinedTextField(
            value = hourText,
            onValueChange = { text ->
                val digits = text.filter(Char::isDigit).take(2)
                hourText = digits
                digits.toIntOrNull()?.let { h -> if (h in 0..23) onTimeChange(h, minute) }
            },
            label = { Text("HH (24h)") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.size(width = 90.dp, height = 64.dp),
            singleLine = true
        )
        OutlinedTextField(
            value = minuteText,
            onValueChange = { text ->
                val digits = text.filter(Char::isDigit).take(2)
                minuteText = digits
                digits.toIntOrNull()?.let { m -> if (m in 0..59) onTimeChange(hour, m) }
            },
            label = { Text("MM") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.size(width = 90.dp, height = 64.dp),
            singleLine = true
        )
    }
}

@Composable
private fun PricingStep(state: TrackerCreationState, vm: TrackerCreationViewModel) {
    val hasMultipleOccurrences = state.occurrenceLabels.size > 1

    if (hasMultipleOccurrences) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            RadioButton(
                selected = state.pricingMode == PricingMode.PER_OCCURRENCE,
                onClick = { vm.setPricingMode(PricingMode.PER_OCCURRENCE) }
            )
            Text("Price per occurrence (e.g. \u20B950 per meal)", modifier = Modifier.clickable {
                vm.setPricingMode(PricingMode.PER_OCCURRENCE)
            })
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            RadioButton(
                selected = state.pricingMode == PricingMode.PER_DAY,
                onClick = { vm.setPricingMode(PricingMode.PER_DAY) }
            )
            Text("One flat price per day (e.g. \u20B9100/day)", modifier = Modifier.clickable {
                vm.setPricingMode(PricingMode.PER_DAY)
            })
        }
    } else {
        // Only one occurrence per day -- per-occurrence and per-day pricing are
        // mathematically identical here, so there's nothing meaningful to choose.
        // Always store it as PER_OCCURRENCE under the hood; the field below is
        // just labeled generically since there's only one slot to price anyway.
        LaunchedEffect(Unit) {
            if (state.pricingMode != PricingMode.PER_OCCURRENCE) vm.setPricingMode(PricingMode.PER_OCCURRENCE)
        }
    }

    if (state.pricingMode == PricingMode.PER_OCCURRENCE) {
        state.occurrenceLabels.forEachIndexed { index, label ->
            OutlinedTextField(
                value = state.occurrencePrices.getOrElse(index) { 0.0 }.let { if (it == 0.0) "" else it.toString() },
                onValueChange = { text -> vm.updateOccurrencePrice(index, text.toDoubleOrNull() ?: 0.0) },
                label = { Text(if (hasMultipleOccurrences) "$label price (\u20B9)" else "Price per day (\u20B9)") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                singleLine = true
            )
        }
    } else {
        OutlinedTextField(
            value = if (state.flatDayPrice == 0.0) "" else state.flatDayPrice.toString(),
            onValueChange = { text -> vm.updateFlatDayPrice(text.toDoubleOrNull() ?: 0.0) },
            label = { Text("Flat price per day (\u20B9)") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

private val SCHEDULE_OPTIONS = listOf(
    ScheduleType.DAILY to "Daily",
    ScheduleType.WEEKDAYS to "Weekdays (Mon-Fri)",
    ScheduleType.WEEKENDS to "Weekends (Sat-Sun)",
    ScheduleType.CUSTOM_WEEKDAYS to "Custom weekdays",
    ScheduleType.ALTERNATE_DAYS to "Alternate days",
    ScheduleType.EVERY_X_DAYS to "Every X days"
)

private val WEEKDAY_LABELS = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

@Composable
private fun ScheduleStep(state: TrackerCreationState, vm: TrackerCreationViewModel) {
    SCHEDULE_OPTIONS.forEach { (type, label) ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.setScheduleType(type) }
        ) {
            RadioButton(selected = state.scheduleType == type, onClick = { vm.setScheduleType(type) })
            Text(label)
        }
    }

    if (state.scheduleType == ScheduleType.CUSTOM_WEEKDAYS) {
        Text("Pick the days", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WEEKDAY_LABELS.forEach { (iso, label) ->
                FilterChip(
                    selected = iso in state.customWeekdays,
                    onClick = { vm.toggleCustomWeekday(iso) },
                    label = { Text(label) }
                )
            }
        }
    }

    if (state.scheduleType == ScheduleType.EVERY_X_DAYS) {
        OutlinedTextField(
            value = state.everyXDays.toString(),
            onValueChange = { text -> vm.setEveryXDays(text.toIntOrNull() ?: 1) },
            label = { Text("Repeat every N days") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            singleLine = true
        )
    }

    if (state.scheduleType == ScheduleType.ALTERNATE_DAYS || state.scheduleType == ScheduleType.EVERY_X_DAYS) {
        Text(
            "Counting starts from today -- you can adjust the starting date later in Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

private val SKIP_RULE_OPTIONS = listOf(
    SkipRuleType.SUNDAYS to "Sundays",
    SkipRuleType.SECOND_SATURDAY to "Second Saturday",
    SkipRuleType.FOURTH_SATURDAY to "Fourth Saturday",
    SkipRuleType.FIRST_MONDAY_OF_MONTH to "Every first Monday",
    SkipRuleType.NATIONAL_HOLIDAYS to "National holidays"
)

@Composable
private fun SkipRulesStep(state: TrackerCreationState, vm: TrackerCreationViewModel) {
    Text(
        "Dates matching any selected rule are treated as not-scheduled -- no green/red dot, no charge.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 12.dp)
    )

    SKIP_RULE_OPTIONS.forEach { (rule, label) ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.toggleSkipRule(rule) }
        ) {
            FilterChip(
                selected = rule in state.skipRules,
                onClick = { vm.toggleSkipRule(rule) },
                label = { Text(label) },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }

    Text("Skip specific weekday(s)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
    Text(
        "e.g. you fast on Saturdays, so this tracker should never expect anything that day.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        WEEKDAY_LABELS.forEach { (iso, label) ->
            FilterChip(
                selected = iso in state.skipWeekdays,
                onClick = { vm.toggleSkipWeekday(iso) },
                label = { Text(label) }
            )
        }
    }

    Text("Custom dates", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
    CustomDatePicker(onAdd = vm::addCustomSkipDate)

    if (state.customSkipDates.isNotEmpty()) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            state.customSkipDates.sorted().forEach { date ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${date.dayOfMonth}/${date.monthNumber}/${date.year}")
                    TextButton(onClick = { vm.removeCustomSkipDate(date) }) { Text("Remove") }
                }
            }
        }
    }
}

@Composable
private fun CustomDatePicker(onAdd: (LocalDate) -> Unit) {
    var day by remember { mutableStateOf("") }
    var month by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = day, onValueChange = { day = it.filter(Char::isDigit).take(2) },
            label = { Text("DD") }, modifier = Modifier.padding(vertical = 4.dp).size(width = 70.dp, height = 64.dp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            value = month, onValueChange = { month = it.filter(Char::isDigit).take(2) },
            label = { Text("MM") }, modifier = Modifier.size(width = 70.dp, height = 64.dp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        OutlinedTextField(
            value = year, onValueChange = { year = it.filter(Char::isDigit).take(4) },
            label = { Text("YYYY") }, modifier = Modifier.size(width = 90.dp, height = 64.dp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true
        )
        Button(onClick = {
            val d = day.toIntOrNull()
            val m = month.toIntOrNull()
            val y = year.toIntOrNull()
            if (d != null && m != null && y != null) {
                try {
                    onAdd(LocalDate(y, m, d))
                    day = ""; month = ""; year = ""
                } catch (e: IllegalArgumentException) {
                    // Invalid date (e.g. 31/02) -- silently ignored, fields stay filled so the
                    // user can correct them. A visible inline error is a Part 4 polish item.
                }
            }
        }) { Text("Add") }
    }
}
