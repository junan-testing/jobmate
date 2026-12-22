package com.jobmate.app.core

data class ParsedNotification(val sender: String, val content: String)

/**
 * 从平台推送通知中解析 HR 名称与消息内容。
 * 两类常见形态：
 *  A. title=平台名, text="张女士：你好，方便聊聊吗"
 *  B. title="张女士", text="你好，方便聊聊吗"
 * 解析失败（系统提醒、营销推送）返回 null，不写入会话。
 */
object NotificationParser {

    private val senderRegex = Regex("^\\s*([^：:\\n]{1,24})[：:]\\s*(.+)$", RegexOption.DOT_MATCHES_ALL)

    private val promoWords = listOf("提醒", "通知", "推荐", "精选", "活动", "福利", "周报", "日报", "更新", "新职位", "简历被查看")

    fun parse(pkg: String, title: String?, text: String?): ParsedNotification? {
        val platform = Platform.fromPackage(pkg) ?: return null
        val t = title?.trim().orEmpty()
        val body = text?.trim().orEmpty()
        if (body.isEmpty()) return null

        val titleIsPlatform = t.isEmpty() || t.equals(platform.label, ignoreCase = true) || t.contains(platform.label, ignoreCase = true)
        if (!titleIsPlatform) {
            if (t.length > 24) return null
            if (promoWords.any { t.contains(it) }) return null
            if (t == platform.label) return null
            return ParsedNotification(cleanSender(t), body)
        }

        val m = senderRegex.matchEntire(body) ?: return null
        val sender = m.groupValues[1].trim()
        val content = m.groupValues[2].trim()
        if (sender.isEmpty() || content.isEmpty()) return null
        if (sender == "你" || sender == "我") return null
        if (promoWords.any { sender.contains(it) }) return null
        return ParsedNotification(cleanSender(sender), content)
    }

    private fun cleanSender(raw: String): String =
        raw.trim().removeSuffix("：").removeSuffix(":").take(24)
}
