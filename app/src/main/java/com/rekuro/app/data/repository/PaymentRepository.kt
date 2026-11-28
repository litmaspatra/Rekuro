package com.rekuro.app.data.repository

import com.rekuro.app.data.local.dao.MonthlyPaymentDao
import com.rekuro.app.data.local.entity.MonthlyPayment
import com.rekuro.app.domain.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

class PaymentRepository(private val dao: MonthlyPaymentDao) {

    private fun key(ym: YearMonth) = "%04d-%02d".format(ym.year, ym.month)

    suspend fun isPaid(trackerId: Long, ym: YearMonth): Boolean =
        dao.getForMonth(trackerId, key(ym))?.paid == true

    fun observePaid(trackerId: Long, ym: YearMonth): Flow<MonthlyPayment?> =
        dao.observeForMonth(trackerId, key(ym))

    suspend fun allPaymentsForTracker(trackerId: Long): List<MonthlyPayment> =
        dao.getAllForTracker(trackerId)

    suspend fun setPaid(trackerId: Long, ym: YearMonth, paid: Boolean) {
        dao.upsert(
            MonthlyPayment(
                trackerId = trackerId,
                yearMonth = key(ym),
                paid = paid,
                paidAt = if (paid) Clock.System.now() else null
            )
        )
    }

    suspend fun restorePayment(trackerId: Long, yearMonth: String, paid: Boolean, paidAt: Instant?) {
        dao.upsert(
            MonthlyPayment(
                trackerId = trackerId,
                yearMonth = yearMonth,
                paid = paid,
                paidAt = paidAt
            )
        )
    }

    suspend fun pruneOldPayments(today: LocalDate = EntryRepository.todayInDeviceZone()) {
        dao.deleteBefore(key(YearMonth.fromDate(EntryRepository.retentionCutoff(today))))
    }
}
