package com.rekuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.rekuro.app.data.local.entity.Holiday
import kotlinx.coroutines.flow.Flow

@Dao
interface HolidayDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(holidays: List<Holiday>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(holiday: Holiday): Long

    @Delete
    suspend fun delete(holiday: Holiday)

    @Query("SELECT * FROM holidays ORDER BY month ASC, day ASC")
    fun observeAll(): Flow<List<Holiday>>

    @Query("SELECT COUNT(*) FROM holidays")
    suspend fun count(): Int

    /** Matches a specific (month, day) against either a recurring (year IS NULL) or exact-year holiday. */
    @Query("SELECT * FROM holidays WHERE month = :month AND day = :day AND (year IS NULL OR year = :year)")
    suspend fun findForDate(month: Int, day: Int, year: Int): List<Holiday>
}
