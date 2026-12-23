package com.jobmate.app.core

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateRangeFilterTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun ts(date: String, time: String = "10:00") =
        LocalDateTime.parse("${date}T${time}:00").atZone(zone).toInstant().toEpochMilli()

    @Test
    fun todayOnlyMatchesSameLocalDay() {
        val now = ts("2026-12-23", "12:00")
        assertTrue(DateRangeFilter.matches(ts("2026-12-23", "00:05"), DateRangeFilter.TODAY, now, zone))
        assertFalse(DateRangeFilter.matches(ts("2026-12-22", "23:59"), DateRangeFilter.TODAY, now, zone))
    }

    @Test
    fun recentRangesRespectDayBoundaries() {
        val now = ts("2026-12-23", "12:00")
        assertTrue(DateRangeFilter.matches(ts("2026-12-17", "00:01"), DateRangeFilter.LAST_7_DAYS, now, zone))
        assertFalse(DateRangeFilter.matches(ts("2026-12-16", "23:59"), DateRangeFilter.LAST_7_DAYS, now, zone))
        assertTrue(DateRangeFilter.matches(ts("2026-11-24", "00:01"), DateRangeFilter.LAST_30_DAYS, now, zone))
        assertFalse(DateRangeFilter.matches(ts("2026-11-23", "23:59"), DateRangeFilter.LAST_30_DAYS, now, zone))
    }

    @Test
    fun allFilterAlwaysMatches() {
        val now = ts("2026-12-23")
        assertTrue(DateRangeFilter.matches(0L, DateRangeFilter.ALL, now, zone))
        assertFalse(DateRangeFilter.matches(0L, DateRangeFilter.TODAY, now, zone))
    }
}
