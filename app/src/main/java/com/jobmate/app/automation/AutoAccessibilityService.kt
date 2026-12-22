package com.jobmate.app.automation

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class AutoAccessibilityService : AccessibilityService() {

    private var overlay: TaskOverlay? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        AccessibilityBridge.service = this
        overlay?.stop()
        overlay = TaskOverlay(this).also { it.start() }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        overlay?.stop()
        overlay = null
        if (AccessibilityBridge.service === this) AccessibilityBridge.service = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        overlay?.stop()
        overlay = null
        if (AccessibilityBridge.service === this) AccessibilityBridge.service = null
        super.onDestroy()
    }
}

object AccessibilityBridge {
    @Volatile
    var service: AutoAccessibilityService? = null
        internal set

    val connected: Boolean get() = service != null

    fun driver(): UiDriver? = service?.let { AndroidUiDriver(it) }
}
