package com.jobmate.app.core

private val rangeSalaryRegex = Regex("(?i)\\d+(?:\\.\\d+)?\\s*[-~～—–]\\s*\\d+(?:\\.\\d+)?\\s*(?:k|w|千|万|元)")
private val singleSalaryRegex = Regex("(?i)^\\d+(?:\\.\\d+)?\\s*(?:k|w|千|万|元)(?:以上|以下)?(?:\\s*[·•]\\s*\\d+\\s*薪)?$")
private val salaryCountRegex = Regex("(?i)\\d+\\s*薪")

/**
 * 公司名清洗：同步/解析过程中，列表行错位时会把薪资范围或聊天预览当成公司名。
 * 统一在这里兜底，无效内容返回空字符串，避免进入已投公司名单。
 */
fun sanitizeCompanyName(raw: String): String {
    val t = raw.trim().replace(Regex("\\s+"), " ")
    if (t.length < 2 || t.length > 40) return ""
    if (t == "公司信息未同步" || t == "暂无消息" || t == "未知公司") return ""
    if (rangeSalaryRegex.containsMatchIn(t) || singleSalaryRegex.matches(t) ||
        salaryCountRegex.containsMatchIn(t) || looksLikeZhaopinMetaInfo(t)
    ) return ""
    if (looksLikeJobTitle(t)) return ""
    if (t.any { it == '|' || it == '｜' || it == '[' || it == ']' || it == '【' || it == '】' ||
            it == '，' || it == '。' || it == '！' || it == '？' || it == '：' || it == ':' }
    ) return ""
    val chatCues = listOf(
        "我发送", "我的", "发送的", "附件简历", "简历", "附件", "已读", "未读", "送达",
        "撤回", "打招呼", "您好", "你好", "不合适", "期待", "回复您", "感兴趣",
        "沟通记录", "面试邀请", "消息记录", "你：", "我：",
    )
    if (chatCues.any { t.contains(it) }) return ""
    if (t.any { it == '我' || it == '你' || it == '您' || it == '吗' || it == '呢' }) return ""
    if (t in setOf("好的", "收到", "可以", "谢谢", "嗯", "是的", "ok", "OK")) return ""
    if (t.first() in "·•-—~～/\\") return ""
    if (t.count { it == '·' } > 1) return ""
    return t
}
