package com.jobmate.app.core

/** 话术变量排序：同类内拖拽换位与按保存顺序排列。纯逻辑，可单测。 */
object VariableOrder {

    /**
     * 按保存的顺序排列现有条目：顺序里有的按其位置排，
     * 顺序里没有的（新建变量）按原相对顺序排在后面；顺序里的失效项忽略。
     */
    fun <T> applyOrder(items: List<T>, order: List<String>, key: (T) -> String): List<T> {
        if (order.isEmpty()) return items
        val rank = order.withIndex().associate { (index, name) -> name to index }
        return items.sortedBy { rank[key(it)] ?: Int.MAX_VALUE }
    }

    /** 把 from 位置的条目移到 to 位置，返回新列表；下标越界或相同则原样返回。 */
    fun <T> move(items: List<T>, from: Int, to: Int): List<T> {
        if (from !in items.indices || to !in items.indices || from == to) return items
        val next = items.toMutableList()
        val item = next.removeAt(from)
        next.add(to, item)
        return next
    }

    /**
     * 拖拽落位下标：拖动偏移换算为目标位置，限制在同类列表范围内（不能跨类）。
     * itemHeightPx 为单行高度，offsetPx 为相对起始位置的纵向偏移。
     */
    fun targetIndex(from: Int, offsetPx: Float, itemHeightPx: Float, size: Int): Int {
        if (size <= 0 || itemHeightPx <= 0f) return from
        val steps = kotlin.math.round(offsetPx / itemHeightPx).toInt()
        return (from + steps).coerceIn(0, size - 1)
    }
}
