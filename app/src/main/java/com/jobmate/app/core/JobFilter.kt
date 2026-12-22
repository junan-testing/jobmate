package com.jobmate.app.core

/** 排除词 / 黑名单公司过滤。关键词搜索本身由平台搜索页完成。 */
object JobFilter {

    fun splitTerms(raw: String): List<String> =
        raw.split('\n', ',', '，', ';', '；', '|')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

    private fun haystack(job: JobCard): String =
        (job.title + " " + job.company + " " + job.tags.joinToString(" ")).lowercase()

    fun isExcluded(job: JobCard, task: Task): Boolean {
        val text = haystack(job)
        if (splitTerms(task.excludeKeywords).any { it in text }) return true
        val company = job.company.lowercase()
        if (splitTerms(task.excludeCompanies).any { it.isNotEmpty() && it in company }) return true
        return false
    }

    fun matchesKeyword(job: JobCard, keyword: String): Boolean {
        val kw = keyword.trim().lowercase()
        if (kw.isEmpty()) return true
        return kw in haystack(job)
    }

    /**
     * 平台按关键词搜索后返回的职位可能包含相关推荐，默认接受；
     * 仅在命中的是「排除词/黑名单公司」时跳过。
     */
    fun accept(job: JobCard, task: Task): Boolean = !isExcluded(job, task)
}
