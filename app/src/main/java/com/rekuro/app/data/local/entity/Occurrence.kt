package com.rekuro.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "occurrences",
    foreignKeys = [
        ForeignKey(
            entity = Tracker::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackerId")]
)
data class Occurrence(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val trackerId: Long,

    /** e.g. "Morning", "Evening", "Lunch", or a custom label. */
    val label: String,

    /** Price for this occurrence. Only meaningful when Tracker.pricingMode == PER_OCCURRENCE. */
    val price: Double,

    /** Display/sequence order within the tracker (Morning before Evening, etc). */
    val sortOrder: Int,

    /**
     * Optional daily reminder (e.g. "Did your milk arrive?" at 7:45 AM), per
     * PRD section 15. Both null = no reminder. Stored as plain hour/minute
     * ints rather than a LocalTime to avoid needing another Room converter.
     */
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null
)
