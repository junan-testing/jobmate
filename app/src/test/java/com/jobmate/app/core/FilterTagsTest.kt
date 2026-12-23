package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class FilterTagsTest {
    @Test
    fun splitsChineseAndEnglishCommasAndOtherSeparators() {
        assertEquals(
            listOf("test1", "test2", "test3"),
            splitFilterTags("test1，test2,test3"),
        )
        assertEquals(
            listOf("白盒测试", "自动化测试", "功能测试"),
            splitFilterTags("白盒测试、自动化测试；功能测试"),
        )
    }

    @Test
    fun trimsAndRemovesEmptyAndDuplicateTags() {
        assertEquals(
            listOf("测试", "自动化"),
            splitFilterTags(" 测试 ，， 自动化\n测试 "),
        )
        assertEquals(emptyList<String>(), splitFilterTags("， , 不限"))
    }
}
