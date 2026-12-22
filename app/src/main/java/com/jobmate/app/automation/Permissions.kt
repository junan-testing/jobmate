package com.jobmate.app.automation

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.jobmate.app.notify.MessageNotificationListener

/** 检查系统的无障碍 / 通知使用权是否已授予本应用。 */
object Permissions {

    fun accessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val target = ComponentName(context, AutoAccessibilityService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == target }
    }

    fun notificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver, "enabled_notification_listeners",
        ) ?: return false
        val target = ComponentName(context, MessageNotificationListener::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == target }
    }
}
