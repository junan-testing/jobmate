package com.jobmate.app.core

/**
 * 会话列表行解析（从消息页 RecyclerView 每行文本解析）。
 * 依赖文本模式与行内顺序，属于尽力而为的适配；平台改版后可能需要校准。
 */
object ConversationListParser {

    private val timeRegex = Regex(
        "^(刚刚|\\d+\\s*秒前|\\d+\\s*分钟前|\\d+\\s*小时前|\\d+\\s*天前|昨天(\\s*\\d{1,2}:\\d{2})?|前天|(星期|周)[一二三四五六日天](\\s*\\d{1,2}:\\d{2})?|\\d{1,2}:\\d{2}|\\d{1,2}月\\d{1,2}日(\\s*\\d{1,2}:\\d{2})?|\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})$",
    )
    private val oursPrefix = Regex("^(你|我)[：:]\\s*")
    private val badgeRegex = Regex("^(\\d{1,3}|99\\+)$")
    // BOSS 会话列表最后一条消息前的状态前缀：[已读] 表示我方消息，[新招呼] 表示对方新招呼
    private val statusPrefix = Regex("^\\[(已读|未读|送达|已回复|对方已读|新招呼)\\]\\s*")
    private val statusOurs = setOf("已读", "未读", "送达", "已回复", "对方已读")
    private val noise = setOf(
        "消息", "沟通", "职位", "我的", "搜索", "筛选", "全部", "未读", "已读", "合作", "通知", "面试",
        "推荐", "最新", "系统", "加载中", "没有更多了", "未读消息", "聊天", "招聘", "更多",
    )
    private val systemNames = setOf("求职助手", "系统通知", "职位推荐", "BOSS直聘", "智联招聘", "简历推荐", "求职提醒")
    private val subtitleHints = listOf("·", "｜", "|", "招聘者", "HR", "hr", "有限公司")

    private fun isBadge(s: String) = badgeRegex.matches(s)

    private fun looksLikeSubtitle(s: String) = subtitleHints.any { s.contains(it) }

    private fun splitSubtitle(subtitle: String): Pair<String, String> {
        val m = Regex("^(.+?)\\s*[·｜|]\\s*(.+)$").find(subtitle)
        return if (m != null) m.groupValues[1].trim() to m.groupValues[2].trim() else subtitle.trim() to ""
    }


    private val salaryRegex = Regex("^\\d+(?:\\.\\d+)?\\s*[-~]\\s*\\d+(?:\\.\\d+)?\\s*(?:[Kk]|千|万|元)?$|^\\d+(?:\\.\\d+)?\\s*(?:[Kk]|千|万|元)(?:以上|以下)?$")
    private val salaryCountRegex = Regex("^\\d+薪$")

    private fun isSalaryToken(s: String): Boolean =
        salaryRegex.matches(s) || (s.length <= 20 && JobListParser.looksLikeSalary(s))

    private fun findSalary(parts: List<String>): String {
        val idx = parts.indexOfFirst { isSalaryToken(it) }
        if (idx < 0) return ""
        var value = parts[idx].trim()
        parts.getOrNull(idx + 1)?.trim()?.takeIf { salaryCountRegex.matches(it) && !value.contains("薪") }?.let {
            value += "·$it"
        }
        return sanitizeJobText(value)
    }

    /**
     * 解析 BOSS 的整行合并文案，例如：
     * “朱女士 · Oceanpayment | 测试工程师 · 12-15K · [已读] · 您好，我有4年软件测试经验…”
     * 返回的会话 unread 统一为 false（合并文案里没有未读角标）。
     */
    fun parseMergedTexts(texts: List<String>): List<ScannedConversation> {
        val out = LinkedHashMap<String, ScannedConversation>()
        for (raw in texts) {
            val s = raw.trim().replace(Regex("\\s+"), " ")
            if (s.length < 8) continue
            if (s.contains("发布了新职位") || s.contains("位Boss新发布") || s.contains("新岗位推荐") ||
                s.startsWith("求职助手") || s.startsWith("系统通知")
            ) continue
            if (!s.contains("·")) continue
            val parts = s.split(Regex("\\s*[·•]\\s*")).map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size < 3) continue
            val name = sanitizeHrName(parts[0])
            if (name.isEmpty() || name in noise || name in systemNames || name.matches(timeRegex) ||
                name.any { it.isDigit() }
            ) continue
            val subtitle = parts.getOrNull(1).orEmpty()
            if (!subtitle.contains("|") && !subtitle.contains("｜")) continue
            val (rawCompany, job) = splitSubtitle(subtitle)
            val company = sanitizeCompanyName(rawCompany)
            val salary = findSalary(parts.drop(2))
            var ours = false
            var preview = ""
            for (i in 2 until parts.size) {
                var p = parts[i]
                if (p in noise || p.matches(timeRegex) || isBadge(p) || isSalaryToken(p) || salaryCountRegex.matches(p)) continue
                val m = statusPrefix.find(p)
                if (m != null) {
                    ours = m.groupValues[1] in statusOurs
                    p = p.removeRange(m.range).trim()
                }
                if (p.isEmpty() || p.matches(Regex("^\\d{1,3}$"))) continue
                if (preview.isEmpty()) preview = p.replace(oursPrefix, "").trim()
            }
            if (preview.isEmpty()) continue
            val conv = ScannedConversation(
                name, company, job,
                preview.take(80), unread = false, previewIsOurs = ours, salary = salary,
            )
            out.putIfAbsent(name + "|" + company, conv)
        }
        return out.values.toList()
    }


    private val nameWithTitle = Regex("^[\\u4e00-\\u9fa5A-Za-z·]{1,8}(女士|先生|小姐)$")
    private val statusOnly = Regex("^\\[(已读|未读|送达|已回复|对方已读|新招呼)\\]$")

    /**
     * BOSS 消息页在无障碍里把每一行拆成多个文本（姓名、公司|职位、薪资、时间、状态、预览分属不同节点）。
     * 这里解析按屏幕纵坐标聚合后的“行”，优先用“X女士/X先生”识别姓名。
     */
    fun parseBossFieldRows(rows: List<List<String>>): List<ScannedConversation> {
        val out = LinkedHashMap<String, ScannedConversation>()
        for (row in rows) {
            val clean = row.map { it.trim().replace(Regex("\\s+"), " ") }.filter { it.isNotEmpty() }
            if (clean.size < 2) continue
            if (clean.any { it.contains("发布了新职位") || it.contains("位Boss新发布") || it.contains("新岗位推荐") }) continue
            val rawName = clean.firstOrNull { nameWithTitle.matches(it) && sanitizeHrName(it).isNotEmpty() }
                ?: clean.firstOrNull {
                    sanitizeHrName(it).isNotEmpty() && it.length in 2..10 && it !in noise && it !in systemNames && !timeRegex.matches(it) &&
                        !isBadge(it) && !it.contains("|") && !it.contains("｜") && !it.contains("K") &&
                        !it.any { c -> c.isDigit() } && !salaryRegex.matches(it) && !statusOnly.matches(it)
                }
            val name = rawName?.let(::sanitizeHrName).orEmpty()
            if (name.isEmpty() || name in systemNames || name in noise) continue
            val subtitle = clean.firstOrNull { it.contains("|") || it.contains("｜") } ?: continue
            val (rawCompany, job) = splitSubtitle(subtitle.replace("｜", "|"))
            val company = sanitizeCompanyName(rawCompany)
            val salary = findSalary(clean)
            var ours = false
            var preview = ""
            val others = clean.filter {
                it != name && it != subtitle && !timeRegex.matches(it) && !isBadge(it) &&
                    !isSalaryToken(it) && !salaryCountRegex.matches(it)
            }
            for (p in others) {
                val sm = statusOnly.find(p)
                if (sm != null) {
                    ours = sm.groupValues[1] in statusOurs
                    continue
                }
                val stripped = p.replace(statusPrefix, "").replace(oursPrefix, "").trim()
                if (stripped.isEmpty() || stripped in noise) continue
                if (stripped.length > preview.length) preview = stripped
            }
            if (preview.isEmpty()) continue
            val unread = clean.any { isBadge(it) }
            val conv = ScannedConversation(
                name, company, job,
                preview.take(80), unread, ours, salary = salary,
            )
            out.putIfAbsent(name + "|" + company, conv)
        }
        return out.values.toList()
    }

    fun parseRows(rows: List<List<String>>): List<ScannedConversation> {
        val out = LinkedHashMap<String, ScannedConversation>()
        for (row in rows) {
            val clean = row.map { it.trim().replace(Regex("\\s+"), " ") }.filter { it.isNotEmpty() }
            // 整行合并文案优先
            val mergedText = clean.firstOrNull { it.length > 15 && it.contains("·") && (it.contains(" | ") || it.contains("｜")) }
            if (mergedText != null) {
                val list = parseMergedTexts(listOf(mergedText))
                if (list.isNotEmpty()) {
                    list.forEach { out.putIfAbsent(it.hrName + "|" + it.company, it) }
                    continue
                }
            }
            if (clean.size == 1) {
                parseMergedTexts(clean).forEach { out.putIfAbsent(it.hrName + "|" + it.company, it) }
                continue
            }
            if (clean.size < 2) continue
            if (clean.any { it.contains("发布了新职位") || it.contains("位Boss新发布") || it.contains("新岗位推荐") }) continue
            val name = clean.firstOrNull {
                sanitizeHrName(it).isNotEmpty() && it !in noise && it !in systemNames &&
                    !timeRegex.matches(it) && !isBadge(it) && it.length in 1..20
            }?.let(::sanitizeHrName) ?: continue
            val salary = findSalary(clean)
            val others = clean.filter {
                it != name && !timeRegex.matches(it) && !isBadge(it) && it !in noise &&
                    !isSalaryToken(it) && !salaryCountRegex.matches(it)
            }
            if (others.isEmpty()) continue
            // 优先取带 "|" 的“公司 | 职位”行，避免把“15薪 · 12月8日发布”等元信息当成公司
            val subtitle = others.firstOrNull { it.contains("|") || it.contains("｜") }
                ?: others.firstOrNull { looksLikeSubtitle(it) }
                ?: others.firstOrNull { it != others.last() }
                ?: ""
            val previewRaw = others.lastOrNull { it != subtitle } ?: others.last()
            var ours = oursPrefix.containsMatchIn(previewRaw)
            var preview = previewRaw
            statusPrefix.find(preview)?.let { m ->
                ours = m.groupValues[1] in statusOurs
                preview = preview.removeRange(m.range).trim()
            }
            preview = preview.replace(oursPrefix, "").trim()
            if (preview.isEmpty()) continue
            val unread = clean.any { isBadge(it) }
            val (rawCompany, job) = splitSubtitle(subtitle)
            val company = sanitizeCompanyName(rawCompany)
            val conv = ScannedConversation(
                name, company, job,
                preview, unread, ours, salary = salary,
            )
            out.putIfAbsent(name + "|" + company, conv)
        }
        return out.values.toList()
    }
}
