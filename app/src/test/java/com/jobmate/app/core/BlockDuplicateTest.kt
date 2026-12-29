package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockDuplicateTest {

    @Test
    fun exactDuplicateIsFound() {
        assertEquals(
            "中软国际",
            BlockDuplicate.findExisting("中软国际", listOf("软通动力", "中软国际"), companyList = true),
        )
    }

    @Test
    fun wordDuplicateIgnoresCaseAndOuterSpaces() {
        assertEquals(
            "Abc科技",
            BlockDuplicate.findExisting("  ABC科技  ", listOf("医疗", "Abc科技")),
        )
    }

    @Test
    fun companyDuplicateIgnoresWhitespaceAndTruncationEllipsis() {
        assertEquals(
            "ABC 科技",
            BlockDuplicate.findExisting("abc   科技...", listOf("ABC 科技"), companyList = true),
        )
        assertEquals(
            "广州星火无限游戏科",
            BlockDuplicate.findExisting("广州星火无限游戏科…", listOf("广州星火无限游戏科"), companyList = true),
        )
    }

    @Test
    fun nonDuplicateIsAllowed() {
        assertNull(BlockDuplicate.findExisting("法本信息", listOf("中软国际", "软通动力"), companyList = true))
        assertNull(BlockDuplicate.findExisting("汽车", listOf("医疗", "整机系统")))
        assertNull(BlockDuplicate.findExisting("  ", listOf("医疗")))
    }

    @Test
    fun toastAndLogShowTheActualDuplicate() {
        assertEquals(
            "「中软国际」已在屏蔽公司中，未重复添加",
            BlockDuplicate.toast("屏蔽公司", "中软国际", "中软国际"),
        )
        assertEquals(
            "单个添加屏蔽公司：过滤已存在「中软国际」",
            BlockDuplicate.log("屏蔽公司", "中软国际", "中软国际"),
        )
        assertEquals(
            "「ABC科技」与岗位屏蔽词中的「abc科技」重复，未重复添加",
            BlockDuplicate.toast("岗位屏蔽词", " ABC科技 ", "abc科技"),
        )
        assertEquals(
            "单个添加标签黑名单：过滤重复「ABC」（已有「abc」）",
            BlockDuplicate.log("标签黑名单", "ABC", "abc"),
        )
    }

    @Test
    fun renameDuplicateOnlyMatchesAnotherExistingEntry() {
        val existing = listOf("中软国际", "软通动力", "ABC 科技")
        assertEquals(
            "软通动力",
            BlockDuplicate.findRenameDuplicate("软通动力", existing, "中软国际", companyList = true),
        )
        assertEquals(
            "ABC 科技",
            BlockDuplicate.findRenameDuplicate("abc   科技...", existing, "中软国际", companyList = true),
        )
        assertNull(
            BlockDuplicate.findRenameDuplicate("ABC   科技...", existing, "ABC 科技", companyList = true),
        )
        assertNull(
            BlockDuplicate.findRenameDuplicate("法本信息", existing, "中软国际", companyList = true),
        )
    }

    @Test
    fun mergeToastAndLogExplainOriginalRemoval() {
        assertEquals(
            "「软通动力」已存在，已合并，原「中软国际」已移除",
            BlockDuplicate.mergeToast("软通动力", "中软国际"),
        )
        assertEquals(
            "编辑屏蔽公司：改名重复，已合并「中软国际」到「软通动力」，原条目已移除",
            BlockDuplicate.mergeLog("屏蔽公司", "中软国际", "软通动力"),
        )
    }
}
