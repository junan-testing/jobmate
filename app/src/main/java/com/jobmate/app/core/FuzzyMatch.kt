package com.jobmate.app.core

/**
 * 忽略大小写和多余空白的多关键词模糊匹配。
 * 查询中的每个词都需要在文本中命中；用于日志搜索等本地列表筛选。
 */
fun fuzzyMatchQuery(text: String, query: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val haystack = text.lowercase().replace(Regex("\\s+"), " ")
    val compact = haystack.replace(" ", "")
    return tokens.all { it in haystack || it.replace(" ", "") in compact }
}
