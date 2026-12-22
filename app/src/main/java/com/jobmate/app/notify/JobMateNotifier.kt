package com.jobmate.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.jobmate.app.R
import com.jobmate.app.core.cleanTipText
import com.jobmate.app.ui.MainActivity
import java.util.concurrent.atomic.AtomicInteger

class JobMateNotifier(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val seq = AtomicInteger(100)

    init {
        createChannel()
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "任务与提醒", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "海投完成、追聊结果、需要处理的问题"
        }
        manager?.createNotificationChannel(channel)
    }

    fun alert(title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pi = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val cleanTitle = cleanTipText(title)
        val cleanText = cleanTipText(text)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_jobmate)
            .setContentTitle(cleanTitle)
            .setContentText(cleanText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanText))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { manager?.notify(seq.incrementAndGet(), notification) }
    }

    companion object {
        const val CHANNEL_ID = "jobmate_alerts"
    }
}
