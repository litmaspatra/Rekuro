package com.recuro.app.ui.create

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.recuro.app.data.local.entity.Occurrence
import com.recuro.app.data.local.entity.Tracker
import com.recuro.app.data.model.PricingMode
import com.recuro.app.data.model.ScheduleType
import com.recuro.app.data.model.SkipRuleType
import com.recuro.app.data.repository.EntryRepository
import com.recuro.app.data.repository.TrackerRepository
import com.recuro.app.domain.TrackerTemplates
import com.recuro.app.notification.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

/** Max occurrences per day, per PRD section 8. */
const val MAX_OCCURRENCES = 10

data class TrackerCreationState(
    val step: Int = 0,
    val name: String = "",
    val icon: String = "\uD83D\uDCE6", // 📦 default box icon until the user picks one
    val colorHex: String = "#4CAF50",
    val occurrenceLabels: List<String> = listOf("Single"),
    val pricingMode: PricingMode = PricingMode.PER_OCCURRENCE,
    val occurrencePrices: List<Double> = listOf(0.0),
    val flatDayPrice: Double = 0.0,
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    val customWeekdays: Set<Int> = emptySet(), // 1=Mon..7=Sun
    val everyXDays: Int = 2,
    val skipRules: Set<SkipRuleType> = emptySet(),
    val customSkipDates: List<LocalDate> = emptyList(),
    val skipWeekdays: Set<Int> = emptySet(),
    val reminderEnabled: List<Boolean> = listOf(false),
    val reminderHours: List<Int> = listOf(8),
    val reminderMinutes: List<Int> = listOf(0),
    val isSaving: Boolean = false,
    val createdTrackerId: Long? = null,
    val error: String? = null
) {
    val canGoNext: Boolean
        get() = when (step) {
            0 -> name.isNotBlank()
            1 -> icon.isNotBlank()
            2 -> occurrenceLabels.isNotEmpty() && occurrenceLabels.all { it.isNotBlank() }
            3 -> when (pricingMode) {
                PricingMode.PER_OCCURRENCE -> occurrencePrices.size == occurrenceLabels.size
                PricingMode.PER_DAY -> flatDayPrice >= 0.0
            }
            4 -> when (scheduleType) {
                ScheduleType.CUSTOM_WEEKDAYS -> customWeekdays.isNotEmpty()
                ScheduleType.EVERY_X_DAYS -> everyXDays > 0
                else -> true
            }
            else -> true
        }

    val totalSteps = 6
}

/** Common preset icons matching the PRD's tracker examples -- user can also type any emoji. */
val PRESET_ICONS = listOf("\uD83C\uDF71", "\uD83E\uDD5B", "\uD83D\uDCF0", "\uD83E\uDDF9", "\uD83D\uDEB0", "\uD83E\uDDFA", "\uD83D\uDCDA")
// 🍱 🥛 📰 🧹 🚰 🧺 📚

class TrackerCreationViewModel(
    private val trackerRepository: TrackerRepository,
    private val appContext: Context
) : ViewModel() {

    private val _state = MutableStateFlow(TrackerCreationState())
    val state: StateFlow<TrackerCreationState> = _state.asStateFlow()

    fun updateName(name: String) = _state.update { it.copy(name = name) }
    fun updateIcon(icon: String) = _state.update { it.copy(icon = icon) }
    fun updateColor(colorHex: String) = _state.update { it.copy(colorHex = colorHex) }

    fun setOccurrenceCount(count: Int) = _state.update { s ->
        val clamped = count.coerceIn(1, MAX_OCCURRENCES)
        val labels = List(clamped) { index -> s.occurrenceLabels.getOrElse(index) { "Slot ${index + 1}" } }
        val prices = List(clamped) { index -> s.occurrencePrices.getOrElse(index) { 0.0 } }
        val reminderOn = List(clamped) { index -> s.reminderEnabled.getOrElse(index) { false } }
        val reminderH = List(clamped) { index -> s.reminderHours.getOrElse(index) { 8 } }
        val reminderM = List(clamped) { index -> s.reminderMinutes.getOrElse(index) { 0 } }
        s.copy(
            occurrenceLabels = labels,
            occurrencePrices = prices,
            reminderEnabled = reminderOn,
            reminderHours = reminderH,
            reminderMinutes = reminderM
        )
    }

    fun updateOccurrenceLabel(index: Int, label: String) = _state.update { s ->
        s.copy(occurrenceLabels = s.occurrenceLabels.toMutableList().also { it[index] = label })
    }

    fun toggleReminder(index: Int) = _state.update { s ->
        s.copy(reminderEnabled = s.reminderEnabled.toMutableList().also { it[index] = !it[index] })
    }

    fun setReminderTime(index: Int, hour: Int, minute: Int) = _state.update { s ->
        s.copy(
            reminderHours = s.reminderHours.toMutableList().also { it[index] = hour.coerceIn(0, 23) },
            reminderMinutes = s.reminderMinutes.toMutableList().also { it[index] = minute.coerceIn(0, 59) }
        )
    }

    fun setPricingMode(mode: PricingMode) = _state.update { it.copy(pricingMode = mode) }

    fun updateOccurrencePrice(index: Int, price: Double) = _state.update { s ->
        s.copy(occurrencePrices = s.occurrencePrices.toMutableList().also { it[index] = price })
    }

    fun updateFlatDayPrice(price: Double) = _state.update { it.copy(flatDayPrice = price) }

    fun setScheduleType(type: ScheduleType) = _state.update { it.copy(scheduleType = type) }

    fun toggleCustomWeekday(isoDay: Int) = _state.update { s ->
        val updated = if (isoDay in s.customWeekdays) s.customWeekdays - isoDay else s.customWeekdays + isoDay
        s.copy(customWeekdays = updated)
    }

    fun setEveryXDays(days: Int) = _state.update { it.copy(everyXDays = days.coerceAtLeast(1)) }

    fun toggleSkipRule(rule: SkipRuleType) = _state.update { s ->
        val updated = if (rule in s.skipRules) s.skipRules - rule else s.skipRules + rule
        s.copy(skipRules = updated)
    }

    fun toggleSkipWeekday(isoDay: Int) = _state.update { s ->
        val updated = if (isoDay in s.skipWeekdays) s.skipWeekdays - isoDay else s.skipWeekdays + isoDay
        s.copy(
            skipWeekdays = updated,
            // Same auto-managed pattern as custom dates -- picking a day implies
            // the rule is active, clearing all days implies it isn't.
            skipRules = if (updated.isEmpty()) s.skipRules - SkipRuleType.SPECIFIC_WEEKDAYS
            else s.skipRules + SkipRuleType.SPECIFIC_WEEKDAYS
        )
    }

    fun addCustomSkipDate(date: LocalDate) = _state.update { s ->
        if (date in s.customSkipDates) s
        else s.copy(
            customSkipDates = s.customSkipDates + date,
            // Adding a custom date implies the rule should be active -- no need
            // for the user to separately toggle the "Custom dates" chip too.
            skipRules = s.skipRules + SkipRuleType.CUSTOM_DATES
        )
    }

    fun removeCustomSkipDate(date: LocalDate) = _state.update { s ->
        val remaining = s.customSkipDates - date
        s.copy(
            customSkipDates = remaining,
            skipRules = if (remaining.isEmpty()) s.skipRules - SkipRuleType.CUSTOM_DATES else s.skipRules
        )
    }

    fun nextStep() = _state.update { it.copy(step = (it.step + 1).coerceAtMost(it.totalSteps - 1)) }
    fun previousStep() = _state.update { it.copy(step = (it.step - 1).coerceAtLeast(0)) }

    fun submit() {
        val s = _state.value
        if (!s.canGoNext || s.isSaving) return

        _state.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val tracker = Tracker(
                    name = s.name.trim(),
                    icon = s.icon,
                    colorHex = s.colorHex,
                    scheduleType = s.scheduleType,
                    customWeekdays = s.customWeekdays.toList(),
                    everyXDays = if (s.scheduleType == ScheduleType.EVERY_X_DAYS) s.everyXDays else null,
                    scheduleAnchorDate = if (s.scheduleType == ScheduleType.ALTERNATE_DAYS ||
                        s.scheduleType == ScheduleType.EVERY_X_DAYS
                    ) EntryRepository.todayInDeviceZone() else null,
                    skipRules = s.skipRules.toList(),
                    customSkipDates = s.customSkipDates,
                    skipWeekdays = s.skipWeekdays.toList(),
                    pricingMode = s.pricingMode,
                    flatDayPrice = if (s.pricingMode == PricingMode.PER_DAY) s.flatDayPrice else null,
                    createdAt = Clock.System.now()
                )

                val occurrences = s.occurrenceLabels.mapIndexed { index, label ->
                    Occurrence(
                        trackerId = 0,
                        label = label,
                        price = if (s.pricingMode == PricingMode.PER_OCCURRENCE) {
                            s.occurrencePrices.getOrElse(index) { 0.0 }
                        } else 0.0,
                        sortOrder = index,
                        reminderHour = if (s.reminderEnabled.getOrElse(index) { false }) s.reminderHours.getOrElse(index) { 8 } else null,
                        reminderMinute = if (s.reminderEnabled.getOrElse(index) { false }) s.reminderMinutes.getOrElse(index) { 0 } else null
                    )
                }

                val statuses = TrackerTemplates.defaultStatuses(s.name)
                val reasons = TrackerTemplates.defaultReasons(s.name)

                val id = trackerRepository.createTracker(tracker, occurrences, statuses, reasons)

                // Schedule alarms for whichever occurrences ended up with a
                // reminder -- needs the just-created occurrence IDs, hence the
                // re-fetch (createTracker only hands back the tracker ID).
                val created = trackerRepository.observeTracker(id).first()
                created?.occurrences?.forEach { occ ->
                    val hour = occ.reminderHour
                    val minute = occ.reminderMinute
                    if (hour != null && minute != null) {
                        ReminderScheduler.schedule(appContext, id, occ.id, hour, minute)
                    }
                }

                _state.update { it.copy(isSaving = false, createdTrackerId = id) }
            } catch (e: Exception) {
                _state.update { it.copy(isSaving = false, error = e.message ?: "Something went wrong -- please try again.") }
            }
        }
    }
}
