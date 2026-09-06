package com.rekuro.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Backing table for the NATIONAL_HOLIDAYS skip rule.
 *
 * Only India's three FIXED-date national holidays are pre-seeded -- Republic Day
 * (Jan 26), Independence Day (Aug 15), Gandhi Jayanti (Oct 2). These are stored
 * as month/day with year = null, meaning "recurs every year forever" -- so this
 * never goes stale in a "finalized, no updates" build.
 *
 * Festival-based holidays (Holi, Diwali, Eid, etc.) shift every year on the
 * Gregorian calendar and are deliberately NOT bundled, since a static list would
 * silently go wrong after year one. The user adds those themselves via
 * Settings > Holidays -- either as a specific one-off date (year set) or, if
 * they want, they can re-add it each year. That screen is the same table.
 */
@Entity(tableName = "holidays")
data class Holiday(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val month: Int,   // 1-12
    val day: Int,     // 1-31

    /** Null = recurs every year on this month/day. Set = applies only to that one year. */
    val year: Int? = null,

    val name: String,

    /** True for the 3 bundled fixed-date holidays, false for anything the user added. */
    val isBundled: Boolean = false
)
