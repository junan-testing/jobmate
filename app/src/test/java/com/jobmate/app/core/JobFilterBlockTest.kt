package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobFilterBlockTest {

    private fun task(excludeCompanies: String = "") = Task(
        accountId = 1,
        name = "测试任务",
        excludeCompanies = excludeCompanies,
    )

    @Test
    fun blockWordMatchesTitleCompanyAndTagsCaseInsensitive() {
        val words = listOf("汽车", "整机系统", "医疗")
        assertEquals("汽车", JobFilter.matchedBlockWord(JobCard("汽车电子测试工程师", "某某科技"), words))
        assertEquals("医疗", JobFilter.matchedBlockWord(JobCard("测试工程师", "医疗器械公司"), words))
        assertEquals("整机系统", JobFilter.matchedBlockWord(JobCard("测试工程师", "某某科技", tags = listOf("整机系统")), words))
        assertNull(JobFilter.matchedBlockWord(JobCard("软件测试工程师", "互联网公司"), words))
    }

    @Test
    fun blockWordMatchesDetailText() {
        val words = JobFilter.splitTermsRaw("汽车、医疗")
        assertEquals("医疗", JobFilter.matchedBlockWordInText("岗位职责：负责医疗设备软件测试", words))
        assertNull(JobFilter.matchedBlockWordInText("岗位职责：负责电商平台测试", words))
        assertNull(JobFilter.matchedBlockWordInText("", words))
        assertNull(JobFilter.matchedBlockWordInText("医疗", emptyList()))
    }

    @Test
    fun tagBlacklistMatchesCardTagsOnly() {
        val words = listOf("猎头", "外包")
        assertEquals("猎头", JobFilter.matchedTagBlacklist(JobCard("测试工程师", "某某科技", tags = listOf("猎头", "深圳")), words))
        assertEquals("外包", JobFilter.matchedTagBlacklist(JobCard("测试工程师", "某某科技", tags = listOf("外包驻场")), words))
        // 职位名含词但标签不含：标签黑名单不命中
        assertNull(JobFilter.matchedTagBlacklist(JobCard("外包测试工程师", "某某科技", tags = listOf("深圳")), words))
        assertNull(JobFilter.matchedTagBlacklist(JobCard("测试工程师", "某某科技"), words))
    }

    @Test
    fun acceptRejectsBlockedAndTagBlacklistedJobs() {
        val t = task()
        assertFalse(JobFilter.accept(JobCard("汽车测试", "某某科技"), t, listOf("汽车"), listOf("猎头")))
        assertFalse(JobFilter.accept(JobCard("软件测试", "某某科技", tags = listOf("猎头")), t, listOf("汽车"), listOf("猎头")))
        assertTrue(JobFilter.accept(JobCard("软件测试", "某某科技", tags = listOf("深圳")), t, listOf("汽车"), listOf("猎头")))
    }

    @Test
    fun excludeCompanyStillMatches() {
        val t = task(excludeCompanies = "某某人力")
        assertEquals("某某人力", JobFilter.matchedExcludeCompany(JobCard("测试工程师", "某某人力有限公司"), t))
        assertNull(JobFilter.matchedExcludeCompany(JobCard("测试工程师", "某某科技"), t))
    }

    @Test
    fun multiSelectToggleUnlimitedMutuallyExclusive() {
        // 选具体项可多选
        assertEquals("本科", toggleFilterValue("", "本科"))
        assertEquals("本科、硕士", toggleFilterValue("本科", "硕士"))
        // 再点已选项取消
        assertEquals("硕士", toggleFilterValue("本科、硕士", "本科"))
        // 「不限」与具体项互斥：选具体项自动取消「不限」
        assertEquals("本科", toggleFilterValue("不限", "本科"))
        // 选「不限」清空具体项
        assertEquals("不限", toggleFilterValue("本科、硕士", "不限"))
        assertEquals("不限", toggleFilterValue("", "不限"))
        // 再点「不限」取消
        assertEquals("", toggleFilterValue("不限", "不限"))
        // 旧数据「不限+具体项」并存：原样显示，下一次点选时互斥生效
        assertTrue(isFilterValueSelected("本科、不限", "本科"))
        assertTrue(isFilterValueSelected("本科、不限", "不限"))
        assertEquals("本科、硕士", toggleFilterValue("本科、不限", "硕士"))
        assertEquals("本科", toggleFilterValue("本科、不限", "不限"))
        // 旧单选数据兼容：单值视为一个已选项
        assertTrue(isFilterValueSelected("本科", "本科"))
        assertFalse(isFilterValueSelected("本科", "不限"))
        assertTrue(isFilterValueSelected("不限", "不限"))
        assertFalse(isFilterValueSelected("", "不限"))
        // 拼接/拆分往返
        assertEquals(listOf("本科", "硕士"), splitFilterValues(joinFilterValues(listOf("本科", "硕士"))))
    }

    @Test
    fun mergeGlobalTermsUnionsTaskValuesDeduped() {
        // 已有全局词在前，旧任务值依次并入，去重（不区分大小写）保留原文
        assertEquals(
            listOf("汽车", "医疗", "整机系统", "abc"),
            JobFilter.mergeGlobalTerms(
                existing = listOf("汽车"),
                raws = listOf("医疗，汽车", "整机系统\nabc", "ABC、医疗", "", "  "),
            ),
        )
        // 无已有全局、无任务值
        assertEquals(emptyList<String>(), JobFilter.mergeGlobalTerms(emptyList(), listOf("", "，")))
        // 仅任务值合并
        assertEquals(
            listOf("猎头", "外包"),
            JobFilter.mergeGlobalTerms(emptyList(), listOf("猎头,外包", "猎头")),
        )
    }

    @Test
    fun filterBlockListContainsMatch() {
        val words = listOf("汽车", "整机系统", "医疗器械")
        assertEquals(listOf("医疗器械"), JobFilter.filterBlockList(words, "医疗"))
        assertEquals(emptyList<String>(), JobFilter.filterBlockList(words, "金融"))
    }

    @Test
    fun filterBlockListCaseInsensitiveAndTrim() {
        val words = listOf("Golang", "Java外包", "猎头")
        assertEquals(listOf("Golang"), JobFilter.filterBlockList(words, " golang "))
        assertEquals(listOf("Java外包"), JobFilter.filterBlockList(words, "JAVA"))
    }

    @Test
    fun filterBlockListEmptyQueryReturnsAll() {
        val words = listOf("汽车", "医疗")
        assertEquals(words, JobFilter.filterBlockList(words, ""))
        assertEquals(words, JobFilter.filterBlockList(words, "   "))
        assertEquals(emptyList<String>(), JobFilter.filterBlockList(emptyList(), "汽车"))
    }
}
