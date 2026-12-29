package com.jobmate.app.core

/**
 * 会话同步合并时日期字段的决策（纯函数，便于单测）。
 *
 * 规则：本次读到平台时间才更新日期；没读到（timeText 为空或解析不出）时，
 * 已有会话保留已存日期与日期原文，不用同步时刻覆盖。日期原文同理：
 * 本次有原文才更新，没读到保留已有原文。
 */
object SyncMergePolicy {

    data class Decision(val lastMessageAt: Long, val platformTimeText: String, val useIncomingTs: Boolean)

    fun decide(
        existingTs: Long,
        existingTimeText: String,
        incomingTs: Long,
        incomingTimeText: String,
        tsIsPlatformTime: Boolean,
    ): Decision {
        val useIncoming = tsIsPlatformTime || existingTs <= 0L
        return Decision(
            lastMessageAt = if (useIncoming) incomingTs else existingTs,
            platformTimeText = incomingTimeText.trim().ifEmpty { existingTimeText },
            useIncomingTs = useIncoming,
        )
    }
}
