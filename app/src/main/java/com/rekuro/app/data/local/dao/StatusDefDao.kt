package com.rekuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rekuro.app.data.local.entity.StatusDef
import kotlinx.coroutines.flow.Flow

@Dao
interface StatusDefDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(status: StatusDef): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(statuses: List<StatusDef>): List<Long>

    @Update
    suspend fun update(status: StatusDef)

    @Delete
    suspend fun delete(status: StatusDef)

    @Query("SELECT * FROM status_defs WHERE trackerId = :trackerId ORDER BY sortOrder ASC")
    fun observeForTracker(trackerId: Long): Flow<List<StatusDef>>

    @Query("SELECT * FROM status_defs WHERE id = :statusId")
    suspend fun getById(statusId: Long): StatusDef?

    @Query("SELECT * FROM status_defs WHERE trackerId = :trackerId AND isDefault = 1 LIMIT 1")
    suspend fun getDefaultForTracker(trackerId: Long): StatusDef?
}
