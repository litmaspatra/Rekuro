package com.rekuro.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rekuro.app.data.model.ChargeType

@Entity(
    tableName = "status_defs",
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
data class StatusDef(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val trackerId: Long,

    /** e.g. "Received", "Half Quantity", "Absent". */
    val name: String,

    val colorHex: String,

    /** Material icon key or emoji, shown on the day bottom sheet / widget. */
    val iconKey: String,

    /** Does recording this status count the occurrence as "completed" for stats? */
    val counts: Boolean,

    val chargeType: ChargeType,

    val requiresReason: Boolean,

    /**
     * Exactly one StatusDef per tracker should have isDefault = true -- this is
     * what an occurrence effectively "is" before the user ever taps it (used to
     * distinguish PENDING from an explicitly recorded status of the same name,
     * e.g. a manually-set "Not Delivered").
     */
    val isDefault: Boolean = false,

    val sortOrder: Int
)
