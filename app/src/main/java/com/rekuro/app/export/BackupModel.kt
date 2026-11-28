package com.rekuro.app.export

import kotlinx.serialization.Serializable

@Serializable
data class BackupFile(
    val formatVersion: Int = 2,
    val exportedAt: String,
    val trackers: List<BackupTracker>
)

@Serializable
data class BackupTracker(
    val name: String,
    val icon: String,
    val colorHex: String,
    val scheduleType: String,
    val customWeekdays: List<Int>,
    val everyXDays: Int?,
    val scheduleAnchorDate: String?,
    val skipRules: List<String>,
    val customSkipDates: List<String>,
    val skipWeekdays: List<Int>,
    val pricingMode: String,
    val flatDayPrice: Double?,
    val archived: Boolean,
    val createdAt: String,
    val sortOrder: Int,
    val occurrences: List<BackupOccurrence>,
    val statuses: List<BackupStatus>,
    val reasons: List<BackupReason>,
    val entries: List<BackupEntry>,
    val payments: List<BackupPayment> = emptyList()
)

@Serializable
data class BackupOccurrence(
    val label: String,
    val price: Double,
    val sortOrder: Int,
    val reminderHour: Int?,
    val reminderMinute: Int?
)

@Serializable
data class BackupStatus(
    val name: String,
    val colorHex: String,
    val iconKey: String,
    val counts: Boolean,
    val chargeType: String,
    val requiresReason: Boolean,
    val isDefault: Boolean,
    val sortOrder: Int
)

@Serializable
data class BackupReason(val text: String, val sortOrder: Int)

@Serializable
data class BackupEntry(
    val occurrenceIndex: Int,
    val date: String,
    val statusIndex: Int,
    val reasonIndex: Int?,
    val updatedAt: String
)

@Serializable
data class BackupPayment(
    val yearMonth: String,
    val paid: Boolean,
    val paidAt: String? = null
)

data class ImportResult(val success: Boolean, val trackersImported: Int, val errorMessage: String?)
