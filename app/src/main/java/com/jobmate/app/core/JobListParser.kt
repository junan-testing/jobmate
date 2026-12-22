package com.jobmate.app.core

/**
 * 把职位列表页无障碍文本序列解析为职位卡片。
 * 常见顺序：[职位名, 薪资, 公司名, 公司信息/标签...]。
 * 通过文本模式识别薪资，提高对平台改版的容错性。
 */
object JobListParser {

    private val salaryRegex = Regex(
        "(\\d+(\\.\\d+)?\\s*[-~—–至]\\s*)?\\d+(\\.\\d+)?\\s*([Kk千]|万|元/天|元/月)|面议|\\d+[-~—–]\\d+\\s*元",
    )

    private val noise = setOf(
        "推荐", "最新", "搜索", "筛选", "附近", "职位", "公司", "消息", "我的", "更多", "加载中", "没有更多了",
        "立即沟通", "继续沟通", "已沟通", "关注", "收藏",
    )

    fun looksLikeSalary(text: String): Boolean = salaryRegex.containsMatchIn(text) && text.length <= 20

    fun parse(texts: List<String>): List<JobCard> {
        val out = LinkedHashMap<String, JobCard>()
        for (i in texts.indices) {
            if (!looksLikeSalary(texts[i])) continue
            val title = texts.getOrNull(i - 1)?.trim().orEmpty()
            if (title.isEmpty() || title in noise || looksLikeSalary(title)) continue
            val company = texts.getOrNull(i + 1)?.trim().orEmpty().let { c ->
                if (c.isEmpty() || c in noise || looksLikeSalary(c)) "" else c
            }
            val tags = buildList {
                for (j in i + 2 until minOf(i + 6, texts.size)) {
                    val s = texts[j].trim()
                    if (s.isEmpty() || s in noise || looksLikeSalary(s)) break
                    if (s.length <= 30) add(s)
                }
            }
            val card = JobCard(title = title, company = company, salary = texts[i].trim(), tags = tags)
            out.putIfAbsent(card.key, card)
        }
        return out.values.toList()
    }

    /**
     * 按列表项（RecyclerView 行）解析：行内通常为 [职位名, 薪资, 公司名, 标签...]。
     */
    fun parseRows(rows: List<List<String>>): List<JobCard> {
        val out = LinkedHashMap<String, JobCard>()
        for (row in rows) {
            val clean = row.map { it.trim().replace(Regex("\\s+"), " ") }.filter { it.isNotEmpty() }
            if (clean.size < 2) continue
            val salaryIdx = clean.indexOfFirst { looksLikeSalary(it) }
            if (salaryIdx <= 0) continue
            val title = clean[salaryIdx - 1]
            if (title in noise || looksLikeSalary(title)) continue
            val company = clean.getOrNull(salaryIdx + 1).orEmpty().let { c ->
                if (c.isEmpty() || c in noise || looksLikeSalary(c)) "" else c
            }
            val tags = clean.drop(salaryIdx + 2).take(4)
                .filter { it.length <= 30 && it !in noise && !looksLikeSalary(it) }
            val card = JobCard(title = title, company = company, salary = clean[salaryIdx], tags = tags)
            out.putIfAbsent(card.key, card)
        }
        return out.values.toList()
    }
}
