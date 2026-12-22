# 保留无障碍服务与通知监听服务（由系统按 Manifest 实例化）
-keep class com.jobmate.app.automation.AutoAccessibilityService { *; }
-keep class com.jobmate.app.notify.MessageNotificationListener { *; }
-keep class com.jobmate.app.notify.FollowUpAlarmReceiver { *; }
-keep class com.jobmate.app.notify.BootReceiver { *; }
