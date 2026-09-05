package com.recuro.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reason_defs",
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
data class ReasonDef(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /**
     * Reasons are always scoped to a single tracker (never global) -- this is
     * what keeps "Amavasya"/"Purnima" showing up only on trackers that opted
     * into them (e.g. Milk) and never on Tiffin/Newspaper. Tracker creation
     * seeds a starter set of reasons based on the chosen tracker template;
     * the user can freely add/remove from there.
     */
    val trackerId: Long,

    val text: String,

    val sortOrder: Int = 0
)
