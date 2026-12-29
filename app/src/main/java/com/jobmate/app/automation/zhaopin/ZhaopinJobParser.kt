package com.jobmate.app.automation.zhaopin

import com.jobmate.app.core.JobCard
import com.jobmate.app.core.JobListParser
import kotlin.math.abs

/** 无障碍节点快照（用于智联职位卡片解析，便于单元测试）。 */
internal data class ZhaopinJobNode(
    val text: String,
    val resId: String? = null,
    val centerY: Int = 0,
    val centerX: Int = 0,
)

private val sizeRegex = Regex("^\\d+(-\\d+)?人(以上|以下)?$")
private val financingSet = setOf("已上市", "未上市", "已融资", "未融资", "不需要融资", "天使轮", "A轮", "B轮", "C轮", "D轮及以上")
private val hrLikeRegex = Regex("(女士|先生|HR|招聘者)$")
private val actionNoise = setOf(
    "立即投递", "投递", "投递简历", "先聊聊", "立即沟通", "继续沟通", "聊一聊", "已投递",
    "收藏", "分享", "举报", "不合适", "职位详情", "查看职位", "沟通", "已沟通",
)

private fun isNoiseAfterSalary(s: String): Boolean {
    val t = s.trim()
    if (t.isEmpty() || t.length > 40) return true
    if (JobListParser.looksLikeSalary(t)) return true
    if (sizeRegex.matches(t)) return true
    if (t in financingSet) return true
    if (hrLikeRegex.containsMatchIn(t)) return true
    if (t.contains("回复") || t.contains("活跃")) return true
    if (t.endsWith("…") || t.endsWith("...")) return true
    return false
}

/**
 * 智联职位卡片的无障碍结构不稳定：
 * 1) 薪资、公司、公司信息、HR 会被合并成一段 `薪资 · 公司 · 已上市 · 10000人以上 · 许女士…`；
 * 2) 有时职位名也在同一段里（`高级测试工程师 · 9000-11000元 · 上海微创软件 …`）；
 * 3) 有时职位名是单独的 `tv_position_name` 节点。
 * 之前按“薪资后一个节点就是公司”解析，会把标签行（本科·5-10年…）当成公司名。
 */
internal fun parseZhaopinJobCards(nodes: List<ZhaopinJobNode>): List<JobCard> {
    val out = LinkedHashMap<String, JobCard>()
    val textNodes = nodes.filter { it.text.isNotBlank() }

    for (node in textNodes) {
        val text = node.text.trim()
        if (!text.contains("·") && !text.contains("｜") && !text.contains("|")) continue
        val parts = text.split(Regex("\\s*[·｜|]\\s*")).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) continue
        val salaryIdx = parts.indexOfFirst { JobListParser.looksLikeSalary(it) }
        if (salaryIdx < 0) continue
        val salary = parts[salaryIdx]
        val companyIdx = (salaryIdx + 1 until parts.size).firstOrNull { !isNoiseAfterSalary(parts[it]) } ?: continue
        val company = parts[companyIdx]

        // 1) 合并文本里可能包含职位名（在薪资前面）
        val inlineTitle = parts.take(salaryIdx)
            .lastOrNull { it.length in 2..40 && !JobListParser.looksLikeSalary(it) && !it.contains("元") && !it.contains("万") }

        // 2) 单独的职位名节点：优先 resourceId 为 position_name 的节点，其次取同一行最近的无“·”文本
        val nearby = textNodes.filter { it !== node && abs(it.centerY - node.centerY) <= 320 }
        val preferred = nearby.filter { it.resId?.endsWith("position_name") == true }
            .minByOrNull { abs(it.centerY - node.centerY) }?.text?.trim()
            ?.takeIf { it.length in 2..40 }
        val fallbackTitle = nearby
            .filter {
                val t = it.text.trim()
                t.length in 2..30 && !t.contains("·") && !t.contains("元") && !t.contains("万") &&
                    !t.contains("推荐") && t !in financingSet && !sizeRegex.matches(t) &&
                    t !in actionNoise && !hrLikeRegex.matches(t) && !t.endsWith("…") && !t.endsWith("...")
            }
            .minByOrNull { abs(it.centerY - node.centerY) }?.text?.trim()
        val title = inlineTitle ?: preferred ?: fallbackTitle ?: continue
        if (title.length > 40) continue

        // 公司之后合并段里的融资/规模/HR/活跃信息不是标签行小标签，剔除
        val partsAfterCompany = parts.drop(companyIdx + 1)
            .filter { it.isNotBlank() && it.length <= 30 && !isNoiseAfterSalary(it) && !JobListParser.isTagRowBoundary(it) }
        // 标签行是单独的合并文本（如「本科 · 5-10年 · 系统测试」），拆成单个标签
        val nearbyTags = nearby
            .filter {
                it !== node && it.text.trim() != title && it.text.contains("·") && it.text.length <= 60 &&
                    !it.text.contains("推荐职位")
            }
            .flatMap { it.text.split(Regex("\\s*[·｜|]\\s*")) }
            .map { it.trim() }
            .filter { it.isNotBlank() && it.length <= 30 && !isNoiseAfterSalary(it) && !JobListParser.isTagRowBoundary(it) }
        val tags = (nearbyTags + partsAfterCompany).distinct().take(5)

        val card = JobCard(title = title, company = company, salary = salary, tags = tags)
        out.putIfAbsent(card.key, card)
    }
    return out.values.toList()
}
