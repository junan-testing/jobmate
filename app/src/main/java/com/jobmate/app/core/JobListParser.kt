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

    // 公司行信息（融资轮次/公司规模），不是标签行的小标签，取标签时跳过
    private val companySizeRegex = Regex("^\\d+(-\\d+)?人(以上|以下)?$")
    private val financingSet = setOf(
        "已上市", "未上市", "已融资", "未融资", "不需要融资",
        "天使轮", "A轮", "B轮", "C轮", "D轮", "D轮及以上", "E轮及以上",
    )

    fun isCompanyInfo(text: String): Boolean {
        val t = text.trim()
        return t in financingSet || companySizeRegex.matches(t)
    }

    // HR 行 / 活跃状态 / 地点行特征：标签行到此为止，后面的文本不算标签
    private val hrTitleRegex = Regex("招聘专员|招聘经理|招聘主管|人事专员|人事经理|人力资源|HRBP|猎头顾问")
    private val hrNameRegex = Regex("(女士|先生|HR)$")
    private val activityRegex = Regex("(分钟前|小时前|今日|刚刚|昨天|天前).{0,4}回复|活跃")
    private val locationRegex = Regex("地铁|公交|直达|\\d+(\\.\\d+)?\\s*(km|公里)")

    /** 是否为标签行之后的 HR 行/活跃状态/地点行（标签在此截断）。 */
    fun isTagRowBoundary(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return true
        return hrTitleRegex.containsMatchIn(t) || hrNameRegex.containsMatchIn(t) ||
            activityRegex.containsMatchIn(t) || locationRegex.containsMatchIn(t)
    }

    /**
     * 从公司行之后的文本中只取标签行的小标签（经验/学历/福利/技能等）：
     * 跳过公司行残留的融资/规模信息，遇到 HR 行/活跃状态/地点行即截断，
     * 标签只显示一行、最多 5 个，按 5 个取；没有标签行时返回空，不拿 HR/地点凑数。
     */
    fun extractTags(textsAfterCompany: List<String>): List<String> {
        val tags = mutableListOf<String>()
        for (raw in textsAfterCompany) {
            val s = raw.trim()
            if (s.isEmpty()) continue
            if (isCompanyInfo(s) && tags.isEmpty()) continue
            if (s in noise || looksLikeSalary(s) || isTagRowBoundary(s)) break
            if (s.length > 30) break
            if (s !in tags) tags.add(s)
            if (tags.size >= 5) break
        }
        return tags
    }

    fun parse(texts: List<String>): List<JobCard> {
        val out = LinkedHashMap<String, JobCard>()
        for (i in texts.indices) {
            if (!looksLikeSalary(texts[i])) continue
            val title = texts.getOrNull(i - 1)?.trim().orEmpty()
            if (title.isEmpty() || title in noise || looksLikeSalary(title)) continue
            val company = texts.getOrNull(i + 1)?.trim().orEmpty().let { c ->
                if (c.isEmpty() || c in noise || looksLikeSalary(c)) "" else c
            }
            // 扁平文本：取到下一张卡片的职位名（其后紧跟薪资）之前为止
            val afterCompany = mutableListOf<String>()
            for (j in i + 2 until texts.size) {
                if (looksLikeSalary(texts[j].trim())) break
                if (texts.getOrNull(j + 1)?.trim()?.let { looksLikeSalary(it) } == true) break
                afterCompany.add(texts[j])
                if (afterCompany.size >= 12) break
            }
            val tags = extractTags(afterCompany)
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
            val tags = extractTags(clean.drop(salaryIdx + 2))
            val card = JobCard(title = title, company = company, salary = clean[salaryIdx], tags = tags)
            out.putIfAbsent(card.key, card)
        }
        return out.values.toList()
    }
}
