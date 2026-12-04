package com.lumenlab.app.camera

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.lumenlab.app.MainActivity

/** The notification that shows the queue's progress, and the one that says it is finished. */
object QueueNotifier {
    private const val CHANNEL = "queue_progress"
    private const val DONE_CHANNEL = "queue_done"
    const val ID = 1002
    private const val DONE_ID = 1003

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Default importance, so the progress is shown in the main part of the notification shade and not hidden under "silent".
        // The first version of this channel was created quiet and cannot be changed afterwards, so it is replaced.
        manager.deleteNotificationChannel("queue")
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Queue", NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null); enableVibration(false) })
        manager.createNotificationChannel(NotificationChannel(DONE_CHANNEL, "Queue finished", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun build(context: Context, items: List<QueueItem>): Notification {
        ensureChannels(context)
        val running = items.firstOrNull { it.state == QueueState.Running }
        val waiting = items.count { it.state == QueueState.Waiting }
        val first = running ?: items.firstOrNull { it.state == QueueState.Waiting }
        val percent = QueuePolicy.percent(running?.progress ?: 0f)
        val reason = first?.waitReason
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle(QueuePolicy.notificationTitle(running?.title, waiting))
            .setContentText(QueuePolicy.notificationText(percent, running?.label.orEmpty(), waiting, reason))
            .setProgress(100, percent, running == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp(context))
            .build()
    }

    fun update(context: Context, items: List<QueueItem>) {
        if (!Notifier.permitted(context)) return
        try {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(ID, build(context, items))
        } catch (e: SecurityException) {
            CrashLog.record(context, e)
        }
    }

    fun clear(context: Context) {
        runCatching { (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ID) }
    }

    /** Removes the "finished" notifications, once the person has opened a result. */
    fun clearFinished(context: Context) {
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(DONE_ID)
            manager.cancel(1001)
        }
    }

    fun finished(context: Context, text: String) {
        if (!Notifier.permitted(context)) return
        try {
            ensureChannels(context)
            val n = NotificationCompat.Builder(context, DONE_CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentTitle("Queue finished")
                .setContentText(text)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .build()
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(DONE_ID, n)
        } catch (e: SecurityException) {
            CrashLog.record(context, e)
        }
    }
}

/** Keeps the app running while the queue works, so a shot is not lost if you leave the app. */
class QueueService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = QueueNotifier.build(this, ProcessQueue.items.value)
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(QueueNotifier.ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(QueueNotifier.ID, notification)
            }
        } catch (e: Exception) {
            CrashLog.record(this, e)
        }
        return START_NOT_STICKY
    }
}
