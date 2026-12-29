package com.jobmate.app.core

import com.jobmate.app.automation.zhaopin.ZhaopinJobNode
import com.jobmate.app.automation.zhaopin.parseZhaopinJobCards
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZhaopinJobParserTest {
    @Test
    fun parsesMergedSalaryCompanyAndSeparateTitle() {
        val nodes = listOf(
            ZhaopinJobNode("9000-13000元 · 软通动力信息技术(集团) · 已上市 · 10000人以上 · 许女士 · · 招聘经理 …", null, 100),
            ZhaopinJobNode("pc测试工程师", "com.zhaopin.social:id/tv_position_name", 140),
            ZhaopinJobNode("本科 · 5-10年 · 系统测试 · JIRA · 软件/IT服务", null, 180),
        )
        val cards = parseZhaopinJobCards(nodes)
        assertEquals(1, cards.size)
        assertEquals("pc测试工程师", cards[0].title)
        assertEquals("软通动力信息技术(集团)", cards[0].company)
        assertEquals("9000-13000元", cards[0].salary)
        // 标签只取标签行小标签，HR/融资/规模不进 tags
        assertEquals(listOf("本科", "5-10年", "系统测试", "JIRA", "软件/IT服务"), cards[0].tags)
        assertFalse(cards[0].tags.any { it.contains("许女士") || it.contains("已上市") || it.contains("10000人") })
    }

    @Test
    fun parsesMergedTitleSalaryCompany() {
        val nodes = listOf(
            ZhaopinJobNode("高级测试工程师 · 9000-11000元 · 上海微创软件 · 10000人以上 · 邢女士 · · HR · 今日…", null, 300),
            ZhaopinJobNode("大专 · 1-3年 · 功能测试 · 自动化测试", null, 340),
        )
        val cards = parseZhaopinJobCards(nodes)
        assertEquals(1, cards.size)
        assertEquals("高级测试工程师", cards[0].title)
        assertEquals("上海微创软件", cards[0].company)
        assertEquals("9000-11000元", cards[0].salary)
        assertEquals(listOf("大专", "1-3年", "功能测试", "自动化测试"), cards[0].tags)
    }
}
