package com.jobmate.app.automation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SyncProgress(
    val running: Boolean = false,
    val label: String = "消息同步",
    val platform: String = "",
    val detail: String = "",
    val pages: Int = 0,
    val conversations: Int = 0,
    val companies: Int = 0,
)

/** 消息同步进度（手动同步与首次初始化同步共用），悬浮窗据此显示同步进度。 */
object SyncProgressBus {
    private val _state = MutableStateFlow(SyncProgress())
    val state: StateFlow<SyncProgress> = _state.asStateFlow()
    @Volatile
    var cancelRequested: Boolean = false
        private set

    fun start(label: String, detail: String = "准备同步消息…") {
        cancelRequested = false
        _state.value = SyncProgress(running = true, label = label, detail = detail)
    }

    fun requestCancel() {
        if (_state.value.running) cancelRequested = true
    }

    fun clearCancel() {
        cancelRequested = false
    }

    fun update(
        platform: String? = null,
        detail: String? = null,
        pages: Int? = null,
        conversations: Int? = null,
        companies: Int? = null,
    ) {
        _state.update { cur ->
            if (!cur.running) cur
            else cur.copy(
                platform = platform ?: cur.platform,
                detail = detail ?: cur.detail,
                pages = pages ?: cur.pages,
                conversations = conversations ?: cur.conversations,
                companies = companies ?: cur.companies,
            )
        }
    }

    fun finish() {
        _state.value = SyncProgress()
    }
}
