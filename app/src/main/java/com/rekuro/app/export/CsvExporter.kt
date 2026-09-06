package com.rekuro.app.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.rekuro.app.data.local.entity.Entry
import com.rekuro.app.data.local.entity.TrackerWithDetails
import com.rekuro.app.domain.PricingEngine
import java.io.File
import java.io.FileWriter

object CsvExporter {

    /** Builds the CSV, writes it to the app's cache dir, and returns a
     *  ready-to-fire share Intent (ACTION_SEND) via FileProvider. */
    fun export(context: Context, tracker: TrackerWithDetails, entries: List<Entry>, month: String): Intent {
        val statusById = tracker.statuses.associateBy { it.id }
        val occurrenceById = tracker.occurrences.associateBy { it.id }
        val reasonById = tracker.reasons.associateBy { it.id }
        val occurrenceCount = tracker.occurrences.size.coerceAtLeast(1)

        val sb = StringBuilder()
        sb.append("Date,Occurrence,Status,Reason,Amount\n")

        for (entry in entries.sortedBy { it.date }) {
            val status = statusById[entry.statusId]
            val occurrence = occurrenceById[entry.occurrenceId]
            val reason = entry.reasonId?.let { reasonById[it] }
            val amount = if (status != null && occurrence != null) {
                PricingEngine.amountForEntry(tracker.tracker, occurrence, status, occurrenceCount)
            } else 0.0

            sb.append(csvField(entry.date.toString())).append(',')
            sb.append(csvField(occurrence?.label ?: "")).append(',')
            sb.append(csvField(status?.name ?: "")).append(',')
            sb.append(csvField(reason?.text ?: "")).append(',')
            sb.append(amount)
            sb.append('\n')
        }

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "${tracker.tracker.name.replace(" ", "_")}_$month.csv"
        val file = File(exportsDir, fileName)
        FileWriter(file).use { it.write(sb.toString()) }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun csvField(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else value
}
