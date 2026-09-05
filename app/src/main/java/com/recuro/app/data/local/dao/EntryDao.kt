package com.recuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.recuro.app.data.local.entity.Entry
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface EntryDao {

    /**
     * Upsert-by-(trackerId, occurrenceId, date): the unique index on Entry makes
     * REPLACE effectively "update if exists, insert otherwise" -- this is what
     * lets the day bottom sheet save with no explicit Save button.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: Entry): Long

    @Query(
        "SELECT * FROM entries WHERE trackerId = :trackerId AND date >= :start AND date <= :end"
    )
    fun observeForTrackerInRange(
        trackerId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<Entry>>

    @Query("DELETE FROM entries WHERE date < :cutoff")
    suspend fun deleteEntriesBefore(cutoff: LocalDate)
    @Query(
        "SELECT * FROM entries WHERE trackerId = :trackerId AND occurrenceId = :occurrenceId AND date = :date LIMIT 1"
    )
    suspend fun getForOccurrenceOnDate(
        trackerId: Long,
        occurrenceId: Long,
        date: LocalDate
    ): Entry?

    @Query("SELECT * FROM entries WHERE trackerId = :trackerId AND date = :date")
    fun observeForTrackerOnDate(
        trackerId: Long,
        date: LocalDate
    ): Flow<List<Entry>>

    @Query("DELETE FROM entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long)

    // ---- Search / filter (foundation for Part 3's Search screen) ----

    @Query(
        """
        SELECT * FROM entries
        WHERE trackerId = :trackerId
          AND reasonId = :reasonId
          AND date >= :start AND date <= :end
        ORDER BY date DESC
        """
    )
    fun searchByReason(
        trackerId: Long,
        reasonId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<Entry>>

    @Query(
        """
        SELECT * FROM entries
        WHERE trackerId = :trackerId AND statusId = :statusId
          AND date >= :start AND date <= :end
        ORDER BY date DESC
        """
    )
    fun searchByStatus(
        trackerId: Long,
        statusId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE trackerId = :trackerId")
    suspend fun getAllForTracker(trackerId: Long): List<Entry>
}
