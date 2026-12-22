package com.jobmate.app.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompanyKeywordTest {
    @Test
    fun blacklistKeywordMatchesCompanyPart() {
        assertTrue(companyMatchesKeyword("软通", "软通动力信息技术(集团)"))
        assertTrue(companyMatchesKeyword("信息技术", "软通动力信息技术(集团)"))
        assertTrue(companyMatchesKeyword("深圳市汇智", "深圳市汇智数科科技"))
        assertTrue(companyMatchesKeyword("东岸田园景...", "深圳市东岸田园景观设计工程"))
        assertFalse(companyMatchesKeyword("华为", "软通动力信息技术(集团)"))
        assertFalse(companyMatchesKeyword("", "软通动力信息技术(集团)"))
    }
}
