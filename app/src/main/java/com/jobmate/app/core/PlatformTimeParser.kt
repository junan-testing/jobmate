package com.jobmate.app.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * 解析 BOSS直聘 / 智联招聘会话列表上的时间文本，换算为时间戳（毫秒）。
 * 平台常见格式：刚刚、N分钟前、N小时前、N天前、HH:mm（今天）、
 * 昨天/前天（可带 HH:mm）、周X/星期X（可带 HH:mm）、M月d日（可带 HH:mm）、
 * yyyy-MM-dd / yyyy/MM/dd / yyyy年M月d日。
 * 无具体时刻的日期取当天 00:00；解析不了返回 null，调用方保留原有行为。
 * 时区固定 Asia/Shanghai（平台面向国内用户）。
 */
object PlatformTimeParser {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")

    private val relativeRegex = Regex("^(\\d+)\\s*(秒|分钟|小时|天)前$")
    private val clockRegex = Regex("^(上午|下午|晚上|凌晨)?\\s*(\\d{1,2}):(\\d{2})$")
    private val weekdayRegex = Regex("^(?:星期|周)([一二三四五六日天])(?:\\s+(\\d{1,2}):(\\d{2}))?$")
    private val monthDayRegex = Regex("^(\\d{1,2})月(\\d{1,2})日(?:\\s+(\\d{1,2}):(\\d{2}))?$")
    private val fullDateRegex = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})(?:\\s+(\\d{1,2}):(\\d{2}))?$")
    private val fullDateCnRegex = Regex("^(\\d{4})年(\\d{1,2})月(\\d{1,2})日(?:\\s+(\\d{1,2}):(\\d{2}))?$")
    private val shortDateRegex = Regex("^(\\d{1,2})[-/](\\d{1,2})(?:\\s+(\\d{1,2}):(\\d{2}))?$")

    fun parse(text: String, nowMillis: Long): Long? {
        val s = text.trim().replace(Regex("\\s+"), " ")
        if (s.isEmpty()) return null
        val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zone)
        val today = now.toLocalDate()

        fun at(date: LocalDate, hour: Int?, minute: Int?): Long {
            val time = if (hour != null && minute != null) LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)) else LocalTime.MIDNIGHT
            return LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
        }

        if (s == "刚刚") return nowMillis

        relativeRegex.matchEntire(s)?.let { m ->
            val n = m.groupValues[1].toLongOrNull() ?: return null
            val deltaMs = when (m.groupValues[2]) {
                "秒" -> n * 1_000
                "分钟" -> n * 60_000
                "小时" -> n * 3_600_000
                else -> n * 86_400_000
            }
            return nowMillis - deltaMs
        }

        // 今天的时刻，如 15:30 / 下午3:30
        clockRegex.matchEntire(s)?.let { m ->
            var hour = m.groupValues[2].toInt()
            val minute = m.groupValues[3].toInt()
            when (m.groupValues[1]) {
                "下午", "晚上" -> if (hour < 12) hour += 12
                "上午", "凌晨" -> if (hour == 12) hour = 0
            }
            if (hour > 23 || minute > 59) return null
            val ts = at(today, hour, minute)
            // 平台显示的今天时刻不应在未来；明显超前按昨天处理，避免把日期写到未来
            return if (ts > nowMillis + 5 * 60_000) at(today.minusDays(1), hour, minute) else minOf(ts, nowMillis)
        }

        if (s == "昨天" || s.startsWith("昨天 ")) {
            val hm = parseClockSuffix(s.removePrefix("昨天").trim())
            return at(today.minusDays(1), hm?.first, hm?.second)
        }
        if (s == "前天" || s.startsWith("前天 ")) {
            val hm = parseClockSuffix(s.removePrefix("前天").trim())
            return at(today.minusDays(2), hm?.first, hm?.second)
        }

        weekdayRegex.matchEntire(s)?.let { m ->
            val target = when (m.groupValues[1]) {
                "一" -> DayOfWeek.MONDAY
                "二" -> DayOfWeek.TUESDAY
                "三" -> DayOfWeek.WEDNESDAY
                "四" -> DayOfWeek.THURSDAY
                "五" -> DayOfWeek.FRIDAY
                "六" -> DayOfWeek.SATURDAY
                else -> DayOfWeek.SUNDAY
            }
            // 平台对今天只显示时刻，显示星期说明是本周内更早或上周同一天：取严格早于今天的最近该星期
            var diff = (today.dayOfWeek.value - target.value + 7) % 7
            if (diff == 0) diff = 7
            val hour = m.groupValues[2].toIntOrNull()
            val minute = m.groupValues[3].toIntOrNull()
            return at(today.minusDays(diff.toLong()), hour, minute)
        }

        monthDayRegex.matchEntire(s)?.let { m ->
            val month = m.groupValues[1].toInt()
            val day = m.groupValues[2].toInt()
            val hour = m.groupValues[3].toIntOrNull()
            val minute = m.groupValues[4].toIntOrNull()
            return monthDay(today, month, day, hour, minute, nowMillis)
        }

        fullDateRegex.matchEntire(s)?.let { m ->
            return fullDate(m, ::at)
        }
        fullDateCnRegex.matchEntire(s)?.let { m ->
            return fullDate(m, ::at)
        }

        shortDateRegex.matchEntire(s)?.let { m ->
            val month = m.groupValues[1].toInt()
            val day = m.groupValues[2].toInt()
            val hour = m.groupValues[3].toIntOrNull()
            val minute = m.groupValues[4].toIntOrNull()
            return monthDay(today, month, day, hour, minute, nowMillis)
        }

        return null
    }

    private fun parseClockSuffix(s: String): Pair<Int, Int>? {
        if (s.isEmpty()) return null
        val m = clockRegex.matchEntire(s) ?: return null
        var hour = m.groupValues[2].toInt()
        val minute = m.groupValues[3].toInt()
        when (m.groupValues[1]) {
            "下午", "晚上" -> if (hour < 12) hour += 12
            "上午", "凌晨" -> if (hour == 12) hour = 0
        }
        if (hour > 23 || minute > 59) return null
        return hour to minute
    }

    private fun monthDay(
        today: LocalDate,
        month: Int,
        day: Int,
        hour: Int?,
        minute: Int?,
        nowMillis: Long,
    ): Long? {
        if (month !in 1..12 || day !in 1..31) return null
        val date = runCatching { LocalDate.of(today.year, month, day) }.getOrNull() ?: return null
        val time = if (hour != null && minute != null) LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)) else LocalTime.MIDNIGHT
        var ts = LocalDateTime.of(date, time).atZone(zone).toInstant().toEpochMilli()
        // 显示的月日不应在未来：超前说明是去年的日期
        if (ts > nowMillis + 5 * 60_000) {
            ts = LocalDateTime.of(date.minusYears(1), time).atZone(zone).toInstant().toEpochMilli()
        }
        return ts
    }

    private fun fullDate(m: MatchResult, at: (LocalDate, Int?, Int?) -> Long): Long? {
        val year = m.groupValues[1].toInt()
        val month = m.groupValues[2].toInt()
        val day = m.groupValues[3].toInt()
        val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null
        return at(date, m.groupValues[4].toIntOrNull(), m.groupValues[5].toIntOrNull())
    }
}
