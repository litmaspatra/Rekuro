package com.recuro.app.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.recuro.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

class MidnightWidgetReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val ids = appWidgetManager.getAppWidgetIds(
            ComponentName(context, RecuroWidgetProvider::class.java)
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                for (id in ids) {
                    try {
                        val views = RecuroWidgetProvider.buildViews(context, id)
                        appWidgetManager.updateAppWidget(id, views)
                    } catch (e: Exception) {
                        val fallback = RemoteViews(context.packageName, R.layout.widget_loading)
                        appWidgetManager.updateAppWidget(id, fallback)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
        // reschedule for next midnight
        schedule(context)
    }

    companion object {
        private const val ACTION_MIDNIGHT = "com.recuro.app.widget.ACTION_MIDNIGHT"

        fun schedule(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, MidnightWidgetReceiver::class.java).apply {
                action = ACTION_MIDNIGHT
            }
            val pi = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // next midnight in device local time
            val midnight = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, midnight.timeInMillis, pi)
        }
    }
}