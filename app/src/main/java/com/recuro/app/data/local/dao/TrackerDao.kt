package com.recuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.recuro.app.data.local.entity.Tracker
import com.recuro.app.data.local.entity.TrackerWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tracker: Tracker): Long

    @Update
    suspend fun update(tracker: Tracker)

    @Delete
    suspend fun delete(tracker: Tracker)

    @Query("SELECT * FROM trackers WHERE id = :trackerId")
    suspend fun getById(trackerId: Long): Tracker?

    @Transaction
    @Query("SELECT * FROM trackers WHERE id = :trackerId")
    fun observeWithDetails(trackerId: Long): Flow<TrackerWithDetails?>

    @Transaction
    @Query("SELECT * FROM trackers WHERE archived = 0 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveWithDetails(): Flow<List<TrackerWithDetails>>

    @Transaction
    @Query("SELECT * FROM trackers WHERE archived = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeArchivedWithDetails(): Flow<List<TrackerWithDetails>>

    @Query("SELECT COUNT(*) FROM trackers WHERE archived = 0")
    fun observeActiveTrackerCount(): Flow<Int>

    @Query("UPDATE trackers SET archived = 1 WHERE id = :trackerId")
    suspend fun archive(trackerId: Long)

    @Query("UPDATE trackers SET archived = 0 WHERE id = :trackerId")
    suspend fun unarchive(trackerId: Long)
}
