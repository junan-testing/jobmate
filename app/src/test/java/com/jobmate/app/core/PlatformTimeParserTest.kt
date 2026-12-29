package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class PlatformTimeParserTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    private fun millis(text: String): Long =
        LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    // 2026-12-29 是周二
    private val now = millis("2026-12-29T15:30:00")

    @Test
    fun justNowAndRelative() {
        assertEquals(now, PlatformTimeParser.parse("刚刚", now))
        assertEquals(now - 5 * 60_000, PlatformTimeParser.parse("5分钟前", now))
        assertEquals(now - 2 * 3_600_000, PlatformTimeParser.parse("2 小时前", now))
        assertEquals(now - 3 * 86_400_000, PlatformTimeParser.parse("3天前", now))
    }

    @Test
    fun todayClock() {
        assertEquals(millis("2026-12-29T09:15:00"), PlatformTimeParser.parse("09:15", now))
        assertEquals(millis("2026-12-29T15:30:00"), PlatformTimeParser.parse("15:30", now))
        assertEquals(millis("2026-12-29T14:05:00"), PlatformTimeParser.parse("下午2:05", now))
        // 明显晚于当前时刻的钟点按昨天处理，不写未来日期
        assertEquals(millis("2026-12-28T23:59:00"), PlatformTimeParser.parse("23:59", now))
    }

    @Test
    fun yesterdayAndDayBefore() {
        assertEquals(millis("2026-12-28T00:00:00"), PlatformTimeParser.parse("昨天", now))
        assertEquals(millis("2026-12-28T10:20:00"), PlatformTimeParser.parse("昨天 10:20", now))
        assertEquals(millis("2026-12-27T00:00:00"), PlatformTimeParser.parse("前天", now))
    }

    @Test
    fun weekdayIsStrictlyBeforeToday() {
        // 今天周二：周一是昨天，周二是上周二，周五是上周五
        assertEquals(millis("2026-12-28T00:00:00"), PlatformTimeParser.parse("周一", now))
        assertEquals(millis("2026-12-22T00:00:00"), PlatformTimeParser.parse("周二", now))
        assertEquals(millis("2026-12-25T09:00:00"), PlatformTimeParser.parse("星期五 09:00", now))
        assertEquals(millis("2026-12-27T00:00:00"), PlatformTimeParser.parse("周日", now))
    }

    @Test
    fun monthDayAndFullDate() {
        assertEquals(millis("2026-12-25T00:00:00"), PlatformTimeParser.parse("12月25日", now))
        assertEquals(millis("2026-12-25T18:40:00"), PlatformTimeParser.parse("12月25日 18:40", now))
        // 未来的月日说明是去年
        assertEquals(millis("2025-12-31T00:00:00"), PlatformTimeParser.parse("12月31日", now))
        assertEquals(millis("2026-12-25T00:00:00"), PlatformTimeParser.parse("12-25", now))
        assertEquals(millis("2025-11-03T00:00:00"), PlatformTimeParser.parse("2025-11-03", now))
        assertEquals(millis("2025-11-03T08:00:00"), PlatformTimeParser.parse("2025/11/3 08:00", now))
        assertEquals(millis("2025-11-03T00:00:00"), PlatformTimeParser.parse("2025年11月3日", now))
    }

    @Test
    fun unparseableReturnsNull() {
        assertNull(PlatformTimeParser.parse("", now))
        assertNull(PlatformTimeParser.parse("12月8日发布", now))
        assertNull(PlatformTimeParser.parse("15-25K", now))
        assertNull(PlatformTimeParser.parse("您好", now))
    }

    @Test
    fun conversationParserExtractsTimeText() {
        val rows = listOf(
            listOf("张女士", "示例科技有限公司 | 测试工程师", "15-25K", "昨天", "[已读]", "您好，我有相关经验"),
        )
        val parsed = ConversationListParser.parseBossFieldRows(rows)
        assertEquals(1, parsed.size)
        assertEquals("昨天", parsed[0].timeText)

        val merged = ConversationListParser.parseMergedTexts(
            listOf("朱女士 · Oceanpayment | 测试工程师 · 12-15K · 12月25日 · [已读] · 您好，我有4年经验"),
        )
        assertEquals(1, merged.size)
        assertEquals("12月25日", merged[0].timeText)
    }
}
