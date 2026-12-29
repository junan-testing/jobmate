package com.jobmate.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {

    private val hm = DateTimeFormatter.ofPattern("HH:mm")
    private val mdhm = DateTimeFormatter.ofPattern("MM-dd HH:mm")
    private val ymd = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    fun chatTime(ts: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
        if (ts <= 0) return ""
        val d = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val time = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime().format(hm)
        return when {
            d == today -> time
            d == today.minusDays(1) -> "昨天"
            d.year == today.year -> "${d.monthValue}月${d.dayOfMonth}日"
            else -> ymd.format(d)
        }
    }

    /** 消息列表日期：有平台显示原文就原样显示，没有才按时间戳格式化。 */
    fun chatTimeLabel(platformTimeText: String, ts: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
        val text = platformTimeText.trim()
        return if (text.isNotEmpty()) text else chatTime(ts, now, zone)
    }

    fun dateTime(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        if (ts <= 0) return ""
        return mdhm.format(Instant.ofEpochMilli(ts).atZone(zone))
    }

    fun logTime(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(ts).atZone(zone).toLocalTime()
        return String.format(Locale.ROOT, "%02d:%02d:%02d", t.hour, t.minute, t.second)
    }

    fun minutesToHHmm(minutes: Int): String {
        val m = minutes.coerceIn(0, 24 * 60)
        return String.format(Locale.ROOT, "%02d:%02d", m / 60, m % 60)
    }

    /** 解析 "HH:mm"（允许 H:mm，24:00 表示到当天结束）；非法返回 null。 */
    fun parseHHmm(text: String): Int? {
        val m = Regex("^\\s*(\\d{1,2})\\s*[:：]\\s*(\\d{1,2})\\s*$").matchEntire(text) ?: return null
        val h = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: return null
        val total = h * 60 + min
        if (h !in 0..24 || min !in 0..59) return null
        if (h == 24 && min != 0) return null
        return total.coerceAtMost(24 * 60)
    }
}
