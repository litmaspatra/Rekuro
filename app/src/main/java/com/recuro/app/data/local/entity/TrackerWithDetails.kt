package com.recuro.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Almost every screen needs a tracker's full configuration at once (calendar
 * rendering needs occurrences+statuses, the day sheet needs statuses+reasons),
 * so this is the shape most repository functions actually return rather than
 * a bare Tracker.
 */
data class TrackerWithDetails(
    @Embedded val tracker: Tracker,

    @Relation(parentColumn = "id", entityColumn = "trackerId")
    val occurrences: List<Occurrence>,

    @Relation(parentColumn = "id", entityColumn = "trackerId")
    val statuses: List<StatusDef>,

    @Relation(parentColumn = "id", entityColumn = "trackerId")
    val reasons: List<ReasonDef>
) {
    /** The status an occurrence implicitly "is" before the user records anything. */
    val defaultStatus: StatusDef?
        get() = statuses.firstOrNull { it.isDefault } ?: statuses.minByOrNull { it.sortOrder }
}
