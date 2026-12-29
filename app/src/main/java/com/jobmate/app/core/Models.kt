package com.jobmate.app.core

/**
 * 平台枚举。id 用于本地存储，packageName 用于拉起官方 App。
 */
enum class Platform(val id: String, val label: String, val packageName: String) {
    BOSS("boss", "BOSS直聘", "com.hpbr.bosszhipin"),
    ZHAOPIN("zhaopin", "智联招聘", "com.zhaopin.social");

    companion object {
        fun fromId(id: String?): Platform = entries.firstOrNull { it.id == id } ?: BOSS
        fun fromPackage(pkg: String?): Platform? = entries.firstOrNull { it.packageName == pkg }
    }
}

enum class LoginState(val label: String) {
    UNKNOWN("未检测"), LOGGED_IN("已登录"), NEED_LOGIN("需重新登录")
}

data class Account(
    val id: Long = 0,
    val platform: Platform,
    val nickname: String,
    val note: String = "",
    val enabled: Boolean = true,
    val deviceActive: Boolean = false,
    val loginState: LoginState = LoginState.UNKNOWN,
    val createdAt: Long = 0,
    val lastSeenAt: Long = 0,
)

enum class ReplyState(val label: String) {
    WAITING_REPLY("待追聊"), REPLIED("已回复"), STOPPED("已停止")
}

data class Conversation(
    val id: Long = 0,
    val accountId: Long,
    val platform: Platform,
    val hrName: String,
    val company: String = "",
    val jobTitle: String = "",
    val lastMessage: String = "",
    val lastMessageAt: Long = 0,
    val unread: Int = 0,
    val replyState: ReplyState = ReplyState.WAITING_REPLY,
    val followedOn: String? = null,
    val followCount: Int = 0,
    val lastFollowAt: Long = 0,
    val lastInboundAt: Long = 0,
    val lastOutboundAt: Long = 0,
    val appliedAt: Long = 0,
    val archived: Boolean = false,
    val followUpExcluded: Boolean = false,
    val labels: String = "",
    val salary: String = "",
    /** 平台会话列表显示的日期原文（如「昨天」「周一」），同步时原样保存，列表优先原样显示；空表示无原文。 */
    val platformTimeText: String = "",
)

enum class Direction { IN, OUT }

data class Message(
    val id: Long = 0,
    val conversationId: Long,
    val direction: Direction,
    val content: String,
    val timestamp: Long,
    val source: String = "MANUAL",
)

enum class ApplyStatus(val label: String) {
    APPLIED("已投递"), REPLIED("已回复"), INTERVIEW("约面试"), REJECTED("不合适"), CLOSED("已关闭")
}

data class ApplicationRecord(
    val id: Long = 0,
    val accountId: Long,
    val platform: Platform,
    val jobKey: String,
    val company: String,
    val jobTitle: String,
    val salary: String = "",
    val city: String = "",
    val status: ApplyStatus = ApplyStatus.APPLIED,
    val appliedAt: Long = 0,
    val greetingSent: Boolean = true,
    val conversationId: Long = 0,
    val note: String = "",
)

/**
 * 扫描到的职位卡片（纯数据，便于单元测试）。
 */
data class JobCard(
    val title: String,
    val company: String,
    val salary: String = "",
    val tags: List<String> = emptyList(),
    val city: String = "",
) {
    val key: String get() = jobKey(company, title)
}

enum class TaskStatus(val label: String) {
    IDLE("未开始"), RUNNING("运行中"), PAUSED("已暂停"), COMPLETED("已完成")
}

/**
 * 求职筛选方案：字段与平台筛选面板对应（值均使用平台显示的中文选项文案）。
 * salary 用 K 为单位，0 表示不限。
 */
data class FilterProfile(
    val id: Long = 0,
    val name: String,
    val platform: Platform,
    val city: String = "",
    val salaryMinK: Int = 0,
    val salaryMaxK: Int = 0,
    val salaryLabel: String = "",
    val experience: String = "",
    val education: String = "",
    val companySize: String = "",
    val companyNature: String = "",
    val financing: String = "",
    val publishDate: String = "",
    val industry: String = "",
    val jobType: String = "",
    val extra: String = "",
    val hotFilter: String = "",
    val activeStatus: String = "",
    val extraTags: String = "",
    val createdAt: Long = 0,
) {
    fun salaryText(): String = salaryLabel.ifBlank {
        when {
            salaryMinK <= 0 && salaryMaxK <= 0 -> ""
            salaryMaxK <= 0 -> "${salaryMinK}K以上"
            salaryMinK <= 0 -> "${salaryMaxK}K以下"
            else -> "${salaryMinK}-${salaryMaxK}K"
        }
    }

    fun summary(): String = listOf(
        city, salaryLabel.ifBlank { salaryText() }, experience, education, companySize, companyNature,
        financing, industry, jobType, publishDate, hotFilter, activeStatus, extra, extraTags,
    ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "不限条件" }
}

data class Task(
    val id: Long = 0,
    val accountId: Long,
    val name: String,
    val keywords: String = "",
    /** 旧版任务级岗位屏蔽词（v2.21.0 起改全局共用管理，此列仅保留兼容，不再读写生效）。 */
    val excludeKeywords: String = "",
    val excludeCompanies: String = "",
    /** 旧版任务级标签黑名单（v2.21.0 起改全局共用管理，此列仅保留兼容，不再读写生效）。 */
    val tagBlacklist: String = "",
    /** 任务投递上限：本任务实际投递的简历份数，达到后自动停止；重置进度后可重新投递。 */
    val deliveryCap: Int = 30,
    val intervalMinMs: Long = 8000,
    val intervalMaxMs: Long = 20000,
    val greeting: String = "",
    val filterProfileId: Long = 0,
    val status: TaskStatus = TaskStatus.IDLE,
    val executed: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    val lastRunAt: Long = 0,
    val createdAt: Long = 0,
    val pinned: Boolean = false,
)

data class FollowUpRule(
    val accountId: Long,
    val enabled: Boolean = true,
    val delayHours: Int = 24,
    val maxCount: Int = 3,
    val minIntervalDays: Int = 1,
    val startMinute: Int = 9 * 60,
    val endMinute: Int = 21 * 60,
    val template: String = "",
)

enum class TemplateScene(val label: String) {
    GREETING("打招呼"), FOLLOW_UP("追聊"), QUICK("快捷回复")
}

data class Template(
    val id: Long = 0,
    val name: String,
    val scene: TemplateScene,
    val content: String,
    val builtIn: Boolean = false,
)

data class LogEntry(
    val id: Long = 0,
    val ts: Long,
    val level: String,
    val message: String,
    val accountId: Long = 0,
)

data class EngineState(
    val running: Boolean = false,
    val taskId: Long = 0,
    val label: String = "",
    val step: String = "",
)

/** 会话列表扫描结果。 */
data class ScannedConversation(
    val hrName: String,
    val company: String = "",
    val jobTitle: String = "",
    val preview: String = "",
    val unread: Boolean = false,
    val previewIsOurs: Boolean = false,
    val salary: String = "",
    /** 平台会话列表上显示的时间文本（如「昨天」「12月25日」），同步时换算为消息日期；读不到为空。 */
    val timeText: String = "",
)

private val DRAFT_PREVIEW_REGEX = Regex("^\\s*[\\[【]\\s*草稿\\s*[\\]】]?\\s*[:：]?\\s*")

/** 平台会话列表里以 [草稿] 开头的最后一条消息是我方未发送的草稿，不应计入已发送/待追聊。 */
fun isDraftPreview(text: String): Boolean = DRAFT_PREVIEW_REGEX.containsMatchIn(text)

/** 公司黑名单关键词匹配：支持全称、公司名片段以及带省略号的截断名称。 */
fun companyMatchesKeyword(keyword: String, company: String): Boolean {
    fun norm(input: String) = input.trim().lowercase()
        .replace(Regex("\\s+"), " ")
        .removeSuffix("...").removeSuffix("…")
        .replace(" ", "")
    val k = norm(keyword)
    val c = norm(company)
    if (k.isEmpty() || c.isEmpty()) return false
    return c.contains(k) || (c.length >= 4 && k.contains(c))
}

/**
 * 判断智联消息行里被误当公司名的职位元信息，例如“15薪 · 12月8日发布”、
 * “工作地点：光明区 …”、“16-24K · 13薪”、“本科 · 5-10年”等。
 */
fun looksLikeZhaopinMetaInfo(text: String): Boolean {
    val t = text.trim()
    if (t.isEmpty()) return false
    if (t.startsWith("工作地点") || t.startsWith("工作地址") || t.startsWith("上班地点")) return true
    if (t.contains("发布") && (t.contains("月") || t.contains("日"))) return true
    if (Regex("\\d+\\s*薪").containsMatchIn(t)) return true
    if (t.length <= 20 && JobListParser.looksLikeSalary(t)) return true
    if (t.contains("·") && Regex("(本科|大专|硕士|博士|中专|高中|初中|应届|在校|\\d+年)").containsMatchIn(t)) return true
    return false
}

/** 统一职位去重键：公司 + 职位名，忽略大小写与多余空白。 */
fun jobKey(company: String, title: String): String =
    (company.trim() + "|" + title.trim())
        .lowercase()
        .replace(Regex("\\s+"), " ")

data class KnownCompany(
    val accountId: Long,
    val platform: Platform,
    val company: String,
    val source: String = "messages",
    val createdAt: Long = 0,
)

/** 首页/消息页需要的聚合快照。 */
data class LoadedData(
    val accounts: List<Account> = emptyList(),
    val conversations: List<Conversation> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val applications: List<ApplicationRecord> = emptyList(),
    val templates: List<Template> = emptyList(),
    val filterProfiles: List<FilterProfile> = emptyList(),
    val rules: Map<Long, FollowUpRule> = emptyMap(),
    val logs: List<LogEntry> = emptyList(),
    val todayApplied: Int = 0,
    val todayFollowUps: Int = 0,
    val todayAppliedByAccount: Map<Long, Int> = emptyMap(),
    val unreadTotal: Int = 0,
    val pendingFollowUpCount: Int = 0,
    val autoFollowEnabled: Boolean = true,
    val myName: String = "",
    val onboardingDone: Boolean = true,
    val initSyncDone: Boolean = false,
    val customVars: Map<String, String> = emptyMap(),
    /** 内置变量显示顺序（变量名如 {岗位}），空表示默认顺序。 */
    val builtinVarOrder: List<String> = emptyList(),
    val companyBlacklist: List<String> = emptyList(),
    /** 岗位屏蔽词（全局共用，所有任务与平台）：职位名/公司/标签或详情命中时跳过并提示。 */
    val jobBlockWords: List<String> = emptyList(),
    /** 标签黑名单（全局共用，所有任务与平台）：职位卡片标签命中时跳过并提示。 */
    val tagBlacklist: List<String> = emptyList(),
    val knownCompanies: List<KnownCompany> = emptyList(),
    val automationComponents: List<AutomationComponentOverride> = emptyList(),
    val themeConfig: AppThemeConfig = AppThemeConfig(),
) {
    fun account(id: Long): Account? = accounts.firstOrNull { it.id == id }
    fun conversation(id: Long): Conversation? = conversations.firstOrNull { it.id == id }
    fun rule(accountId: Long): FollowUpRule? = rules[accountId]
    fun filterProfile(id: Long): FilterProfile? = filterProfiles.firstOrNull { it.id == id }
}
