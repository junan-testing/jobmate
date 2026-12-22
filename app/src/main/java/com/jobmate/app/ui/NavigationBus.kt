package com.jobmate.app.ui

import kotlinx.coroutines.flow.MutableStateFlow

/** 应用内导航请求（悬浮窗等非 Compose 组件用它通知页面跳转）。 */
object NavigationBus {
    val homeRequests = MutableStateFlow(0L)
    val tasksRequests = MutableStateFlow(0L)

    fun requestHome() {
        homeRequests.value = System.currentTimeMillis()
    }

    fun requestTasks() {
        tasksRequests.value = System.currentTimeMillis()
    }
}
