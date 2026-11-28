package com.rekuro.app.widget

import android.content.Context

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

    fun removeTrackerId(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key(appWidgetId))
            .apply()
    }
}
