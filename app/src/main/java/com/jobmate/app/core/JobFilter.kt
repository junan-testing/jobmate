package com.jobmate.app.core

/** 岗位屏蔽词 / 排除公司 / 标签黑名单过滤。关键词搜索本身由平台搜索页完成。 */
object JobFilter {

    fun splitTerms(raw: String): List<String> =
        splitTermsRaw(raw).map { it.lowercase() }.distinct()

    /** 拆分并保留用户输入原文（提示文案里展示命中词用）。 */
    fun splitTermsRaw(raw: String): List<String> =
        raw.split('\n', ',', '，', '、', ';', '；', '|')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    private fun haystack(job: JobCard): String =
        (job.title + " " + job.company + " " + job.tags.joinToString(" ")).lowercase()

    /** 列表阶段命中的岗位屏蔽词（全局共用；职位名/公司/标签包含匹配，不区分大小写），未命中返回 null。 */
    fun matchedBlockWord(job: JobCard, blockWords: List<String>): String? {
        val text = haystack(job)
        return blockWords.firstOrNull { it.isNotBlank() && it.lowercase() in text }
    }

    /**
     * 全局名单合并（旧任务值迁入全局用）：已有全局词在前，各任务原始串拆分后依次并入，
     * 不区分大小写去重并保留首次出现的原文。
     */
    fun mergeGlobalTerms(existing: List<String>, raws: List<String>): List<String> {
        val merged = LinkedHashMap<String, String>()
        existing.forEach { term ->
            val t = term.trim()
            if (t.isNotEmpty()) merged.putIfAbsent(t.lowercase(), t)
        }
        raws.forEach { raw ->
            splitTermsRaw(raw).forEach { term -> merged.putIfAbsent(term.lowercase(), term) }
        }
        return merged.values.toList()
    }

    /** 职位详情文本命中的岗位屏蔽词，未命中返回 null。 */
    fun matchedBlockWordInText(text: String, blockWords: List<String>): String? {
        if (text.isBlank() || blockWords.isEmpty()) return null
        val hay = text.lowercase()
        return blockWords.firstOrNull { it.isNotBlank() && it.lowercase() in hay }
    }

    /** 命中的标签黑名单词（全局共用；任一卡片标签包含该词，不区分大小写），未命中返回 null。 */
    fun matchedTagBlacklist(job: JobCard, tagBlacklist: List<String>): String? {
        if (job.tags.isEmpty()) return null
        val tags = job.tags.map { it.lowercase() }
        return tagBlacklist.firstOrNull { term ->
            term.isNotBlank() && tags.any { term.lowercase() in it }
        }
    }

    /** 屏蔽管理页名单搜索：包含匹配、不区分大小写；搜索词为空返回全量。 */
    fun filterBlockList(words: List<String>, query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return words
        return words.filter { q in it.lowercase() }
    }

    /** 命中的排除公司词，未命中返回 null。 */
    fun matchedExcludeCompany(job: JobCard, task: Task): String? {
        val company = job.company.lowercase()
        if (company.isBlank()) return null
        return splitTermsRaw(task.excludeCompanies).firstOrNull { it.lowercase() in company }
    }

    fun isExcluded(
        job: JobCard,
        task: Task,
        blockWords: List<String> = emptyList(),
        tagBlacklist: List<String> = emptyList(),
    ): Boolean =
        matchedBlockWord(job, blockWords) != null ||
            matchedTagBlacklist(job, tagBlacklist) != null ||
            matchedExcludeCompany(job, task) != null

    fun matchesKeyword(job: JobCard, keyword: String): Boolean {
        val kw = keyword.trim().lowercase()
        if (kw.isEmpty()) return true
        return kw in haystack(job)
    }

    /**
     * 平台按关键词搜索后返回的职位可能包含相关推荐，默认接受；
     * 仅在命中「岗位屏蔽词/标签黑名单/排除公司」时跳过。
     */
    fun accept(
        job: JobCard,
        task: Task,
        blockWords: List<String> = emptyList(),
        tagBlacklist: List<String> = emptyList(),
    ): Boolean = !isExcluded(job, task, blockWords, tagBlacklist)
}
