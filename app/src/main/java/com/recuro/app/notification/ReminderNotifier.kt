package com.recuro.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.recuro.app.data.local.entity.Occurrence
import com.recuro.app.data.local.entity.TrackerWithDetails

object ReminderNotifier {

    const val CHANNEL_ID = "recuro_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders to mark today's deliveries received"
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, tracker: TrackerWithDetails, occurrence: Occurrence) {
        val receivedStatus = tracker.statuses.firstOrNull { it.counts }
        val defaultStatus = tracker.defaultStatus

        val title = "${tracker.tracker.icon} ${tracker.tracker.name} -- ${occurrence.label}"
        val text = "Did it arrive?"

        val notificationId = occurrence.id.toInt()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.recuro.app.R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        if (receivedStatus != null) {
            builder.addAction(
                0, "YES",
                actionPendingIntent(context, tracker.tracker.id, occurrence.id, receivedStatus.id, notificationId)
            )
        }
        if (defaultStatus != null && defaultStatus.id != receivedStatus?.id) {
            builder.addAction(
                0, "NO",
                actionPendingIntent(context, tracker.tracker.id, occurrence.id, defaultStatus.id, notificationId)
            )
        }

        NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    }

    private fun actionPendingIntent(
        context: Context,
        trackerId: Long,
        occurrenceId: Long,
        statusId: Long,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            putExtra(NotificationActionReceiver.EXTRA_TRACKER_ID, trackerId)
            putExtra(NotificationActionReceiver.EXTRA_OCCURRENCE_ID, occurrenceId)
            putExtra(NotificationActionReceiver.EXTRA_STATUS_ID, statusId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        // requestCode combines occurrence + status so YES and NO get distinct
        // PendingIntents (otherwise FLAG_UPDATE_CURRENT would collapse them).
        val requestCode = (occurrenceId * 31 + statusId).toInt()
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
