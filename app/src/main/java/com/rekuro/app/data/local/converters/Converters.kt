package com.rekuro.app.data.local.converters

import androidx.room.TypeConverter
import com.rekuro.app.data.model.ChargeType
import com.rekuro.app.data.model.PricingMode
import com.rekuro.app.data.model.ScheduleType
import com.rekuro.app.data.model.SkipRuleType
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * All non-primitive types stored in Room go through here. Kept as one class
 * (instead of one per entity) since Room only needs a single @TypeConverters
 * reference on the database and it keeps the (de)serialization format
 * consistent across tables.
 */
class Converters {

    private val json = Json { ignoreUnknownKeys = true }

    // ---------- kotlinx-datetime ----------

    @TypeConverter
    fun fromLocalDate(date: LocalDate?): String? = date?.toString() // ISO-8601 "2026-07-29"

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromInstant(instant: Instant?): Long? = instant?.toEpochMilliseconds()

    @TypeConverter
    fun toInstant(millis: Long?): Instant? = millis?.let { Instant.fromEpochMilliseconds(it) }

    // ---------- Enums (stored as their name, so DB values stay human-readable) ----------

    @TypeConverter
    fun fromScheduleType(value: ScheduleType?): String? = value?.name

    @TypeConverter
    fun toScheduleType(value: String?): ScheduleType? = value?.let { ScheduleType.valueOf(it) }

    @TypeConverter
    fun fromChargeType(value: ChargeType?): String? = value?.name

    @TypeConverter
    fun toChargeType(value: String?): ChargeType? = value?.let { ChargeType.valueOf(it) }

    @TypeConverter
    fun fromPricingMode(value: PricingMode?): String? = value?.name

    @TypeConverter
    fun toPricingMode(value: String?): PricingMode? = value?.let { PricingMode.valueOf(it) }

    // ---------- JSON-encoded collections ----------
    // Room has no native column type for lists, so these are stored as a single
    // TEXT column containing a JSON array. Fine at this scale (a handful of
    // items per tracker) and keeps the schema simple -- no join tables needed
    // for what's fundamentally per-tracker configuration, not queryable data.

    @TypeConverter
    fun fromIntList(value: List<Int>?): String = json.encodeToString(value ?: emptyList())

    @TypeConverter
    fun toIntList(value: String?): List<Int> =
        if (value.isNullOrBlank()) emptyList() else json.decodeFromString(value)

    @TypeConverter
    fun fromSkipRuleList(value: List<SkipRuleType>?): String =
        json.encodeToString((value ?: emptyList()).map { it.name })

    @TypeConverter
    fun toSkipRuleList(value: String?): List<SkipRuleType> {
        if (value.isNullOrBlank()) return emptyList()
        val names: List<String> = json.decodeFromString(value)
        return names.mapNotNull { name ->
            runCatching { SkipRuleType.valueOf(name) }.getOrNull()
        }
    }

    @TypeConverter
    fun fromLocalDateList(value: List<LocalDate>?): String =
        json.encodeToString((value ?: emptyList()).map { it.toString() })

    @TypeConverter
    fun toLocalDateList(value: String?): List<LocalDate> {
        if (value.isNullOrBlank()) return emptyList()
        val raw: List<String> = json.decodeFromString(value)
        return raw.map { LocalDate.parse(it) }
    }
}
