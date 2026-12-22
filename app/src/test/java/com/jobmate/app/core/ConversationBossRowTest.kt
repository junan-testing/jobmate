package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationBossRowTest {

    @Test
    fun parsesSeparatedBossFields() {
        val rows = listOf(
            listOf("朱女士", "Oceanpayment | 测试工程师", "12-15K", "[已读]", "您好，我有4年软件测试经验，负责过Web/APP多端测试", "星期日"),
            listOf("张女士", "北京软通动力云计... | 自动化测试", "9-14K", "[新招呼]", "你好，我看了你的简历，与我们的岗位要求非常匹配～希望可以进一步聊聊", "昨天 10:07"),
            listOf("10-14K", "铁威马 | 自动化测试", "杨先生", "昨天 10:07", "好的，感谢[抱拳]", "[已读]"),
            listOf("seeed 发布了新职位", "72位Boss新发布", "06:36"),
        )
        val list = ConversationListParser.parseBossFieldRows(rows)
        assertEquals(3, list.size)

        val first = list.first { it.hrName == "朱女士" }
        assertEquals("Oceanpayment", first.company)
        assertEquals("测试工程师", first.jobTitle)
        assertTrue(first.previewIsOurs)
        assertTrue(first.preview.startsWith("您好"))

        val second = list.first { it.hrName == "张女士" }
        assertFalse(second.previewIsOurs)
        assertTrue(second.preview.contains("非常匹配"))

        val third = list.first { it.hrName == "杨先生" }
        assertEquals("铁威马", third.company)
        assertEquals("好的，感谢[抱拳]", third.preview)
        assertTrue(third.previewIsOurs)
    }
    @Test
    fun keepsDraftRowsSoTheirCompaniesCanBeRecorded() {
        assertTrue(isDraftPreview("[草稿] 您好，我有4年软件测试经验"))
        assertTrue(isDraftPreview("【草稿】您好"))
        assertFalse(isDraftPreview("您好，我有4年软件测试经验"))

        val rows = listOf(
            listOf("詹女士", "派亚派 | 软件测试", "10-15K", "[草稿] 您好，我有4年软件测试经验", "08:51"),
            listOf("蔡先生", "广州星火无限游戏科... | 软件测试", "12-20K", "[草稿] 您好，我有4年软件测试经验", "08:50"),
            listOf("刘女士", "腾讯云 | 测试工程师", "10-13K", "[送达] 您好，我有4年软件测试经验", "08:48"),
        )
        val list = ConversationListParser.parseRows(rows)
        assertEquals(3, list.size)

        val draft1 = list.first { it.hrName == "詹女士" }
        assertTrue(isDraftPreview(draft1.preview))
        assertEquals("派亚派", draft1.company)
        val draft2 = list.first { it.hrName == "蔡先生" }
        assertTrue(isDraftPreview(draft2.preview))
        assertEquals("广州星火无限游戏科...", draft2.company)

        val sent = list.first { it.hrName == "刘女士" }
        assertFalse(isDraftPreview(sent.preview))
        assertTrue(sent.previewIsOurs)
        assertTrue(sent.preview.startsWith("您好"))
    }
}
