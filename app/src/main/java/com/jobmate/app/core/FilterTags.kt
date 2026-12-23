package com.jobmate.app.core

/**
 * 统一拆分筛选标签/福利。
 * 支持中文逗号、英文逗号、顿号、分号以及换行，去空、去重并保留输入顺序。
 */
fun splitFilterTags(raw: String): List<String> =
    raw.split(Regex("[,，、;；\\r\\n]+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != "不限" }
        .distinct()
