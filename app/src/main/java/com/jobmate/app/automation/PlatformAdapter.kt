package com.jobmate.app.automation

import com.jobmate.app.core.Account
import com.jobmate.app.core.Conversation
import com.jobmate.app.core.FilterProfile
import com.jobmate.app.core.JobCard
import com.jobmate.app.core.Platform
import com.jobmate.app.core.ScannedConversation

class AutomationException(message: String) : Exception(message)

enum class ApplyOutcome { APPLIED, ALREADY, FAILED }

data class ApplyResult(
    val outcome: ApplyOutcome,
    val hrName: String = "",
    val greetingSent: Boolean = true,
    val message: String = "",
)

interface PlatformAdapter {
    val platform: Platform

    /** 打开平台「我的」页读取当前登录账号昵称；未登录返回 null。 */
    suspend fun detectAccountName(driver: UiDriver): String?

    /** 尝试切换平台内账号；成功返回 true（已在目标账号也返回 true）。 */
    suspend fun switchAccount(driver: UiDriver, account: Account): Boolean

    suspend fun openSearch(driver: UiDriver, keyword: String)

    /**
     * 把筛选方案设置到平台筛选面板。返回未能设置的项（warning）；找不到筛选入口时抛 AutomationException。
     */
    suspend fun applySearchFilters(driver: UiDriver, profile: FilterProfile): List<String>

    suspend fun scanJobs(driver: UiDriver): List<JobCard>
    suspend fun scrollJobs(driver: UiDriver): Boolean

    /** 打开职位 → 立即沟通/投递 → 发送打招呼短语 → 返回列表。 */
    suspend fun applyAndGreet(driver: UiDriver, job: JobCard, greeting: String): ApplyResult

    /** 流程被打断或误触跳到其他页面时，尝试退回平台职位列表根页面；成功返回 true。 */
    suspend fun recoverToJobList(driver: UiDriver): Boolean

    /** 打开消息页并扫描会话列表。 */
    suspend fun scanConversations(driver: UiDriver): List<ScannedConversation>

    /** 打开指定会话的聊天页。 */
    suspend fun openConversation(driver: UiDriver, conv: Conversation): Boolean

    /** 最近一次 openConversation 失败是否因为平台消息列表中确实找不到匹配的 HR/公司会话。 */
    fun lastConversationNotFound(): Boolean = false

    /** 在已打开的聊天页发送文本。 */
    suspend fun sendText(driver: UiDriver, conv: Conversation, text: String): Boolean
}

class AdapterRegistry(adapters: List<PlatformAdapter>) {
    private val map = adapters.associateBy { it.platform }
    fun get(platform: Platform): PlatformAdapter =
        map[platform] ?: throw AutomationException("未适配平台：${platform.label}")
}
