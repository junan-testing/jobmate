package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchBlockImportTest {

    @Test
    fun splitsByNewline() {
        val r = BatchBlockImport.parse("中软国际\n软通动力\n文思海辉", emptyList())
        assertEquals(listOf("中软国际", "软通动力", "文思海辉"), r.fresh)
        assertTrue(r.duplicates.isEmpty())
    }

    @Test
    fun splitsByMixedSeparators() {
        // 英文逗号、中文逗号、顿号、英文分号、中文分号、换行混合
        val r = BatchBlockImport.parse(
            "中软国际,软通动力，文思海辉、中电金信;博彦科技；法本信息\n微创软件\r\n京北方",
            emptyList(),
        )
        assertEquals(
            listOf("中软国际", "软通动力", "文思海辉", "中电金信", "博彦科技", "法本信息", "微创软件", "京北方"),
            r.fresh,
        )
        assertTrue(r.duplicates.isEmpty())
    }

    @Test
    fun trimsSpacesAndSkipsEmptyItems() {
        val r = BatchBlockImport.parse("  中软国际 ,\n\n， 软通动力  、 ; \n", emptyList())
        assertEquals(listOf("中软国际", "软通动力"), r.fresh)
        assertTrue(r.duplicates.isEmpty())
    }

    @Test
    fun filtersExistingCaseInsensitive() {
        val r = BatchBlockImport.parse("软通动力\nABC科技\nabc科技", listOf("软通动力", "Abc科技"))
        assertEquals(emptyList<String>(), r.fresh)
        assertEquals(listOf("软通动力", "ABC科技"), r.duplicates)
    }

    @Test
    fun companyBatchUsesSameDuplicateKeyAsSingleAdd() {
        val r = BatchBlockImport.parse(
            "abc   科技...\n法本信息",
            listOf("ABC 科技"),
            companyList = true,
        )
        assertEquals(listOf("法本信息"), r.fresh)
        assertEquals(listOf("abc   科技..."), r.duplicates)
    }

    @Test
    fun filtersDuplicatesWithinBatch() {
        val r = BatchBlockImport.parse("中软国际，中软国际\n软通动力\n中软国际", emptyList())
        assertEquals(listOf("中软国际", "软通动力"), r.fresh)
        assertEquals(listOf("中软国际"), r.duplicates)
    }

    @Test
    fun allDuplicatesYieldsNoFresh() {
        val existing = listOf("中软国际", "软通动力")
        val r = BatchBlockImport.parse("软通动力\n中软国际", existing)
        assertTrue(r.fresh.isEmpty())
        assertEquals(listOf("软通动力", "中软国际"), r.duplicates)
    }

    @Test
    fun emptyInputYieldsEmpty() {
        val r = BatchBlockImport.parse("  \n，、;； ", listOf("中软国际"))
        assertTrue(r.fresh.isEmpty())
        assertTrue(r.duplicates.isEmpty())
    }

    @Test
    fun leoOutsourcingListParses34() {
        val input = """
            中软国际
            软通动力
            文思海辉
            中电金信
            博彦科技
            法本信息
            微创软件
            京北方
            信必优
            佰钧成
            科南融创
            凌志软件
            润和软件
            诚迈科技
            亚信科技
            中兴软创
            高伟达
            中科软
            埃森哲
            凯捷
            博朗软件
            网新新思
            浙大网新
            外企德科
            科锐国际
            科锐尔
            万宝盛华
            任仕达
            嘉驰国际
            仕邦人力
            川豪人力资源
            智通人力资源
            云举人力资源
            天启企业管理
        """.trimIndent()
        val r = BatchBlockImport.parse(input, emptyList())
        assertEquals(34, r.fresh.size)
        assertEquals("中软国际", r.fresh.first())
        assertEquals("天启企业管理", r.fresh.last())
        assertTrue(r.duplicates.isEmpty())
    }
}
