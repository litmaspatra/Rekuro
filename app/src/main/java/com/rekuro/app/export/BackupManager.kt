package com.rekuro.app.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.rekuro.app.data.local.entity.Occurrence
import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.local.entity.StatusDef
import com.rekuro.app.data.local.entity.Tracker
import com.rekuro.app.data.model.ChargeType
import com.rekuro.app.data.model.PricingMode
import com.rekuro.app.data.model.ScheduleType
import com.rekuro.app.data.model.SkipRuleType
import com.rekuro.app.data.repository.EntryRepository
import com.rekuro.app.data.repository.PaymentRepository
import com.rekuro.app.data.repository.TrackerRepository
import com.rekuro.app.notification.ReminderScheduler
import com.rekuro.app.widget.WidgetRefresher
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileWriter

object BackupManager {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun export(
        context: Context,
        trackerRepository: TrackerRepository,
        entryRepository: EntryRepository,
        paymentRepository: PaymentRepository
    ): Intent {
        val active = trackerRepository.observeActiveTrackers().first()
        val archived = trackerRepository.observeArchivedTrackers().first()

        val backupTrackers = (active + archived).map { twd ->
            val occurrences = twd.occurrences.sortedBy { it.sortOrder }
            val statuses = twd.statuses.sortedBy { it.sortOrder }
            val reasons = twd.reasons.sortedBy { it.sortOrder }
            val occIndexById = occurrences.mapIndexed { i, o -> o.id to i }.toMap()
            val statusIndexById = statuses.mapIndexed { i, s -> s.id to i }.toMap()
            val reasonIndexById = reasons.mapIndexed { i, r -> r.id to i }.toMap()

            val allEntries = entryRepository.allEntriesForTracker(twd.tracker.id)
            val allPayments = paymentRepository.allPaymentsForTracker(twd.tracker.id)

            BackupTracker(
                name = twd.tracker.name,
                icon = twd.tracker.icon,
                colorHex = twd.tracker.colorHex,
                scheduleType = twd.tracker.scheduleType.name,
                customWeekdays = twd.tracker.customWeekdays,
                everyXDays = twd.tracker.everyXDays,
                scheduleAnchorDate = twd.tracker.scheduleAnchorDate?.toString(),
                skipRules = twd.tracker.skipRules.map { it.name },
                customSkipDates = twd.tracker.customSkipDates.map { it.toString() },
                skipWeekdays = twd.tracker.skipWeekdays,
                pricingMode = twd.tracker.pricingMode.name,
                flatDayPrice = twd.tracker.flatDayPrice,
                archived = twd.tracker.archived,
                createdAt = twd.tracker.createdAt.toString(),
                sortOrder = twd.tracker.sortOrder,
                occurrences = occurrences.map {
                    BackupOccurrence(it.label, it.price, it.sortOrder, it.reminderHour, it.reminderMinute)
                },
                statuses = statuses.map {
                    BackupStatus(it.name, it.colorHex, it.iconKey, it.counts, it.chargeType.name, it.requiresReason, it.isDefault, it.sortOrder)
                },
                reasons = reasons.map { BackupReason(it.text, it.sortOrder) },
                entries = allEntries.mapNotNull { e ->
                    val occIdx = occIndexById[e.occurrenceId] ?: return@mapNotNull null
                    val statusIdx = statusIndexById[e.statusId] ?: return@mapNotNull null
                    val reasonIdx = e.reasonId?.let { reasonIndexById[it] }
                    BackupEntry(occIdx, e.date.toString(), statusIdx, reasonIdx, e.updatedAt.toString())
                },
                payments = allPayments.map { p ->
                    BackupPayment(p.yearMonth, p.paid, p.paidAt?.toString())
                }
            )
        }

        val backup = BackupFile(exportedAt = Clock.System.now().toString(), trackers = backupTrackers)
        val jsonText = json.encodeToString(backup)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        cleanupOldExports(exportsDir)
        val file = File(exportsDir, "rekuro_backup_${Clock.System.now().epochSeconds}.json")
        FileWriter(file).use { it.write(jsonText) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    suspend fun import(
        context: Context,
        uri: Uri,
        trackerRepository: TrackerRepository,
        entryRepository: EntryRepository,
        paymentRepository: PaymentRepository
    ): ImportResult {
        val jsonText = try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return ImportResult(false, 0, "Could not read that file.")
        } catch (e: Exception) {
            return ImportResult(false, 0, "Could not read that file.")
        }

        val backup = try {
            json.decodeFromString<BackupFile>(jsonText)
        } catch (e: Exception) {
            return ImportResult(false, 0, "This doesn't look like a valid Rekuro backup file.")
        }

        var importedCount = 0

        for (bt in backup.trackers) {
            val tracker = Tracker(
                name = bt.name,
                icon = bt.icon,
                colorHex = bt.colorHex,
                scheduleType = runCatching { ScheduleType.valueOf(bt.scheduleType) }.getOrDefault(ScheduleType.DAILY),
                customWeekdays = bt.customWeekdays,
                everyXDays = bt.everyXDays,
                scheduleAnchorDate = bt.scheduleAnchorDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                skipRules = bt.skipRules.mapNotNull { runCatching { SkipRuleType.valueOf(it) }.getOrNull() },
                customSkipDates = bt.customSkipDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() },
                skipWeekdays = bt.skipWeekdays,
                pricingMode = runCatching { PricingMode.valueOf(bt.pricingMode) }.getOrDefault(PricingMode.PER_OCCURRENCE),
                flatDayPrice = bt.flatDayPrice,
                archived = bt.archived,
                createdAt = runCatching { Instant.parse(bt.createdAt) }.getOrDefault(Clock.System.now()),
                sortOrder = bt.sortOrder
            )

            val occurrences = bt.occurrences.map {
                Occurrence(trackerId = 0, label = it.label, price = it.price, sortOrder = it.sortOrder, reminderHour = it.reminderHour, reminderMinute = it.reminderMinute)
            }
            val statuses = bt.statuses.map {
                StatusDef(
                    trackerId = 0, name = it.name, colorHex = it.colorHex, iconKey = it.iconKey,
                    counts = it.counts, chargeType = runCatching { ChargeType.valueOf(it.chargeType) }.getOrDefault(ChargeType.NONE),
                    requiresReason = it.requiresReason, isDefault = it.isDefault, sortOrder = it.sortOrder
                )
            }
            val reasons = bt.reasons.map { ReasonDef(trackerId = 0, text = it.text, sortOrder = it.sortOrder) }

            if (statuses.none { it.isDefault }) continue

            val trackerId = trackerRepository.createTracker(tracker, occurrences, statuses, reasons)
            val created = trackerRepository.observeTracker(trackerId).first() ?: continue

            val newOccurrences = created.occurrences.sortedBy { it.sortOrder }
            val newStatuses = created.statuses.sortedBy { it.sortOrder }
            val newReasons = created.reasons.sortedBy { it.sortOrder }

            if (!created.tracker.archived) {
                newOccurrences.forEach { occurrence ->
                    val hour = occurrence.reminderHour
                    val minute = occurrence.reminderMinute
                    if (hour != null && minute != null) {
                        ReminderScheduler.schedule(context, trackerId, occurrence.id, hour, minute)
                    }
                }
            }

            for (be in bt.entries) {
                val occurrence = newOccurrences.getOrNull(be.occurrenceIndex) ?: continue
                val status = newStatuses.getOrNull(be.statusIndex) ?: continue
                val reason = be.reasonIndex?.let { newReasons.getOrNull(it) }
                val date = runCatching { LocalDate.parse(be.date) }.getOrNull() ?: continue

                entryRepository.recordEntry(
                    trackerId = trackerId,
                    occurrenceId = occurrence.id,
                    date = date,
                    statusId = status.id,
                    reasonId = reason?.id
                )
            }

            for (bp in bt.payments) {
                val paidAt = bp.paidAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
                paymentRepository.restorePayment(trackerId, bp.yearMonth, bp.paid, paidAt)
            }

            importedCount++
        }

        if (importedCount > 0) {
            WidgetRefresher.refreshAll(context)
            return ImportResult(true, importedCount, null)
        } else {
            return ImportResult(false, 0, "No trackers could be imported from that file.")
        }
    }

    private fun cleanupOldExports(dir: File) {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        dir.listFiles()?.forEach { f -> if (f.lastModified() < cutoff) f.delete() }
    }
}
