package com.boardradar.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.boardradar.app.MainActivity
import com.boardradar.app.R
import com.boardradar.app.data.local.NotificationLogDao
import com.boardradar.app.data.local.NotificationLogEntity

object NotificationHelper {
    const val CHANNEL_DEADLINES = "boardradar_deadlines"
    const val CHANNEL_DISCOVERIES = "boardradar_discoveries"
    const val CHANNEL_RESULTS = "boardradar_results"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DEADLINES,
                context.getString(R.string.notif_channel_deadlines),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Application deadlines, project submissions, and task reminders" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DISCOVERIES,
                context.getString(R.string.notif_channel_discoveries),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "New verified hardware competitions and free development-board programmes" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RESULTS,
                context.getString(R.string.notif_channel_results),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Shortlists, deadline changes, and official winner announcements" }
        )
    }

    /**
     * Sends a deduplicated local notification. Never sends the same dedupKey twice.
     */
    suspend fun sendOnce(
        context: Context,
        logDao: NotificationLogDao,
        dedupKey: String,
        channelId: String,
        category: String,
        title: String,
        body: String,
        opportunityId: String? = null,
        highPriority: Boolean = false
    ): Boolean {
        if (logDao.exists(dedupKey)) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            opportunityId?.let { putExtra("opportunity_id", it) }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            dedupKey.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(dedupKey.hashCode(), notification)
            logDao.insert(
                NotificationLogEntity(
                    dedupKey = dedupKey,
                    opportunityId = opportunityId,
                    category = category,
                    title = title,
                    body = body
                )
            )
            true
        }.getOrDefault(false)
    }
}
