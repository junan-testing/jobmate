package com.jobmate.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

object LoopMath {

    /** 在 [minMs, maxMs] 内取随机间隔；上下限写反或相等时安全回落。 */
    fun nextDelay(minMs: Long, maxMs: Long, random: Random = Random.Default): Long {
        val lo = minMs.coerceAtLeast(0)
        val hi = maxMs.coerceAtLeast(0)
        if (hi <= lo) return lo
        if (hi == Long.MAX_VALUE) return lo
        return random.nextLong(lo, hi + 1)
    }

    fun todayStart(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()

    fun clampTaskCounts(maxTotal: Int, dailyCap: Int, executed: Int, appliedToday: Int): Int {
        val totalLeft = (maxTotal - executed).coerceAtLeast(0)
        val dayLeft = (dailyCap - appliedToday).coerceAtLeast(0)
        return minOf(totalLeft, dayLeft)
    }

    fun parseLines(raw: String): List<String> =
        raw.split('\n', ',', '，', ';', '；')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
}
