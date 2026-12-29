package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationGuardsTest {

    @Test
    fun `滑动后签名不变判定到边界`() {
        val before = AutomationGuards.pageSignature(listOf("经验", "3-5年", "学历"))
        val same = AutomationGuards.pageSignature(listOf("学历", "经验", "3-5年"))
        val changed = AutomationGuards.pageSignature(listOf("经验", "5-10年", "学历"))
        assertTrue(AutomationGuards.reachedScrollBoundary(before, same))
        assertFalse(AutomationGuards.reachedScrollBoundary(before, changed))
        assertFalse(AutomationGuards.reachedScrollBoundary("", ""))
    }

    @Test
    fun `搜索输入回读校验`() {
        assertTrue(AutomationGuards.searchInputMatches("软件测试工程师", "软件测试工程师"))
        assertTrue(AutomationGuards.searchInputMatches("软件测试工程师 ", "软件测试"))
        assertFalse(AutomationGuards.searchInputMatches("", "软件测试"))
        assertFalse(AutomationGuards.searchInputMatches("请输入职位", "软件测试"))
    }

    @Test
    fun `继续投递搜索分支判定`() {
        // 关键词为空：必然不输入（条件触发，非竞态）
        assertEquals(
            AutomationGuards.SearchStep.SKIP_BLANK_KEYWORD,
            AutomationGuards.searchStep("", ""),
        )
        // 有关键词但回读为空：旧逻辑无校验直接提交/抛错重走；新逻辑当前页重试
        assertEquals(
            AutomationGuards.SearchStep.RETRY_INPUT,
            AutomationGuards.searchStep("软件测试", ""),
        )
        assertEquals(
            AutomationGuards.SearchStep.SUBMIT,
            AutomationGuards.searchStep("软件测试", "软件测试"),
        )
    }

    @Test
    fun `连续失败先恢复恢复用尽才终止`() {
        assertEquals(
            AutomationGuards.FailureAction.CONTINUE,
            AutomationGuards.failureAction(1, pageIssue = false, recoveriesUsed = 0),
        )
        assertEquals(
            AutomationGuards.FailureAction.RECOVER,
            AutomationGuards.failureAction(1, pageIssue = true, recoveriesUsed = 0),
        )
        assertEquals(
            AutomationGuards.FailureAction.RECOVER,
            AutomationGuards.failureAction(3, pageIssue = false, recoveriesUsed = 1),
        )
        assertEquals(
            AutomationGuards.FailureAction.TERMINATE,
            AutomationGuards.failureAction(3, pageIssue = false, recoveriesUsed = 3),
        )
    }
}
