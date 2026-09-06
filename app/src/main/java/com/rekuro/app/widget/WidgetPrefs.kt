package com.rekuro.app.widget

import android.content.Context

/**
 * Deliberately plain SharedPreferences rather than Glance's own state
 * mechanism (PreferencesGlanceStateDefinition / updateAppWidgetState) --
 * that mechanism has a subtle mutable-vs-copy gotcha that caused a real,
 * hard-to-spot bug here. SharedPreferences keyed by the numeric appWidgetId
 * is boring, extremely well-trodden Android API with no such ambiguity.
 */
object WidgetPrefs {
    private const val PREFS_NAME = "rekuro_widget_prefs"
    private fun key(appWidgetId: Int) = "tracker_$appWidgetId"

    fun getTrackerId(context: Context, appWidgetId: Int): Long? {
        val value = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(key(appWidgetId), -1L)
        return if (value == -1L) null else value
    }

    fun setTrackerId(context: Context, appWidgetId: Int, trackerId: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(key(appWidgetId), trackerId)
            .apply()
    }
}
