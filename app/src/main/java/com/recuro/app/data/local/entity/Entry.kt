package com.recuro.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

/**
 * A recorded data point: "on this date, for this occurrence, the status was X".
 *
 * Deliberately NOT pre-generated for every scheduled date -- only written when
 * the user actually records something (or a notification action fires). Days
 * with no Entry row are resolved to PENDING/MISSED/NOT_SCHEDULED on the fly by
 * CalendarEngine, which keeps the table small and avoids a backfill job.
 */
@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = Tracker::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Occurrence::class,
            parentColumns = ["id"],
            childColumns = ["occurrenceId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StatusDef::class,
            parentColumns = ["id"],
            childColumns = ["statusId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ReasonDef::class,
            parentColumns = ["id"],
            childColumns = ["reasonId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    // One entry per (tracker, occurrence, date) -- re-tapping a day updates in place.
    indices = [
        Index(value = ["trackerId", "occurrenceId", "date"], unique = true),
        Index("occurrenceId"),
        Index("statusId"),
        Index("reasonId")
    ]
)
data class Entry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val trackerId: Long,
    val occurrenceId: Long,
    val date: LocalDate,
    val statusId: Long,
    val reasonId: Long? = null,
    val updatedAt: Instant
)
