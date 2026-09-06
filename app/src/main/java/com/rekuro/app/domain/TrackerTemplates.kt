package com.rekuro.app.domain

import com.rekuro.app.data.local.entity.ReasonDef
import com.rekuro.app.data.local.entity.StatusDef
import com.rekuro.app.data.model.ChargeType

/**
 * Auto-picks a sensible default status set (and starter reasons) from the
 * tracker's name, matching the PRD's per-tracker examples (Tiffin/Milk/Maid).
 * Falls back to a generic Received/Missed pair for anything else.
 *
 * This is what keeps the creation wizard to 6 steps instead of adding a 7th
 * "define your statuses" step for every single tracker -- full editing of
 * statuses/reasons after creation is a Part 3 (Settings) feature.
 */
object TrackerTemplates {

    fun defaultStatuses(trackerName: String): List<StatusDef> {
        val key = trackerName.trim().lowercase()
        return when {
            "milk" in key -> listOf(
                status("Delivered", "#4CAF50", "check", counts = true, charge = ChargeType.FULL, order = 0),
                status("Half Quantity", "#FFC107", "half", counts = true, charge = ChargeType.HALF, order = 1),
                status("Not Delivered", "#F44336", "close", counts = false, charge = ChargeType.NONE, order = 2, isDefault = true, requiresReason = true)
            )

            "maid" in key || "cleaning" in key -> listOf(
                status("Present", "#4CAF50", "check", counts = true, charge = ChargeType.FULL, order = 0),
                status("Half Day", "#FFC107", "half", counts = true, charge = ChargeType.HALF, order = 1),
                status("Absent", "#F44336", "close", counts = false, charge = ChargeType.NONE, order = 2, isDefault = true, requiresReason = true)
            )

            "tiffin" in key || "meal" in key || "lunch" in key -> listOf(
                status("Received", "#4CAF50", "check", counts = true, charge = ChargeType.FULL, order = 0),
                status("Skipped", "#9E9E9E", "skip", counts = false, charge = ChargeType.NONE, order = 1, requiresReason = true),
                status("Vendor Missed", "#F44336", "close", counts = false, charge = ChargeType.NONE, order = 2, isDefault = true, requiresReason = true)
            )

            else -> listOf(
                status("Received", "#4CAF50", "check", counts = true, charge = ChargeType.FULL, order = 0),
                status("Not Received", "#F44336", "close", counts = false, charge = ChargeType.NONE, order = 1, isDefault = true, requiresReason = true)
            )
        }
    }

    fun defaultReasons(trackerName: String): List<ReasonDef> {
        val key = trackerName.trim().lowercase()
        val common = listOf("Travelling", "Forgot", "Cancelled", "Other")

        val extra = when {
            // Amavasya/Purnima only offered on Milk -- per product decision, never
            // shown on Tiffin/Newspaper/other trackers.
            "milk" in key -> listOf("Amavasya", "Purnima", "Vendor Absent", "Heavy Rain", "Went to Native Place")

            "tiffin" in key || "meal" in key || "lunch" in key || "dinner" in key ->
                listOf("Ate Outside", "Vendor Absent", "Not Feeling Well", "Holiday")

            "maid" in key || "cleaning" in key || "cook" in key ->
                listOf("Sick Leave", "Personal Work", "Family Function", "Holiday")

            "newspaper" in key || "paper" in key ->
                listOf("Press Holiday", "Vendor Absent", "Heavy Rain", "Not Delivered")

            "water" in key && ("can" in key || "jar" in key || "bottle" in key) ->
                listOf("Vendor Absent", "Out of Stock", "Not Needed This Time")

            "laundry" in key || "iron" in key || "dhobi" in key ->
                listOf("Shop Closed", "Not Needed This Time")

            "tuition" in key || "class" in key || "coaching" in key ->
                listOf("Teacher Absent", "Exam Break", "Public Holiday", "Not Feeling Well")

            "garbage" in key || "waste" in key || "trash" in key ->
                listOf("Municipal Holiday", "Truck Did Not Come")

            "tea" in key || "office" in key || "pantry" in key ->
                listOf("Office Closed", "Vendor Absent")

            else -> listOf("Holiday", "Vendor Absent")
        }

        return (extra + common).mapIndexed { index, text ->
            ReasonDef(trackerId = 0, text = text, sortOrder = index)
        }
    }

    private fun status(
        name: String,
        colorHex: String,
        iconKey: String,
        counts: Boolean,
        charge: ChargeType,
        order: Int,
        isDefault: Boolean = false,
        requiresReason: Boolean = false
    ) = StatusDef(
        trackerId = 0,
        name = name,
        colorHex = colorHex,
        iconKey = iconKey,
        counts = counts,
        chargeType = charge,
        requiresReason = requiresReason,
        isDefault = isDefault,
        sortOrder = order
    )
}
