package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class FollowUpPolicyTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    private fun ts(date: String, time: String): Long =
        LocalDateTime.parse("${date}T${time}:00").atZone(zone).toInstant().toEpochMilli()

    private val rule = FollowUpRule(
        accountId = 1, enabled = true, delayHours = 24, maxCount = 3, minIntervalDays = 1,
        startMinute = 9 * 60, endMinute = 21 * 60, template = "您好",
    )

    private fun conv(
        lastOutboundAt: Long = ts("2026-12-20", "10:00"),
        appliedAt: Long = 0,
        lastMessage: String = "您好，我有相关工作经验",
        followCount: Int = 0,
        lastFollowAt: Long = 0,
        followedOn: String? = null,
        replyState: ReplyState = ReplyState.WAITING_REPLY,
        lastInboundAt: Long = 0,
        archived: Boolean = false,
    ) = Conversation(
        id = 1, accountId = 1, platform = Platform.BOSS, hrName = "张女士",
        company = "某某科技", jobTitle = "Android 开发",
        lastMessage = lastMessage,
        lastOutboundAt = lastOutboundAt, appliedAt = appliedAt,
        followCount = followCount, lastFollowAt = lastFollowAt, followedOn = followedOn,
        replyState = replyState, lastInboundAt = lastInboundAt, archived = archived,
    )

    @Test
    fun eligibleAfterDelayWithinWindow() {
        val decision = FollowUpPolicy.decide(conv(), rule, ts("2026-12-21", "10:00"), zone)
        assertTrue(decision.reason, decision.eligible)
    }

    @Test
    fun conversationWithoutAnyMessageIsNotEligible() {
        val decision = FollowUpPolicy.decide(conv(lastMessage = ""), rule, ts("2026-12-21", "10:00"), zone)
        assertFalse(decision.eligible)
        assertEquals("暂无会话消息", decision.reason)
    }

    @Test
    fun notEligibleBeforeDelay() {
        val decision = FollowUpPolicy.decide(conv(), rule, ts("2026-12-21", "09:59"), zone)
        assertFalse(decision.eligible)
        assertEquals("未到追聊时间", decision.reason)
    }

    @Test
    fun delayCanBeAnchoredOnAppliedAt() {
        val c = conv(lastOutboundAt = 0, appliedAt = ts("2026-12-20", "10:00"))
        assertTrue(FollowUpPolicy.decide(c, rule, ts("2026-12-21", "10:00"), zone).eligible)
        assertFalse(FollowUpPolicy.decide(c, rule, ts("2026-12-21", "09:00"), zone).eligible)
    }

    @Test
    fun missingTimestampsAreRejected() {
        val decision = FollowUpPolicy.decide(conv(lastOutboundAt = 0, appliedAt = 0), rule, ts("2026-12-21", "10:00"), zone)
        assertFalse(decision.eligible)
        assertEquals("缺少投递时间", decision.reason)
    }

    @Test
    fun dailyWindowBoundaries() {
        val old = conv(lastOutboundAt = ts("2026-12-19", "10:00"))
        assertFalse(FollowUpPolicy.decide(old, rule, ts("2026-12-21", "08:59"), zone).eligible)
        assertTrue(FollowUpPolicy.decide(old, rule, ts("2026-12-21", "09:00"), zone).eligible)
        assertTrue(FollowUpPolicy.decide(old, rule, ts("2026-12-21", "21:00"), zone).eligible)
        assertFalse(FollowUpPolicy.decide(old, rule, ts("2026-12-21", "21:01"), zone).eligible)
    }

    @Test
    fun overnightWindowIsSupported() {
        val overnight = rule.copy(startMinute = 22 * 60, endMinute = 6 * 60)
        val old = conv(lastOutboundAt = ts("2026-12-19", "10:00"))
        assertTrue(FollowUpPolicy.decide(old, overnight, ts("2026-12-21", "23:00"), zone).eligible)
        assertTrue(FollowUpPolicy.decide(old, overnight, ts("2026-12-21", "05:00"), zone).eligible)
        assertFalse(FollowUpPolicy.decide(old, overnight, ts("2026-12-21", "12:00"), zone).eligible)
    }

    @Test
    fun followedTodayBlocksUntilNextDay() {
        val c = conv(followCount = 1, lastFollowAt = ts("2026-12-21", "10:05"), followedOn = "2026-12-21")
        val sameDay = FollowUpPolicy.decide(c, rule, ts("2026-12-21", "15:00"), zone)
        assertFalse(sameDay.eligible)
        assertEquals("当天已追聊", sameDay.reason)

        val nextDay = FollowUpPolicy.decide(c, rule, ts("2026-12-22", "10:30"), zone)
        assertTrue(nextDay.reason, nextDay.eligible)
        assertTrue(FollowUpPolicy.followedToday(c, ts("2026-12-21", "23:59"), zone))
        assertFalse(FollowUpPolicy.followedToday(c, ts("2026-12-22", "00:01"), zone))
    }

    @Test
    fun minIntervalDaysBlocks() {
        val strict = rule.copy(minIntervalDays = 2)
        val c = conv(followCount = 1, lastFollowAt = ts("2026-12-21", "10:05"), followedOn = "2026-12-21")
        val decision = FollowUpPolicy.decide(c, strict, ts("2026-12-22", "10:30"), zone)
        assertFalse(decision.eligible)
        assertEquals("未到最小间隔", decision.reason)
        assertTrue(FollowUpPolicy.decide(c, strict, ts("2026-12-23", "10:05"), zone).eligible)
    }

    @Test
    fun maxCountBlocks() {
        val c = conv(followCount = 3, lastFollowAt = ts("2026-12-19", "10:00"), followedOn = "2026-12-19")
        val decision = FollowUpPolicy.decide(c, rule, ts("2026-12-22", "10:30"), zone)
        assertFalse(decision.eligible)
        assertEquals("已达追聊次数上限", decision.reason)
    }

    @Test
    fun repliedStoppedAndArchivedBlock() {
        val replied = FollowUpPolicy.decide(conv(replyState = ReplyState.REPLIED), rule, ts("2026-12-21", "10:00"), zone)
        assertFalse(replied.eligible)
        assertEquals("已回复", replied.reason)

        val stopped = FollowUpPolicy.decide(conv(replyState = ReplyState.STOPPED), rule, ts("2026-12-21", "10:00"), zone)
        assertFalse(stopped.eligible)

        val archived = FollowUpPolicy.decide(conv(archived = true), rule, ts("2026-12-21", "10:00"), zone)
        assertFalse(archived.eligible)
        assertEquals("会话已归档", archived.reason)
    }

    @Test
    fun inboundNewerThanOutboundBlocks() {
        val c = conv(lastInboundAt = ts("2026-12-20", "12:00"))
        val decision = FollowUpPolicy.decide(c, rule, ts("2026-12-21", "10:00"), zone)
        assertFalse(decision.eligible)
        assertEquals("对方已回复", decision.reason)
    }

    @Test
    fun ruleMustExistAndBeEnabled() {
        assertFalse(FollowUpPolicy.decide(conv(), null, ts("2026-12-21", "10:00"), zone).eligible)
        assertFalse(FollowUpPolicy.decide(conv(), rule.copy(enabled = false), ts("2026-12-21", "10:00"), zone).eligible)
    }

    @Test
    fun pendingCountMatchesDecide() {
        val now = ts("2026-12-21", "10:30")
        val eligible = conv().copy(id = 2)
        val blocked = conv(followedOn = "2026-12-21", followCount = 1)
        val list = listOf(eligible, blocked)
        assertEquals(1, FollowUpPolicy.pendingCount(list, mapOf(1L to rule), now, zone))
        val due = FollowUpPolicy.dueConversations(list, mapOf(1L to rule), now, 1L, zone)
        assertEquals(listOf(2L), due.map { it.id })
    }

    @Test
    fun badgeLabels() {
        val now = ts("2026-12-21", "10:30")
        assertEquals("待追聊", FollowUpPolicy.badgeLabel(conv(), rule, now, zone))
        assertEquals("今日已追聊", FollowUpPolicy.badgeLabel(conv(followedOn = "2026-12-21", followCount = 1), rule, now, zone))
        assertEquals("次数用尽", FollowUpPolicy.badgeLabel(conv(followCount = 3), rule, now, zone))
        assertEquals("已回复", FollowUpPolicy.badgeLabel(conv(replyState = ReplyState.REPLIED), rule, now, zone))
        assertEquals("已停止", FollowUpPolicy.badgeLabel(conv(replyState = ReplyState.STOPPED), rule, now, zone))
        assertEquals("等待回复", FollowUpPolicy.badgeLabel(conv(), null, now, zone))
    }

    @Test
    fun dayKeyUsesGivenZone() {
        val lateNight = ts("2026-12-21", "23:30")
        assertEquals("2026-12-21", FollowUpPolicy.dayKey(lateNight, zone))
        assertEquals("2026-12-21", FollowUpPolicy.dayKey(lateNight, ZoneId.of("UTC")))
        val earlyMorning = ts("2026-12-22", "07:00")
        assertEquals("2026-12-22", FollowUpPolicy.dayKey(earlyMorning, zone))
        assertEquals("2026-12-21", FollowUpPolicy.dayKey(earlyMorning, ZoneId.of("UTC")))
    }
}
