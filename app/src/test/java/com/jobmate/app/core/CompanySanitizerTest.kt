package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class CompanySanitizerTest {
    @Test
    fun rejectsSalaryAndChatPreviewAsCompany() {
        assertEquals("", sanitizeCompanyName("15-25k"))
        assertEquals("", sanitizeCompanyName("我发送的简历附件"))
        assertEquals("", sanitizeCompanyName("您好，我有4年软件测试经验"))
        assertEquals("", sanitizeCompanyName("15薪 · 12月8日发布"))
        assertEquals("", sanitizeCompanyName("公司信息未同步"))
    }

    @Test
    fun keepsValidCompanyNames() {
        assertEquals("瓦石能源", sanitizeCompanyName("瓦石能源"))
        assertEquals("Oceanpayment", sanitizeCompanyName("Oceanpayment"))
        assertEquals("广州星火无限游戏科技", sanitizeCompanyName("广州星火无限游戏科技 "))
        assertEquals("禾苗通信", sanitizeCompanyName(" 禾苗通信 "))
    }
}
