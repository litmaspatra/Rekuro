package com.recuro.app.data.model

/**
 * How a tracker's "active days" are determined before skip rules are applied.
 * This is the BASE pattern; SkipRule entries subtract from it.
 */
enum class ScheduleType {
    DAILY,
    WEEKDAYS,          // Mon-Fri
    WEEKENDS,          // Sat-Sun
    CUSTOM_WEEKDAYS,   // user-picked subset of the 7 weekdays
    ALTERNATE_DAYS,    // every other day, anchored to Tracker.scheduleAnchorDate
    EVERY_X_DAYS       // every N days, anchored to Tracker.scheduleAnchorDate
}

/**
 * Rules that REMOVE dates from the base schedule (skip rules always win over
 * the base schedule -- a matching skip rule makes a date "not scheduled" even
 * if ScheduleType said it should be active).
 */
enum class SkipRuleType {
    SUNDAYS,
    SECOND_SATURDAY,
    FOURTH_SATURDAY,
    NATIONAL_HOLIDAYS,   // matched against the bundled, user-editable Holiday table
    CUSTOM_DATES,        // matched against Tracker.customSkipDates
    FIRST_MONDAY_OF_MONTH,
    SPECIFIC_WEEKDAYS    // matched against Tracker.skipWeekdays -- any subset of Mon-Sun,
                         // e.g. "I fast on Saturdays" -> skip every Saturday
    // NOTE: Amavasya/Purnima intentionally NOT modeled as a skip rule (per product
    // decision) -- they're offered as a predefined Reason on relevant tracker
    // templates (e.g. Milk) instead, since they only make sense for some trackers
    // and don't have a reliable offline calculation.
}

/** How much a given status charges, relative to the occurrence/day's base price. */
enum class ChargeType {
    FULL,
    HALF,
    NONE
}

/** Whether a tracker is priced per occurrence (each Morning/Evening has its own
 *  price) or as one flat amount per day regardless of occurrence count. */
enum class PricingMode {
    PER_OCCURRENCE,
    PER_DAY
}

/** Computed (not stored) status of a single calendar day for display purposes. */
enum class DayColor {
    RECEIVED,       // green - a counting status was recorded
    PARTIAL,        // amber - mixed occurrences (some counted, some didn't)
    PENDING,        // white - scheduled, today or future, not yet recorded
    MISSED,         // red - scheduled, in the past, nothing recorded
    NOT_SCHEDULED   // gray - date doesn't fall on this tracker's schedule
}
