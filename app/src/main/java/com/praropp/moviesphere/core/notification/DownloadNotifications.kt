package com.praropp.moviesphere.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService

object DownloadNotifications {

    const val CHANNEL_ID = "moviesphere.downloads"
    private const val CHANNEL_NAME = "Downloads"
    private const val CHANNEL_DESC = "Encrypted video downloads"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService<NotificationManager>() ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = CHANNEL_DESC
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    fun buildProgress(
        context: Context,
        title: String,
        progressPercent: Int?,
        bytesDownloaded: Long = 0L,
        bytesTotal: Long = 0L,
        cancelIntent: PendingIntent? = null,
    ): android.app.Notification {
        ensureChannel(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Downloading")
            .setContentText(title)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        if (progressPercent == null) {
            builder.setProgress(0, 0, true)
        } else {
            builder.setProgress(100, progressPercent.coerceIn(0, 100), false)
        }

        val subText = when {
            bytesTotal > 0L  -> "${formatBytes(bytesDownloaded)} / ${formatBytes(bytesTotal)}" +
                (progressPercent?.let { " · $it%" } ?: "")
            progressPercent != null -> "$progressPercent%"
            else -> null
        }
        if (subText != null) builder.setSubText(subText)

        if (cancelIntent != null) {
            builder.addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Cancel",
                    cancelIntent,
                ).build()
            )
        }
        return builder.build()
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb < 1024) "%.1f MB".format(mb) else "%.2f GB".format(mb / 1024.0)
    }
}
