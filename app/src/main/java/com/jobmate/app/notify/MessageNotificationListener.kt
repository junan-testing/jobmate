package com.jobmate.app.notify

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.jobmate.app.JobMateApp
import com.jobmate.app.core.NotificationParser
import com.jobmate.app.core.Platform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 只处理 BOSS直聘 / 智联招聘 的通知，解析出发送者与消息内容写入本地会话。
 * 系统通知与其它应用的通知直接忽略，数据不出本机。
 */
class MessageNotificationListener : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn ?: return
        val platform = Platform.fromPackage(notification.packageName) ?: return
        if (notification.isOngoing) return
        val n = notification.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val parsed = NotificationParser.parse(notification.packageName, title, text) ?: return
        val app = applicationContext as? JobMateApp ?: return
        val ts = notification.postTime.takeIf { it > 0 } ?: System.currentTimeMillis()

        scope.launch {
            runCatching { app.store.recordInbound(platform, parsed.sender, parsed.content, ts) }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
