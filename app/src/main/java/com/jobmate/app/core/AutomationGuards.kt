package com.jobmate.app.core

/**
 * 自动化流程的纯判定逻辑（可单元测试）：
 * 筛选面板滚动边界、搜索词输入回读校验、投递连续失败处置。
 */
object AutomationGuards {

    /** 页面签名：文本集合排序拼接。滑动前后签名不变即判定已到顶/到底。 */
    fun pageSignature(texts: List<String>): String =
        texts.map { it.trim() }.filter { it.isNotEmpty() }.distinct().sorted().joinToString("\n")

    /** 滑动后页面无变化 → 已到边界，应停止继续滑动。 */
    fun reachedScrollBoundary(before: String, after: String): Boolean =
        before.isNotEmpty() && before == after

    /** 搜索框回读文本是否已包含关键词（容忍平台自动补全/截断：互为包含即算已填入）。 */
    fun searchInputMatches(readback: String, keyword: String): Boolean {
        val r = readback.trim()
        val k = keyword.trim()
        if (r.isEmpty() || k.isEmpty()) return false
        return r == k || r.contains(k) || k.contains(r)
    }

    enum class SearchStep { SKIP_BLANK_KEYWORD, RETRY_INPUT, SUBMIT }

    /**
     * 继续投递搜索分支判定（BUG-036 确定性验证）：
     * 关键词为空必然不输入；回读未填入必须当前页重试；回读确认才提交。
     */
    fun searchStep(keyword: String, readback: String): SearchStep = when {
        keyword.isBlank() -> SearchStep.SKIP_BLANK_KEYWORD
        searchInputMatches(readback, keyword) -> SearchStep.SUBMIT
        else -> SearchStep.RETRY_INPUT
    }

    enum class FailureAction { CONTINUE, RECOVER, TERMINATE }

    /**
     * 单岗位失败处置：先跳过继续；连续失败或页面类问题先恢复页面；
     * 恢复次数用尽仍连续失败才终止（终止必须带明确原因）。
     */
    fun failureAction(
        consecutiveFailures: Int,
        pageIssue: Boolean,
        recoveriesUsed: Int,
        maxRecoveries: Int = 3,
    ): FailureAction = when {
        consecutiveFailures >= 3 && recoveriesUsed >= maxRecoveries -> FailureAction.TERMINATE
        (pageIssue || consecutiveFailures >= 2) && recoveriesUsed < maxRecoveries -> FailureAction.RECOVER
        consecutiveFailures >= 3 -> FailureAction.RECOVER
        else -> FailureAction.CONTINUE
    }
}
