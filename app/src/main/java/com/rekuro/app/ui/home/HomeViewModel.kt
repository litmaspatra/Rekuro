package com.rekuro.app.ui.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rekuro.app.data.local.entity.Entry
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.MonthData
import com.rekuro.app.data.repository.PaymentRepository
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.domain.YearMonth
import com.rekuro.app.widget.WidgetRefresher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class PaymentReminder(val yearMonth: YearMonth, val totalAmount: Double)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val trackerRepository: TrackerRepository,
    private val entryRepository: EntryRepository,
    private val paymentRepository: PaymentRepository,
    private val appContext: Context
) : ViewModel() {

    private val yearMonthFlow = MutableStateFlow(YearMonth.current())
    private val selectedTrackerIdFlow = MutableStateFlow<Long?>(null)
    private val selectedDateFlow = MutableStateFlow<LocalDate?>(null)
    private val paymentRefresh = MutableStateFlow(0)

    val trackers: StateFlow<List<TrackerWithDetails>?> = trackerRepository.observeActiveTrackers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Falls back to the first tracker whenever nothing (or a deleted tracker) is selected. */
    val selectedTracker: StateFlow<TrackerWithDetails?> =
        combine(trackers, selectedTrackerIdFlow) { list, id ->
            list?.firstOrNull { it.tracker.id == id } ?: list?.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val yearMonth: StateFlow<YearMonth> = yearMonthFlow

    val monthData: StateFlow<MonthData?> =
        combine(selectedTracker, yearMonthFlow) { tracker, ym -> tracker to ym }
            .flatMapLatest { (tracker, ym) ->
                if (tracker == null) flowOf(null)
                else entryRepository.observeMonthData(tracker, ym.firstDay(), ym.lastDay())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedDate: StateFlow<LocalDate?> = selectedDateFlow

    val entriesForSelectedDate: StateFlow<List<Entry>> =
        combine(selectedTracker, selectedDateFlow) { tracker, date -> tracker to date }
            .flatMapLatest { (tracker, date) ->
                if (tracker == null || date == null) flowOf(emptyList())
                else entryRepository.observeEntriesForTrackerOnDate(tracker.tracker.id, date)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentReminder: StateFlow<PaymentReminder?> =
        combine(selectedTracker, paymentRefresh) { tracker, _ -> tracker }
            .flatMapLatest { tracker ->
                if (tracker == null) flowOf<PaymentReminder?>(null) else flow<PaymentReminder?> {
                    val today = EntryRepository.todayInDeviceZone()
                    var cursor = YearMonth.fromDate(today).previous()
                    val retainedEndedMonths = buildList {
                        repeat(5) {
                            add(cursor)
                            cursor = cursor.previous()
                        }
                    }.asReversed()

                    var reminder: PaymentReminder? = null
                    for (ym in retainedEndedMonths) {
                        if (paymentRepository.isPaid(tracker.tracker.id, ym)) continue
                        val amount = entryRepository
                            .observeMonthData(tracker, ym.firstDay(), ym.lastDay(), today)
                            .first()
                            .summary
                            .totalAmount
                        if (amount > 0.0) {
                            reminder = PaymentReminder(ym, amount)
                            break
                        }
                    }
                    emit(reminder)
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun selectTracker(trackerId: Long) {
        selectedTrackerIdFlow.value = trackerId
    }

    fun goToPreviousMonth() {
        yearMonthFlow.value = yearMonthFlow.value.previous()
    }

    fun goToNextMonth() {
        yearMonthFlow.value = yearMonthFlow.value.next()
    }

    fun goToCurrentMonth() {
        yearMonthFlow.value = YearMonth.current()
    }

    fun onDayClicked(date: LocalDate) {
        selectedDateFlow.value = date
    }

    fun dismissDaySheet() {
        selectedDateFlow.value = null
    }

    fun markPaymentPaid() {
        val reminder = paymentReminder.value ?: return
        val trackerId = selectedTracker.value?.tracker?.id ?: return
        viewModelScope.launch {
            paymentRepository.setPaid(trackerId, reminder.yearMonth, true)
            paymentRefresh.value++
        }
    }

    /** No Save button anywhere in the day sheet -- every tap here writes immediately. */
    fun recordEntry(occurrenceId: Long, statusId: Long, reasonId: Long?) {
        val trackerId = selectedTracker.value?.tracker?.id ?: return
        val date = selectedDateFlow.value ?: return
        viewModelScope.launch {
            entryRepository.recordEntry(trackerId, occurrenceId, date, statusId, reasonId)
            // Keep any home screen widget showing this tracker in sync -- widgets
            // live in a separate process and don't see this write on their own.
            WidgetRefresher.refreshAll(appContext)
        }
    }
}
