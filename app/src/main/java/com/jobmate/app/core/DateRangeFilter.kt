package com.jobmate.app.core

import java.time.Instant
import java.time.ZoneId

/** 日期快捷筛选：0 不限 / 1 今日 / 2 近7天 / 3 近30天。 */
object DateRangeFilter {
    const val ALL = 0
    const val TODAY = 1
    const val LAST_7_DAYS = 2
    const val LAST_30_DAYS = 3

    val labels = listOf("不限", "今日", "近7天", "近30天")

    fun matches(timestamp: Long, filter: Int, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (filter == ALL) return true
        if (timestamp <= 0L) return false
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val earliest = when (filter) {
            TODAY -> today
            LAST_7_DAYS -> today.minusDays(6)
            LAST_30_DAYS -> today.minusDays(29)
            else -> return true
        }
        return !date.isBefore(earliest) && !date.isAfter(today)
    }
}
