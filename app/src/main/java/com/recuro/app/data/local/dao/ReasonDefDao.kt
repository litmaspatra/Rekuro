package com.recuro.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.recuro.app.data.local.entity.ReasonDef
import kotlinx.coroutines.flow.Flow

@Dao
interface ReasonDefDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(reason: ReasonDef): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(reasons: List<ReasonDef>): List<Long>

    @Update
    suspend fun update(reason: ReasonDef)

    @Update
    suspend fun updateAll(reasons: List<ReasonDef>)

    @Delete
    suspend fun delete(reason: ReasonDef)

    @Query("SELECT * FROM reason_defs WHERE trackerId = :trackerId ORDER BY sortOrder ASC")
    fun observeForTracker(trackerId: Long): Flow<List<ReasonDef>>
}
