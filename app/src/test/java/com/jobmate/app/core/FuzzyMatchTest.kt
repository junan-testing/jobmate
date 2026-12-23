package com.jobmate.app.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyMatchTest {
    @Test
    fun matchesFragmentsAcrossWhitespaceAndCase() {
        val text = "BOSS直聘 检测登录 失败"
        assertTrue(fuzzyMatchQuery(text, "登录 失败"))
        assertTrue(fuzzyMatchQuery(text, "boss直聘"))
        assertTrue(fuzzyMatchQuery("abcdef", "bcd"))
        assertTrue(fuzzyMatchQuery("张 三 丰", "张三丰"))
    }

    @Test
    fun requiresEveryTokenAndHandlesBlankQuery() {
        assertFalse(fuzzyMatchQuery("同步消息完成", "登录 失败"))
        assertTrue(fuzzyMatchQuery("任意内容", "  "))
    }
}
