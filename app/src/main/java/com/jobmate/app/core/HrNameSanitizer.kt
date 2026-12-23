package com.jobmate.app.core

private val rejectedHrExact = setOf(
    "已读", "未读", "送达", "已回复", "对方已读", "新招呼",
    "有交换", "有面试", "聊天记录", "活动通知", "标记不合适", "标记不合适的消息",
    "不合适", "软件测试", "测试", "测试开发", "测试工程师", "开发工程师", "产品经理", "项目经理",
    "运营", "设计师", "销售", "客服", "人事", "行政", "财务", "法务", "实施工程师", "运维工程师",
    "数据分析师", "算法工程师", "前端开发", "后端开发", "全栈开发", "招聘者", "HR", "hr",
    "消息", "通知", "面试", "沟通", "聊天", "交换", "活动", "系统通知", "职位推荐", "简历推荐",
    "求职助手", "求职提醒", "BOSS直聘", "智联招聘", "小智",
)

private val rejectedHrContains = listOf(
    "已读", "未读", "送达", "已回复", "对方已读", "新招呼",
    "有交换", "有面试", "聊天记录", "活动通知", "标记不合适", "不合适",
    "多位HR", "对你", "正在与", "发布了新职位", "新岗位推荐",
    "沟通", "聊天", "消息记录", "面试", "交换", "活动", "通知", "推荐职位", "职位推荐",
    "简历", "附件", "草稿", "招聘者",
)

private val hrRejectedChars = setOf('[', ']', '【', '】', '·', '•', '|', '｜', ',', '，', '.', '。', '!', '！', '?', '？', ':', '：', ';', '；', '/', '\\', '的')

private val jobTitleExact = setOf(
    "软件测试", "自动化测试", "功能测试", "性能测试", "测试开发", "测试工程师",
    "前端开发", "后端开发", "全栈开发", "Java开发", "Android开发", "iOS开发",
    "开发工程师", "算法工程师", "产品经理", "项目经理", "运营专员", "设计师",
    "UI设计师", "销售经理", "客服专员", "人事专员", "行政专员", "财务专员",
    "招聘专员", "实施工程师", "运维工程师", "数据分析师", "数据开发",
    "软件工程师", "硬件工程师", "机械工程师", "电气工程师", "结构工程师",
    "嵌入式工程师", "算法", "开发", "测试", "工程师", "产品经理", "项目经理",
)

private val jobTitleSuffix = Regex(
    "(?:工程师|开发|测试|产品经理|项目经理|设计师|运营|销售|客服|人事|行政|财务|会计|法务|采购|助理|实习生|架构师|分析师|策划|编辑|讲师|顾问|专员)$",
)

private fun isJobTitle(text: String): Boolean {
    if (text in jobTitleExact) return true
    if (jobTitleSuffix.containsMatchIn(text)) return true
    // 允许“王经理 / 李主管 / 张总监”这类真实昵称；较长的“产品经理 / 测试经理”按岗位名过滤。
    if (text.length > 3 && (text.endsWith("经理") || text.endsWith("主管") || text.endsWith("总监"))) return true
    return false
}

fun looksLikeJobTitle(text: String): Boolean = isJobTitle(text.trim().replace(Regex("\\s+"), " "))

/**
 * 清洗会话列表中误识别的 HR 名称。
 * 平台列表里的 [已读]、有交换、聊天记录、活动通知和岗位名称等都不是联系人。
 */
fun sanitizeHrName(raw: String): String {
    val t = raw.trim().replace(Regex("\\s+"), " ")
    if (t.isEmpty() || t.length > 16) return ""
    if (t.any { it in hrRejectedChars }) return ""
    if (t in rejectedHrExact) return ""
    if (rejectedHrContains.any { t.contains(it) }) return ""
    if (t.startsWith("您") || t.startsWith("你") || t.startsWith("我")) return ""
    if (isJobTitle(t)) return ""
    return t
}
