package com.recuro.app.export

import kotlinx.serialization.Serializable

/**
 * The full backup format. Deliberately separate @Serializable DTOs rather
 * than annotating the Room entities directly -- keeps the backup file format
 * stable even if internal DB columns change later, and avoids DB IDs leaking
 * into the file (IDs are meaningless on re-import anyway, since they're
 * reassigned; occurrences/statuses/reasons are referenced by their position
 * in each tracker's own lists instead).
 */
@Serializable
data class BackupFile(
    val formatVersion: Int = 1,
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
    val entries: List<BackupEntry>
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

/** occurrenceIndex/statusIndex/reasonIndex refer to positions within this
 *  same tracker's occurrences/statuses/reasons lists above, not DB IDs. */
@Serializable
data class BackupEntry(
    val occurrenceIndex: Int,
    val date: String,
    val statusIndex: Int,
    val reasonIndex: Int?,
    val updatedAt: String
)

data class ImportResult(val success: Boolean, val trackersImported: Int, val errorMessage: String?)