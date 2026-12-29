package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class VariableOrderTest {

    @Test
    fun applyOrderKeepsNewItemsAtEndAndIgnoresStale() {
        val items = listOf("城市", "年限", "技能")
        assertEquals(
            listOf("技能", "城市", "年限"),
            VariableOrder.applyOrder(items, listOf("技能", "已删除", "城市")) { it },
        )
        assertEquals(items, VariableOrder.applyOrder(items, emptyList()) { it })
    }

    @Test
    fun moveWithinListOnly() {
        val items = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), VariableOrder.move(items, 0, 2))
        assertEquals(listOf("d", "a", "b", "c"), VariableOrder.move(items, 3, 0))
        assertEquals(items, VariableOrder.move(items, 1, 1))
        assertEquals(items, VariableOrder.move(items, -1, 2))
        assertEquals(items, VariableOrder.move(items, 0, 9))
    }

    @Test
    fun targetIndexClampedToSameList() {
        // 行高 100px：拖 260px 约 3 行，落位限制在本列表范围内，不能跨类
        assertEquals(3, VariableOrder.targetIndex(0, 260f, 100f, 5))
        assertEquals(4, VariableOrder.targetIndex(0, 10_000f, 100f, 5))
        assertEquals(0, VariableOrder.targetIndex(2, -10_000f, 100f, 5))
        assertEquals(1, VariableOrder.targetIndex(1, 40f, 100f, 5))
    }
}
