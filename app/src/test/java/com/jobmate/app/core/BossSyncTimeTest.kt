package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

/** BUG-032：BOSS 整行节点不含时间，独立时间节点按纵坐标关联；空时间不覆盖已有日期。 */
class BossSyncTimeTest {

    private fun row(name: String, company: String, preview: String) =
        "$name · $company | 测试工程师 · 12-15K · [已读] · $preview"

    @Test
    fun `独立时间节点落在行范围内时关联到该会话`() {
        val nodes = listOf(
            ConversationListParser.PositionedText(row("朱女士", "甲公司", "您好，我有4年经验"), 100, 300),
            ConversationListParser.PositionedText("昨天", 120, 160),
            ConversationListParser.PositionedText(row("李先生", "乙公司", "方便聊聊吗"), 300, 500),
            ConversationListParser.PositionedText("周一", 320, 360),
        )
        val out = ConversationListParser.parseMergedWithTimes(nodes)
        assertEquals(2, out.size)
        assertEquals("昨天", out.first { it.hrName == "朱女士" }.timeText)
        assertEquals("周一", out.first { it.hrName == "李先生" }.timeText)
    }

    @Test
    fun `时间节点在行范围外不关联`() {
        val nodes = listOf(
            ConversationListParser.PositionedText(row("朱女士", "甲公司", "您好，我有4年经验"), 100, 300),
            ConversationListParser.PositionedText("昨天", 400, 440),
        )
        val out = ConversationListParser.parseMergedWithTimes(nodes)
        assertEquals(1, out.size)
        assertEquals("", out[0].timeText)
    }

    @Test
    fun `时间节点同时落入两行重叠范围时不关联防错配`() {
        val nodes = listOf(
            ConversationListParser.PositionedText(row("朱女士", "甲公司", "您好，我有4年经验"), 100, 320),
            ConversationListParser.PositionedText(row("李先生", "乙公司", "方便聊聊吗"), 280, 500),
            ConversationListParser.PositionedText("昨天", 290, 310),
        )
        val out = ConversationListParser.parseMergedWithTimes(nodes)
        assertEquals(2, out.size)
        assertEquals("", out.first { it.hrName == "朱女士" }.timeText)
        assertEquals("", out.first { it.hrName == "李先生" }.timeText)
    }

    @Test
    fun `跨页重复会话后扫到的时间补齐空值`() {
        val first = ScannedConversation("朱女士", "甲公司", preview = "您好", timeText = "")
        val second = ScannedConversation("朱女士", "甲公司", preview = "您好", timeText = "12月25日")
        assertEquals("12月25日", ConversationListParser.mergeScanned(first, second).timeText)
        // 已有时间不被空值或新值覆盖（先扫到为准）
        assertEquals("12月25日", ConversationListParser.mergeScanned(second, first).timeText)
    }

    @Test
    fun `没读到平台时间时不覆盖已有日期与原文`() {
        val kept = SyncMergePolicy.decide(
            existingTs = 1_700_000_000_000L,
            existingTimeText = "昨天",
            incomingTs = 1_800_000_000_000L,
            incomingTimeText = "",
            tsIsPlatformTime = false,
        )
        assertEquals(1_700_000_000_000L, kept.lastMessageAt)
        assertEquals("昨天", kept.platformTimeText)
        assertEquals(false, kept.useIncomingTs)

        val updated = SyncMergePolicy.decide(
            existingTs = 1_700_000_000_000L,
            existingTimeText = "昨天",
            incomingTs = 1_800_000_000_000L,
            incomingTimeText = "刚刚",
            tsIsPlatformTime = true,
        )
        assertEquals(1_800_000_000_000L, updated.lastMessageAt)
        assertEquals("刚刚", updated.platformTimeText)
        assertEquals(true, updated.useIncomingTs)
    }
}
