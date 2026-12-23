package com.fromdevstudio.devstudiostore.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class DownloadNotificationHelper(private val context: Context) {
    private val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "APK downloads", NotificationManager.IMPORTANCE_LOW).apply { description = "Shows APK download progress" })
        }
    }
    fun show(progress: Int, title: String = "Downloading APK", indeterminate: Boolean = progress < 0) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setOnlyAlertOnce(true)
            .setOngoing(progress in 0..99 || indeterminate)
            .setProgress(100, progress.coerceIn(0, 100), indeterminate)
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build()) }
    }
    fun finish(title: String = "APK download finished") {
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(title)
            .setAutoCancel(true).build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
    }
    fun cancel() { runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) } }
    companion object { private const val CHANNEL_ID = "apk_downloads"; private const val NOTIFICATION_ID = 71 }
}
