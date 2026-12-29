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

    /** 本轮还可投递的份数：只看任务自己的投递上限与已执行数，不受账号今日投递记录影响。 */
    fun remainingDeliveries(deliveryCap: Int, executed: Int): Int =
        (deliveryCap - executed).coerceAtLeast(0)

    /**
     * 旧版本任务同时存有总投递数与每日上限两列，合并为任务投递上限时取两者较小值，
     * 避免合并后一轮投递量超过用户原先预期。任一列为非正数（异常数据）时忽略该列。
     */
    fun mergeLegacyDeliveryCap(maxTotal: Int, dailyCap: Int): Int =
        listOf(maxTotal, dailyCap).filter { it > 0 }.minOrNull() ?: 30

    fun parseLines(raw: String): List<String> =
        raw.split('\n', ',', '，', ';', '；')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
}
