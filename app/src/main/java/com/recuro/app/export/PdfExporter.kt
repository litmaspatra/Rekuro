package com.recuro.app.export

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.recuro.app.data.local.entity.Entry
import com.recuro.app.data.local.entity.TrackerWithDetails
import com.recuro.app.domain.PricingEngine
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

object PdfExporter {

    private const val PAGE_WIDTH = 595 // A4 at 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val ROW_HEIGHT = 20f

    fun export(context: Context, tracker: TrackerWithDetails, entries: List<Entry>, month: String): Intent {
        val statusById = tracker.statuses.associateBy { it.id }
        val occurrenceById = tracker.occurrences.associateBy { it.id }
        val reasonById = tracker.reasons.associateBy { it.id }
        val occurrenceCount = tracker.occurrences.size.coerceAtLeast(1)

        val document = PdfDocument()
        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true }
        val headerPaint = Paint().apply { textSize = 11f; isFakeBoldText = true }
        val bodyPaint = Paint().apply { textSize = 11f }

        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        var canvas = page.canvas
        var y = MARGIN

        canvas.drawText("${tracker.tracker.name} -- $month", MARGIN, y, titlePaint)
        y += 30f

        val columns = floatArrayOf(MARGIN, MARGIN + 90f, MARGIN + 210f, MARGIN + 320f, MARGIN + 440f)
        fun drawRow(date: String, occ: String, status: String, reason: String, amount: String, paint: Paint) {
            canvas.drawText(date, columns[0], y, paint)
            canvas.drawText(occ, columns[1], y, paint)
            canvas.drawText(status, columns[2], y, paint)
            canvas.drawText(reason, columns[3], y, paint)
            canvas.drawText(amount, columns[4], y, paint)
            y += ROW_HEIGHT
        }

        drawRow("Date", "Occurrence", "Status", "Reason", "Amount", headerPaint)
        y += 4f

        var total = 0.0
        var pageNumber = 1

        for (entry in entries.sortedBy { it.date }) {
            if (y > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
            }

            val status = statusById[entry.statusId]
            val occurrence = occurrenceById[entry.occurrenceId]
            val reason = entry.reasonId?.let { reasonById[it] }
            val amount = if (status != null && occurrence != null) {
                PricingEngine.amountForEntry(tracker.tracker, occurrence, status, occurrenceCount)
            } else 0.0
            total += amount

            drawRow(
                entry.date.toString(),
                occurrence?.label ?: "",
                status?.name ?: "",
                reason?.text ?: "",
                "\u20B9${amount.roundToInt()}",
                bodyPaint
            )
        }

        y += 16f
        canvas.drawText("Total: \u20B9${total.roundToInt()}", MARGIN, y, headerPaint)

        document.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "${tracker.tracker.name.replace(" ", "_")}_$month.pdf"
        val file = File(exportsDir, fileName)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
