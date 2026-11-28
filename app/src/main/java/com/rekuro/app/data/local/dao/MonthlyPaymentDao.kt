package com.rekuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rekuro.app.data.local.entity.MonthlyPayment
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyPaymentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: MonthlyPayment)

    @Query("SELECT * FROM monthly_payments WHERE trackerId = :trackerId AND yearMonth = :yearMonth LIMIT 1")
    suspend fun getForMonth(trackerId: Long, yearMonth: String): MonthlyPayment?

    @Query("SELECT * FROM monthly_payments WHERE trackerId = :trackerId AND yearMonth = :yearMonth LIMIT 1")
    fun observeForMonth(trackerId: Long, yearMonth: String): Flow<MonthlyPayment?>

    @Query("SELECT * FROM monthly_payments WHERE trackerId = :trackerId")
    suspend fun getAllForTracker(trackerId: Long): List<MonthlyPayment>

    @Query("DELETE FROM monthly_payments WHERE yearMonth < :cutoffMonth")
    suspend fun deleteBefore(cutoffMonth: String)
}
