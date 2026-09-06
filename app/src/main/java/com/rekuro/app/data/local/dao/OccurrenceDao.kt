package com.rekuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rekuro.app.data.local.entity.Occurrence
import kotlinx.coroutines.flow.Flow

@Dao
interface OccurrenceDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(occurrence: Occurrence): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(occurrences: List<Occurrence>): List<Long>

    @Update
    suspend fun update(occurrence: Occurrence)

    @Delete
    suspend fun delete(occurrence: Occurrence)

    @Query("SELECT * FROM occurrences WHERE trackerId = :trackerId ORDER BY sortOrder ASC")
    fun observeForTracker(trackerId: Long): Flow<List<Occurrence>>

    @Query("SELECT * FROM occurrences WHERE id = :occurrenceId")
    suspend fun getById(occurrenceId: Long): Occurrence?

    @Query("SELECT COUNT(*) FROM occurrences WHERE trackerId = :trackerId")
    suspend fun countForTracker(trackerId: Long): Int
}
