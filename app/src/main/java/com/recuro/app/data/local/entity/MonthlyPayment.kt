package com.recuro.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.Instant

@Entity(
    tableName = "monthly_payments",
    foreignKeys = [
        ForeignKey(entity = Tracker::class, parentColumns = ["id"], childColumns = ["trackerId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["trackerId", "yearMonth"], unique = true)]
)
data class MonthlyPayment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackerId: Long,
    val yearMonth: String, // "2026-08"
    val paid: Boolean,
    val paidAt: Instant? = null
)