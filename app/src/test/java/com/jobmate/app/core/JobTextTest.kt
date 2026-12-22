package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JobTextTest {
    @Test
    fun removesUnrenderableCharactersFromJobInfo() {
        assertEquals("软件测试工程师", sanitizeJobText("软件测试工程师 \uFFFC"))
        assertEquals("测试工程师", sanitizeJobText("测试工程师😀"))
        assertEquals("公司A", sanitizeJobText("公司\u0000A"))
        assertEquals("10-15K·13薪", sanitizeJobText("10-15K·13薪"))
    }

    @Test
    fun conversationParserKeepsSalaryRange() {
        val rows = listOf(
            listOf("潘秋韦", "软通动力信息技术(集团) | 软件测试", "9000-12000元", "感谢关注", "11:22"),
        )
        val conv = ConversationListParser.parseRows(rows).single()
        assertEquals("9000-12000元", conv.salary)
        assertEquals("软通动力信息技术(集团)", conv.company)
        assertEquals("软件测试", conv.jobTitle)
    }

    @Test
    fun conversationSalaryKeepsExtraSalaryCount() {
        val rows = listOf(
            listOf("李女士", "某某科技有限公司 | 测试工程师", "10-15K", "13薪", "你好", "10:20"),
        )
        val conv = ConversationListParser.parseRows(rows).single()
        assertTrue(conv.salary.contains("10-15K"))
        assertTrue(conv.salary.contains("13薪"))
    }

    @Test
    fun detectsZhaopinMetaAsInvalidCompany() {
        assertTrue(looksLikeZhaopinMetaInfo("15薪 · 12月8日发布"))
        assertTrue(looksLikeZhaopinMetaInfo("工作地点：光明区 · 凤凰"))
        assertTrue(looksLikeZhaopinMetaInfo("16-24K · 13薪"))
        assertFalse(looksLikeZhaopinMetaInfo("软通动力信息技术(集团)"))
    }

    @Test
    fun conversationParserPrefersCompanyJobLineOverMetaLine() {
        val rows = listOf(
            listOf("唐女士", "15薪 · 12月8日发布", "软通动力信息技术(集团) | 软件测试", "9000-12000元", "暂无消息", "17:19"),
        )
        val conv = ConversationListParser.parseRows(rows).single()
        assertEquals("软通动力信息技术(集团)", conv.company)
        assertEquals("软件测试", conv.jobTitle)
    }
}
