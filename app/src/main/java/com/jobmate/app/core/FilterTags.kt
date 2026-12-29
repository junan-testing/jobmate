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

/** 多选筛选值拆分：与 splitFilterTags 不同，保留「不限」（平台筛选页本身的选项）。 */
fun splitFilterValues(raw: String): List<String> =
    raw.split(Regex("[,，、;；\\r\\n]+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

/** 多选筛选值拼接保存（顿号分隔）。 */
fun joinFilterValues(values: Collection<String>): String =
    values.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("、")

/** 多选项是否选中：按保存值判断。旧数据「不限+具体项」并存时原样显示，下一次点选时互斥生效。 */
fun isFilterValueSelected(raw: String, option: String): Boolean =
    option in splitFilterValues(raw)

/**
 * 多选切换：「不限」与具体选项互斥——选「不限」清空具体项，
 * 选具体项自动取消「不限」；再次点选已选项取消该项。返回拼接后的保存值。
 */
fun toggleFilterValue(raw: String, option: String): String {
    val selected = splitFilterValues(raw).toMutableList()
    if (option in selected) {
        selected.remove(option)
    } else if (option == "不限") {
        selected.clear()
        selected.add(option)
    } else {
        selected.remove("不限")
        selected.add(option)
    }
    return joinFilterValues(selected)
}
