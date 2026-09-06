package com.rekuro.app.domain

import com.rekuro.app.data.local.entity.Occurrence
import com.rekuro.app.data.local.entity.StatusDef
import com.rekuro.app.data.local.entity.Tracker
import com.rekuro.app.data.model.ChargeType
import com.rekuro.app.data.model.PricingMode

/**
 * Pure pricing math, kept separate from ScheduleEngine since it operates on
 * recorded Entries rather than dates, and separate from the repository so it
 * stays trivially unit-testable.
 */
object PricingEngine {

    /**
     * Amount charged for ONE recorded entry (one occurrence, one date, one status).
     *
     * PER_OCCURRENCE trackers: base = occurrence.price.
     * PER_DAY trackers: the flat day price is split evenly across however many
     *   occurrences exist for that tracker, so a day with Morning+Evening marked
     *   Received each contribute half the flat price -- summing all of a day's
     *   entries for a PER_DAY tracker reproduces the full flatDayPrice when every
     *   occurrence counts, without double-charging when only some do.
     */
    fun amountForEntry(
        tracker: Tracker,
        occurrence: Occurrence,
        status: StatusDef,
        occurrenceCountForTracker: Int
    ): Double {
        val base = when (tracker.pricingMode) {
            PricingMode.PER_OCCURRENCE -> occurrence.price
            PricingMode.PER_DAY -> {
                val flat = tracker.flatDayPrice ?: 0.0
                val count = occurrenceCountForTracker.coerceAtLeast(1)
                flat / count
            }
        }

        return when (status.chargeType) {
            ChargeType.FULL -> base
            ChargeType.HALF -> base / 2.0
            ChargeType.NONE -> 0.0
        }
    }

    /** Sums amountForEntry across a list of (occurrence, status) pairs for the same tracker. */
    fun amountForEntries(
        tracker: Tracker,
        entries: List<Pair<Occurrence, StatusDef>>,
        occurrenceCountForTracker: Int
    ): Double = entries.sumOf { (occurrence, status) ->
        amountForEntry(tracker, occurrence, status, occurrenceCountForTracker)
    }
}
