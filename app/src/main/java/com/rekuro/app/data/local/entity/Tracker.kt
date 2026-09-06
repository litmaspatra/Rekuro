package com.rekuro.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rekuro.app.data.model.PricingMode
import com.rekuro.app.data.model.ScheduleType
import com.rekuro.app.data.model.SkipRuleType
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

@Entity(tableName = "trackers")
data class Tracker(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String,

    /** Emoji string (e.g. "🍱") or a Material icon key -- UI layer decides how to render it. */
    val icon: String,

    /** Hex color, e.g. "#4CAF50", used for calendar dots and widget accents. */
    val colorHex: String,

    val scheduleType: ScheduleType,

    /** Only used when scheduleType == CUSTOM_WEEKDAYS. ISO day-of-week ordinals, 1=Mon..7=Sun. */
    val customWeekdays: List<Int> = emptyList(),

    /** Only used when scheduleType == EVERY_X_DAYS. */
    val everyXDays: Int? = null,

    /**
     * Anchor date for ALTERNATE_DAYS and EVERY_X_DAYS -- the first "active" date
     * the pattern is counted from. Without this, "every other day" is ambiguous.
     */
    val scheduleAnchorDate: LocalDate? = null,

    val skipRules: List<SkipRuleType> = emptyList(),

    /** Only used when SkipRuleType.CUSTOM_DATES is present in skipRules. */
    val customSkipDates: List<LocalDate> = emptyList(),

    /** Only used when SkipRuleType.SPECIFIC_WEEKDAYS is present in skipRules.
     *  ISO weekday ordinals, 1=Mon..7=Sun. */
    val skipWeekdays: List<Int> = emptyList(),

    val pricingMode: PricingMode,

    /** Used only when pricingMode == PER_DAY. Ignored (occurrence prices used instead) otherwise. */
    val flatDayPrice: Double? = null,

    @ColumnInfo(defaultValue = "0")
    val archived: Boolean = false,

    val createdAt: Instant,

    /** Display order on the home screen / tracker switcher. */
    @ColumnInfo(defaultValue = "0")
    val sortOrder: Int = 0
)
