package com.jobmate.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.app.KeyguardManager
import com.jobmate.app.JobMateApp
import com.jobmate.app.automation.Permissions
import com.jobmate.app.core.FollowUpPolicy
import kotlinx.coroutines.launch

object FollowUpScheduler {
    private const val REQUEST_CODE = 1001
    private const val INTERVAL_MS = 15 * 60_000L

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, FollowUpAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun schedule(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + 60_000L,
                INTERVAL_MS,
                pendingIntent(context),
            )
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pendingIntent(context))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        FollowUpScheduler.schedule(context)
    }
}

class FollowUpAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? JobMateApp ?: return
        val pending = goAsync()
        app.appScope.launch {
            try {
                app.store.reload()
                if (!app.store.autoFollowEnabled()) return@launch
                val data = app.store.data.value
                val due = FollowUpPolicy.pendingCount(data.conversations, data.rules, System.currentTimeMillis())
                if (due <= 0) return@launch

                val pm = context.getSystemService(PowerManager::class.java)
                val km = context.getSystemService(KeyguardManager::class.java)
                if (pm?.isInteractive != true || km?.isKeyguardLocked == true) {
                    app.notifier.alert("有 $due 条会话待追聊", "解锁手机并打开海投助手后可自动追聊")
                    return@launch
                }
                if (!Permissions.accessibilityEnabled(context)) {
                    app.notifier.alert("有 $due 条会话待追聊", "请在海投助手中开启无障碍服务")
                    return@launch
                }
                app.engine.runFollowUps(manual = false)
            } catch (e: Exception) {
                runCatching { app.store.log("ERROR", "定时追聊调度异常：${e.message}") }
            } finally {
                pending.finish()
            }
        }
    }
}
