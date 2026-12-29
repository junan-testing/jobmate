package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ChatTimeLabelTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    private fun millis(text: String): Long =
        LocalDateTime.parse(text).atZone(zone).toInstant().toEpochMilli()

    private val now = millis("2026-12-29T15:30:00")
    private val ts = millis("2026-12-25T14:30:00")

    @Test
    fun platformTextShownVerbatim() {
        assertEquals("周一", Formatters.chatTimeLabel("周一", ts, now, zone))
        assertEquals("12月25日 14:30", Formatters.chatTimeLabel("12月25日 14:30", ts, now, zone))
        assertEquals("昨天", Formatters.chatTimeLabel(" 昨天 ", ts, now, zone))
    }

    @Test
    fun noPlatformTextFallsBackToFormatted() {
        assertEquals("12月25日", Formatters.chatTimeLabel("", ts, now, zone))
        assertEquals("昨天", Formatters.chatTimeLabel("", millis("2026-12-28T09:00:00"), now, zone))
        assertEquals("09:15", Formatters.chatTimeLabel("", millis("2026-12-29T09:15:00"), now, zone))
    }

    @Test
    fun blankPlatformTextFallsBackToFormatted() {
        assertEquals("12月25日", Formatters.chatTimeLabel("   ", ts, now, zone))
        assertEquals("", Formatters.chatTimeLabel("", 0, now, zone))
    }
}
