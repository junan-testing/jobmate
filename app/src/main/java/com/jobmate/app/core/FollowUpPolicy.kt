package com.jobmate.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class FollowUpDecision(val eligible: Boolean, val reason: String)

/**
 * 定时追聊规则（纯逻辑，可单元测试）。
 *
 * 规则要点：
 * 1. 仅「待追聊」会话可追聊；对方回复后停止自动追聊。
 * 2. 当天追聊后写入 followedOn=当天日期，当天不再追聊；次日可再次进入待追聊。
 * 3. 追聊次数达到 maxCount 后不再追聊。
 * 4. 以最近一次我方消息（或投递时间）为锚点，需等待 delayHours 小时。
 * 5. 两次追聊至少间隔 minIntervalDays 天；仅在设定的每日时段内执行。
 */
object FollowUpPolicy {

    fun dayKey(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toString()

    fun followedToday(conv: Conversation, now: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean =
        conv.followedOn == dayKey(now, zone)

    fun inWindow(minuteOfDay: Int, startMinute: Int, endMinute: Int): Boolean {
        val s = startMinute.coerceIn(0, 24 * 60)
        val e = endMinute.coerceIn(0, 24 * 60)
        return if (s <= e) minuteOfDay in s..e else (minuteOfDay >= s || minuteOfDay <= e)
    }

    fun decide(
        conv: Conversation,
        rule: FollowUpRule?,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): FollowUpDecision {
        if (rule == null) return FollowUpDecision(false, "未配置追聊规则")
        if (!rule.enabled) return FollowUpDecision(false, "追聊规则已关闭")
        if (conv.archived) return FollowUpDecision(false, "会话已归档")
        if (conv.followUpExcluded) return FollowUpDecision(false, "已从待追聊列表移除")
        if (conv.lastMessage.isBlank()) return FollowUpDecision(false, "暂无会话消息")
        if (conv.replyState != ReplyState.WAITING_REPLY) return FollowUpDecision(false, conv.replyState.label)
        if (conv.lastInboundAt > conv.lastOutboundAt) return FollowUpDecision(false, "对方已回复")
        if (followedToday(conv, now, zone)) return FollowUpDecision(false, "当天已追聊")
        if (conv.followCount >= rule.maxCount) return FollowUpDecision(false, "已达追聊次数上限")

        val anchor = if (conv.lastOutboundAt > 0) conv.lastOutboundAt else conv.appliedAt
        if (anchor <= 0) return FollowUpDecision(false, "缺少投递时间")
        if (now < anchor + rule.delayHours.coerceAtLeast(0) * 3_600_000L) {
            return FollowUpDecision(false, "未到追聊时间")
        }
        if (conv.lastFollowAt > 0 && now < conv.lastFollowAt + rule.minIntervalDays.coerceAtLeast(0) * 86_400_000L) {
            return FollowUpDecision(false, "未到最小间隔")
        }
        val time = Instant.ofEpochMilli(now).atZone(zone).toLocalTime()
        val minute = time.hour * 60 + time.minute
        if (!inWindow(minute, rule.startMinute, rule.endMinute)) {
            return FollowUpDecision(false, "不在追聊时段")
        }
        return FollowUpDecision(true, "可追聊")
    }

    fun dueConversations(
        conversations: List<Conversation>,
        rules: Map<Long, FollowUpRule>,
        now: Long,
        accountId: Long? = null,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Conversation> = conversations.filter { conv ->
        (accountId == null || conv.accountId == accountId) &&
            decide(conv, rules[conv.accountId], now, zone).eligible
    }

    /** 首页「待追聊」计数：与会话列表共享同一套判定，避免数字不一致。 */
    fun pendingCount(
        conversations: List<Conversation>,
        rules: Map<Long, FollowUpRule>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Int = dueConversations(conversations, rules, now, null, zone).size

    /** 会话列表展示用：区分「今日已追聊」与一般状态。 */
    fun badgeLabel(conv: Conversation, rule: FollowUpRule?, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (conv.replyState == ReplyState.REPLIED) return "已回复"
        if (conv.replyState == ReplyState.STOPPED) return "已停止"
        if (conv.followUpExcluded) return "已移除追聊"
        if (followedToday(conv, now, zone)) return "今日已追聊"
        if (rule != null && conv.followCount >= rule.maxCount) return "次数用尽"
        if (rule != null && decide(conv, rule, now, zone).eligible) return "待追聊"
        return "等待回复"
    }
}
