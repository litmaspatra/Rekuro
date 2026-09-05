package com.recuro.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

/**
 * Widgets live in a different process and don't automatically observe app-side
 * database changes. This is the single notification point, called both from
 * inside the app (HomeViewModel, after recordEntry) and from the widget's own
 * checkbox tap, so both directions stay in sync.
 */
object WidgetRefresher {
    suspend fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, RecuroWidgetProvider::class.java))
        for (id in ids) {
            val views = RecuroWidgetProvider.buildViews(context, id)
            manager.updateAppWidget(id, views)
        }
    }
}
