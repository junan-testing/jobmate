package com.jobmate.app.automation.zhaopin

import com.jobmate.app.automation.ApplyOutcome
import com.jobmate.app.automation.ApplyResult
import com.jobmate.app.automation.AutomationCancelledException
import com.jobmate.app.automation.AutomationException
import com.jobmate.app.automation.PlatformAdapter
import com.jobmate.app.automation.SyncProgressBus
import com.jobmate.app.core.PlatformTimeParser
import com.jobmate.app.core.ScannedConversation
import com.jobmate.app.automation.UiDriver
import com.jobmate.app.automation.UiElement
import com.jobmate.app.automation.UiSelector
import com.jobmate.app.automation.automationSelector
import com.jobmate.app.automation.automationSelectorList
import com.jobmate.app.automation.clickAny
import com.jobmate.app.automation.editTextSelector
import com.jobmate.app.automation.pickHrName
import com.jobmate.app.automation.pickOptionByText
import com.jobmate.app.automation.clickLeftNav
import com.jobmate.app.automation.readProfileName
import com.jobmate.app.automation.readTopName
import com.jobmate.app.automation.sendChatMessage
import com.jobmate.app.automation.waitAndClick
import com.jobmate.app.automation.waitForPackage
import com.jobmate.app.automation.waitAny
import com.jobmate.app.core.Account
import com.jobmate.app.core.Conversation
import com.jobmate.app.core.ConversationListParser
import com.jobmate.app.core.FilterProfile
import com.jobmate.app.core.JobCard
import com.jobmate.app.core.JobFilter
import com.jobmate.app.core.JobListParser
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.core.sanitizeCompanyName
import com.jobmate.app.core.sanitizeHrName
import com.jobmate.app.core.splitFilterTags
import com.jobmate.app.core.splitFilterValues
import com.jobmate.app.core.Platform

/**
 * 智联招聘求职端适配器。
 * 说明：智联以「投递简历」为主，仅在职位支持在线沟通时才会发送打招呼短语；
 * 若投递后没有沟通入口，会返回 greetingSent=false 并在日志中记录。
 */
class ZhaopinAdapter : PlatformAdapter {

    override val platform: Platform = Platform.ZHAOPIN
    @Volatile private var lastOpenNotFound = false

    override fun lastConversationNotFound(): Boolean = lastOpenNotFound

    private object Sel {
        private fun list(key: String, vararg defaults: UiSelector) =
            automationSelectorList(Platform.ZHAOPIN, key, *defaults)

        private fun one(key: String, default: UiSelector) =
            automationSelector(Platform.ZHAOPIN, key, default)

        // 截图确认智联底部标签为：首页 / 发现 / 消息 / 我的
        val tabJobs get() = list("zhaopin.tab_jobs", UiSelector(text = "首页"), UiSelector(text = "职位"), UiSelector(textContains = "找工作"))
        val tabMsgs get() = list("zhaopin.tab_msgs", UiSelector(text = "消息"), UiSelector(text = "沟通"))
        val tabMe get() = list("zhaopin.tab_me", UiSelector(text = "我的"))
        val searchEntry get() = list(
            "zhaopin.search_entry",
            UiSelector(textStartsWith = "搜索"), UiSelector(textContains = "搜索职位"), UiSelector(textContains = "搜索公司"),
        )
        val searchSubmit get() = list("zhaopin.search_submit", UiSelector(text = "搜索"), UiSelector(desc = "搜索"))
        val applyNow get() = list(
            "zhaopin.apply_now",
            UiSelector(text = "立即投递"), UiSelector(text = "投递简历"), UiSelector(text = "投递"),
        )
        val chatEntry get() = list("zhaopin.chat_entry", UiSelector(text = "先聊聊"), UiSelector(text = "立即沟通"), UiSelector(text = "继续沟通"), UiSelector(text = "聊一聊"))
        val dialogOk get() = list("zhaopin.dialog_ok", UiSelector(text = "确认投递"), UiSelector(text = "继续投递"), UiSelector(text = "确定"), UiSelector(text = "确认"))
        val appliedMark get() = list("zhaopin.applied_mark", UiSelector(textContains = "投递成功"), UiSelector(textContains = "已投递"), UiSelector(text = "继续沟通"))
        val chatInputId get() = one("zhaopin.chat_input", UiSelector(resId = "com.zhaopin.social:id/editTextMessage"))
        val sendButtonId get() = one("zhaopin.send", UiSelector(resId = "com.zhaopin.social:id/buttonSendMessage"))
        val send get() = list("zhaopin.send", UiSelector(resId = "com.zhaopin.social:id/buttonSendMessage"), UiSelector(text = "发送"), UiSelector(desc = "发送"))
        val settings get() = list("zhaopin.settings", UiSelector(text = "设置"))
        val switchAccount get() = list("zhaopin.switch_account", UiSelector(text = "切换账号"), UiSelector(textContains = "切换账号"))
    }

    override suspend fun detectAccountName(driver: UiDriver): String? {
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1200)
        // 上一轮可能停在搜索页等没有底部标签的页面：先连续返回，回到带底部标签的主页面
        var backTimes = 0
        while (backTimes < 8 && driver.findElements(UiSelector(text = "我的"), 1).isEmpty()) {
            if (driver.currentPackage() != platform.packageName) {
                driver.launchApp(platform.packageName)
                driver.waitForPackage(platform.packageName, 6000)
                driver.sleep(800)
            } else {
                driver.pressBack()
                driver.sleep(500)
            }
            backTimes++
        }
        if (!driver.waitAndClick(Sel.tabMe, 9000)) {
            val texts = driver.allElements().map { it.text }.filter { it.isNotBlank() }
            throw AutomationException("智联招聘：未找到底部“我的”标签（当前包名=${driver.currentPackage()}，文本=${texts.take(12).joinToString("/")}）")
        }
        driver.sleep(900)
        if (driver.isLoginPageZ()) return null
        val name = driver.readProfileName()
        if (name.isBlank()) {
            val texts = driver.allElements().map { it.text }.filter { it.isNotBlank() }
            throw AutomationException("智联招聘：未识别到昵称（当前包名=${driver.currentPackage()}，元素=${driver.allElements().size}，文本=${texts.take(30).joinToString("/")}）")
        }
        return name
    }

    private suspend fun UiDriver.isLoginPageZ(): Boolean =
        exists(UiSelector(text = "登录/注册")) || exists(UiSelector(textContains = "登录/注册")) ||
            exists(UiSelector(text = "立即登录")) || exists(UiSelector(text = "手机号登录"))

    override suspend fun switchAccount(driver: UiDriver, account: Account): Boolean {
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1200)
        if (!driver.waitAndClick(Sel.tabMe, 9000)) return false
        driver.sleep(800)
        if (driver.readProfileName() == account.nickname) return true
        if (!driver.waitAndClick(Sel.settings, 2500)) return false
        driver.sleep(800)
        var found = false
        for (i in 0..4) {
            if (driver.waitAny(Sel.switchAccount, 600)) { found = driver.clickAny(Sel.switchAccount, 900); break }
            driver.scrollForward()
        }
        if (!found) return false
        driver.sleep(1200)
        val target = driver.findElements(UiSelector(text = account.nickname), 2).firstOrNull()
            ?: driver.findElements(UiSelector(textContains = account.nickname), 2).firstOrNull()
            ?: return false
        if (!driver.clickElement(target)) return false
        driver.sleep(1500)
        return detectAccountName(driver) == account.nickname
    }

    override suspend fun openSearch(driver: UiDriver, keyword: String, shouldCancel: () -> Boolean) {
        if (shouldCancel()) throw AutomationCancelledException()
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1200)
        driver.waitAndClick(Sel.tabJobs, 9000)
        driver.sleep(700)
        if (shouldCancel()) throw AutomationCancelledException()
        if (!driver.waitAndClick(Sel.searchEntry, 3500)) {
            throw AutomationException("智联招聘：未找到搜索入口，请校准选择器")
        }
        driver.sleep(700)
        if (shouldCancel()) throw AutomationCancelledException()
        if (keyword.isNotBlank()) {
            val input = driver.findElements(UiSelector(className = "EditText"), 4).firstOrNull()
                ?: throw AutomationException("智联招聘：搜索输入框不可用")
            if (!driver.typeElement(input, keyword)) throw AutomationException("智联招聘：搜索词输入失败")
            driver.sleep(300)
            if (!driver.clickAny(Sel.searchSubmit, 700)) driver.imeEnter()
            driver.sleep(1600)
        }
    }

    override suspend fun applySearchFilters(driver: UiDriver, profile: FilterProfile, shouldCancel: () -> Boolean): List<String> {
        data class Field(val section: String, val value: String)
        val fields = ArrayList<Field>()
        fun add(section: String, value: String) {
            if (value.isNotBlank()) fields.add(Field(section, value.trim()))
        }
        // 多选字段保存值为顿号拼接，逐个点击选项；薪资为单选，行业为文本输入
        splitFilterValues(profile.hotFilter).forEach { add("热门筛选", it) }
        add("薪资", profile.salaryLabel.ifBlank { profile.salaryText() })
        splitFilterTags(profile.extra).forEach { add("职位福利", it) }
        splitFilterValues(profile.education).forEach { add("学历", it) }
        splitFilterValues(profile.publishDate).forEach { add("发布日期", it) }
        splitFilterValues(profile.experience).forEach { add("经验", it) }
        add("行业", profile.industry)
        splitFilterValues(profile.companyNature).forEach { add("公司性质", it) }
        splitFilterValues(profile.financing).forEach { add("融资阶段", it) }
        splitFilterValues(profile.companySize).forEach { add("公司规模", it) }
        splitFilterValues(profile.jobType).forEach { add("工作性质", it) }
        splitFilterTags(profile.extraTags).forEach { fields.add(Field("", it)) }
        if (fields.isEmpty() && profile.city.isBlank()) return emptyList()
        val warnings = ArrayList<String>()

        // 1. 城市：首页顶部「地点」入口，选完后回到首页
        if (profile.city.isNotBlank()) {
            val loc = listOf(
                UiSelector(resId = "com.zhaopin.social:id/tv_location"),
                UiSelector(text = "地点"),
            )
            if (driver.clickAny(loc, 1200)) {
                driver.sleep(800)
                if (!driver.pickOptionByText(profile.city)) warnings.add("城市=${profile.city}")
                driver.sleep(500)
                if (driver.exists(UiSelector(text = "确定"))) {
                    driver.click(UiSelector(text = "确定"))
                    driver.sleep(600)
                }
            } else {
                warnings.add("城市=${profile.city}")
            }
        }
        if (fields.isEmpty()) return warnings

        // 2. 打开筛选页（全屏筛选：左侧分类 + 右侧选项 + 底部 清空/确定）
        val entry = automationSelectorList(
            Platform.ZHAOPIN, "zhaopin.filter_entry",
            UiSelector(resId = "com.zhaopin.social:id/tv_filter"),
            UiSelector(text = "筛选"),
        )
        if (!driver.waitAndClick(entry, 2500)) throw AutomationException("智联招聘：未找到筛选入口")
        driver.sleep(900)
        // 清空上次筛选，确保与任务方案一致
        val clearSel = automationSelector(Platform.ZHAOPIN, "zhaopin.filter_clear", UiSelector(text = "清空"))
        if (driver.exists(clearSel)) {
            driver.click(clearSel)
            driver.sleep(400)
        }

        // 3. 先点左侧分类跳到对应分组，再点选项（找不到时 pickOptionByText 会滚动）
        for (field in fields) {
            if (shouldCancel()) throw AutomationCancelledException()
            if (!driver.exists(UiSelector(text = field.value)) && field.section.isNotBlank()) {
                driver.clickLeftNav(field.section)
                driver.sleep(400)
            }
            if (!driver.pickOptionByText(field.value)) {
                warnings.add("${field.section.ifBlank { "标签" }}=${field.value}")
            }
        }
        val confirm = automationSelectorList(
            Platform.ZHAOPIN, "zhaopin.filter_confirm",
            UiSelector(resId = "com.zhaopin.social:id/tv_kongDouble_search_filter_confirm"),
            UiSelector(text = "确定"),
            UiSelector(text = "完成"),
        )
        if (!driver.clickAny(confirm, 1500)) {
            driver.pressBack()
            driver.sleep(600)
        }
        driver.sleep(900)
        return warnings
    }

    override suspend fun scanJobs(driver: UiDriver): List<JobCard> {
        // 智联会把薪资/公司/公司信息合并进一个无障碍文本，按通用“薪资后一节点=公司”会错把标签当公司
        val cards = parseZhaopinJobCards(
            driver.allElements().filter { it.text.isNotBlank() }.map {
                ZhaopinJobNode(it.text, it.resId, it.centerY, it.centerX)
            },
        )
        if (cards.isNotEmpty()) return cards
        val rows = driver.listRows()
        val parsed = JobListParser.parseRows(rows)
        if (parsed.isNotEmpty()) return parsed
        return JobListParser.parse(driver.allTexts())
    }

    override suspend fun scrollJobs(driver: UiDriver): Boolean = driver.scrollForward()

    override suspend fun applyAndGreet(
        driver: UiDriver,
        job: JobCard,
        greeting: String,
        blockWords: List<String>,
        shouldCancel: () -> Boolean,
    ): ApplyResult {
        if (shouldCancel()) return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未打开职位")
        val title = driver.findElements(UiSelector(text = job.title), 2).firstOrNull()
            ?: driver.findElements(UiSelector(textContains = job.title), 2).firstOrNull()
            ?: return ApplyResult(ApplyOutcome.FAILED, message = "列表中未找到职位：${job.title}")
        if (shouldCancel()) return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未打开职位")
        if (!driver.clickElement(title)) return ApplyResult(ApplyOutcome.FAILED, message = "点击职位失败")
        driver.sleep(1000)

        // 职位详情含岗位屏蔽词：不投递，退回列表
        val blockedWord = JobFilter.matchedBlockWordInText(driver.allTexts().joinToString(" "), blockWords)
        if (blockedWord != null) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.SKIPPED_BLOCKED, message = "职位详情含屏蔽词", matchedWord = blockedWord)
        }
        if (shouldCancel()) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未投递")
        }

        // 职位详情页：已经是已投递 / 继续沟通 → 视为已处理
        if (driver.exists(UiSelector(text = "继续沟通")) && !driver.exists(UiSelector(text = "立即投递"))) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.ALREADY, hrName = pickHrName(job.tags))
        }
        if (!driver.waitAny(Sel.applyNow, 3500)) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.FAILED, message = "未找到投递按钮")
        }

        if (shouldCancel()) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未投递")
        }
        if (!driver.clickAny(Sel.applyNow, 800)) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.FAILED, message = "点击投递失败")
        }
        driver.sleep(900)
        driver.clickAny(Sel.dialogOk, 1200)
        driver.sleep(600)

        var applied = driver.waitAny(Sel.appliedMark, 3500)
        if (!applied) {
            // 某些版本投递成功后直接弹出沟通入口或自动进入聊天
            applied = driver.exists(Sel.chatInputId) || driver.exists(editTextSelector()) || driver.exists(UiSelector(textContains = "投递成功"))
        }
        if (!applied) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.FAILED, message = "未确认投递结果")
        }

        // 尝试在线沟通发送打招呼（已投递成功；暂停只阻止发送话术）
        val pausedBeforeSend = shouldCancel()
        var greetingSent = false
        var hrName = pickHrName(job.tags).ifBlank { driver.readTopName() }
        if (!pausedBeforeSend && driver.clickAny(Sel.chatEntry, 900)) {
            driver.sleep(900)
            if (driver.waitAny(listOf(Sel.chatInputId, editTextSelector()), 3000)) {
                hrName = driver.readTopName()
                if (greeting.isNotBlank()) greetingSent = driver.sendChatMessage(greeting, Sel.send, preferPaste = false)
                // 发送后键盘/提示可能先吃掉返回键，确认真的离开聊天页后再退出职位详情
                var chatBacks = 0
                while (chatBacks < 8 &&
                    (driver.exists(Sel.chatInputId) ||
                        driver.findElements(editTextSelector(), 4)
                            .any { it.centerY > driver.screenHeight() * 55 / 100 })) {
                    driver.pressBack()
                    driver.sleep(450)
                    chatBacks++
                }
            }
        }
        driver.pressBack()
        driver.sleep(500)
        return ApplyResult(
            outcome = ApplyOutcome.APPLIED,
            hrName = hrName,
            greetingSent = greetingSent,
            message = when {
                greetingSent -> ""
                pausedBeforeSend -> "已投递，已暂停，未发送打招呼"
                else -> "已投递（未找到在线沟通入口，未发送打招呼）"
            },
        )
    }

    override suspend fun recoverToJobList(driver: UiDriver): Boolean {
        if (driver.currentPackage() != platform.packageName) {
            driver.launchApp(platform.packageName)
            driver.waitForPackage(platform.packageName, 8000)
            driver.sleep(900)
        }
        var backs = 0
        while (backs < 6) {
            val inChat = driver.exists(Sel.chatInputId) || driver.exists(editTextSelector())
            val inDetail = driver.exists(UiSelector(text = "立即投递")) ||
                driver.exists(UiSelector(text = "立即沟通")) ||
                driver.exists(UiSelector(text = "继续沟通")) ||
                driver.exists(UiSelector(text = "先聊聊"))
            if (!inChat && !inDetail) break
            driver.pressBack()
            driver.sleep(450)
            backs++
            if (driver.currentPackage() != platform.packageName) {
                driver.launchApp(platform.packageName)
                driver.waitForPackage(platform.packageName, 8000)
                driver.sleep(900)
            }
        }
        var guard = 0
        while (guard < 6 &&
            !driver.exists(UiSelector(text = "首页")) &&
            !driver.exists(UiSelector(text = "职位"))) {
            driver.pressBack()
            driver.sleep(450)
            guard++
        }
        if (driver.findElements(UiSelector(text = "我的"), 1).isEmpty()) {
            driver.launchApp(platform.packageName)
            driver.waitForPackage(platform.packageName, 8000)
            driver.sleep(900)
        }
        val clicked = driver.clickAny(Sel.tabJobs, 2500)
        driver.sleep(800)
        return clicked ||
            driver.exists(UiSelector(textStartsWith = "搜索")) ||
            driver.exists(UiSelector(textContains = "搜索职位"))
    }

    override suspend fun scanConversations(driver: UiDriver): List<ScannedConversation> {
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1100)
        if (!driver.waitAndClick(Sel.tabMsgs, 9000)) throw AutomationException("智联招聘：未能打开消息页（找不到底部“消息”）")
        driver.sleep(1200)
        if (driver.exists(UiSelector(text = "刷新简历")) || driver.exists(UiSelector(text = "常用功能"))) {
            if (!driver.waitAndClick(Sel.tabMsgs, 5000)) throw AutomationException("智联招聘：仍停留在“我的”页，未能切到消息页")
            driver.sleep(1200)
        }
        // 先回到列表顶部，再选择「全部」分类；同步过程只读取「全部」，不切换其他分类
        repeat(6) {
            driver.swipeVertical(up = false)
            driver.sleep(160)
        }
        var allSelected = false
        for (attempt in 0 until 3) {
            val candidate = driver.findElements(
                automationSelector(Platform.ZHAOPIN, "zhaopin.all_category", UiSelector(textStartsWith = "全部")),
                20,
            )
                .filter { el ->
                    el.centerY < driver.screenHeight() * 45 / 100 &&
                        !el.text.contains("平台")
                }
                .minByOrNull { it.centerY }
            if (candidate != null) {
                driver.clickElement(candidate)
                driver.sleep(650)
                allSelected = true
                break
            }
            driver.sleep(350)
        }
        if (!allSelected) throw AutomationException("智联招聘：未找到「全部」会话分类")
        repeat(4) {
            driver.swipeVertical(up = false)
            driver.sleep(160)
        }

        val zhaoDebug = ArrayList<String>()
        suspend fun parseVisible(): List<ScannedConversation> {
            val systemNames = setOf("小智", "今日专属职位推荐", "求职助手", "系统通知", "推荐职位", "消息")
            fun normalize(list: List<ScannedConversation>): List<ScannedConversation> =
                list.filter {
                    sanitizeHrName(it.hrName).isNotBlank() && it.company.isNotBlank() && it.preview.isNotBlank() &&
                        it.hrName !in systemNames && !it.hrName.contains("很中意") &&
                        !it.hrName.contains("发布了新职位") && !it.hrName.contains("新岗位推荐")
                }.map { s ->
                    val cleanHr = sanitizeHrName(s.hrName)
                    val ours = s.previewIsOurs || s.preview.startsWith("已发送附件简历") ||
                        s.preview.contains("附件简历已发送") || s.preview.startsWith("你撤回") || s.preview.startsWith("你发送")
                    s.copy(hrName = cleanHr, previewIsOurs = ours)
                }

            fun splitCompanyJob(subtitle: String): Pair<String, String> {
                val m = Regex("^(.+?)\\s*[|｜]\\s*(.+)$").find(subtitle)
                return if (m != null) m.groupValues[1].trim() to m.groupValues[2].trim() else subtitle.trim() to ""
            }

            // 真实结构：行内是 昵称(tv_nickname) / 公司|职位 / 薪资 / 消息(tv_message) / 时间(tv_date_time)。
            // 按昵称在屏幕上的纵坐标把节点划入所属行：昵称下方的节点都属于当前行，直到下一个昵称出现。
            // 这样即使公司名很长换行、行高变化，也不会匹配到相邻行或丢失公司字段。
            val namesRaw = driver.findElements(UiSelector(resId = "com.zhaopin.social:id/tv_nickname"), 60)
            if (namesRaw.isNotEmpty()) {
                val names = namesRaw.sortedBy { it.centerY }
                val all = driver.allElements().filter { it.text.isNotBlank() || it.desc.isNotBlank() }
                    .sortedBy { it.centerY }
                val rowNodes = Array(names.size) { ArrayList<UiElement>() }
                var nameIdx = 0
                for (el in all) {
                    if (el.centerY < names[0].centerY - 8) continue
                    while (nameIdx + 1 < names.size && names[nameIdx + 1].centerY <= el.centerY) nameIdx++
                    if (el.centerY >= names[nameIdx].centerY - 8) rowNodes[nameIdx].add(el)
                }
                val previews = driver.findElements(UiSelector(resId = "com.zhaopin.social:id/tv_message"), 60)
                    .sortedBy { it.centerY }
                val unreadList = (driver.findElements(UiSelector(resId = "com.zhaopin.social:id/tv_unread_count"), 60) +
                    driver.findElements(UiSelector(resId = "com.zhaopin.social:id/tv_unread_count2"), 60))
                    .sortedBy { it.centerY }

                val result = names.mapIndexed { index, name ->
                    val hr = name.rawText.trim().ifBlank { name.text.trim() }
                    val nextY = names.getOrNull(index + 1)?.centerY
                    val nodes = rowNodes[index]
                    // rawText 是节点原始 text：公司|职位很长时 text 字段可能被更长的 contentDescription 覆盖掉分隔符
                    val candidateTexts = nodes.flatMap {
                        listOf(it.rawText.trim(), it.text.trim(), it.desc.trim())
                    }.filter { it.isNotBlank() }
                    val subtitle = candidateTexts.firstOrNull { it.contains("|") || it.contains("｜") }.orEmpty()
                    val (subCompany, subJob) = splitCompanyJob(subtitle)

                    val previewEl = previews.firstOrNull {
                        it.centerY >= name.centerY - 8 && (nextY == null || it.centerY < nextY)
                    } ?: previews.minByOrNull { kotlin.math.abs(it.centerY - name.centerY) }
                        ?.takeIf { kotlin.math.abs(it.centerY - name.centerY) < 320 }
                    val previewRaw = (previewEl?.rawText?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: previewEl?.text?.trim().takeUnless { it.isNullOrEmpty() }
                        ?: previewEl?.desc?.trim()).orEmpty()

                    if (subCompany.isBlank() || hr.contains("李女士") || hr == "李先生" || hr.contains("蔡女士") || hr.contains("叶女士")) {
                        val nodeSummary = nodes.take(12).joinToString("/") {
                            val id = it.resId?.substringAfterLast(':').orEmpty()
                            "${it.rawText.take(16)}@$id"
                        }.take(240)
                        zhaoDebug.add("智联行[$hr] 公司=[$subCompany] 职位=[$subJob] 预览=[${previewRaw.take(18)}] 节点=$nodeSummary")
                    }

                    val unread = unreadList.any {
                        it.centerY >= name.centerY - 8 && (nextY == null || it.centerY < nextY)
                    }
                    var ours = previewRaw.startsWith("你：") || previewRaw.startsWith("你:") ||
                        previewRaw.startsWith("我：") || previewRaw.startsWith("我:")
                    var preview = previewRaw
                    Regex("^\\[(已读|未读|送达|已回复|对方已读|新招呼)\\]\\s*").find(preview)?.let { m ->
                        ours = m.groupValues[1] in setOf("已读", "未读", "送达", "已回复", "对方已读")
                        preview = preview.removeRange(m.range).trim()
                    }
                    if (preview.startsWith("已发送附件简历") || preview.contains("附件简历已发送")) ours = true
                    preview = preview.removePrefix("你：").removePrefix("你:")
                        .removePrefix("我：").removePrefix("我:").trim()
                    val salary = candidateTexts
                        .firstOrNull { JobListParser.looksLikeSalary(it) && it.length <= 20 }
                        .orEmpty()
                    ScannedConversation(
                        hrName = hr,
                        company = sanitizeCompanyName(subCompany),
                        jobTitle = subJob,
                        preview = preview,
                        unread = unread,
                        previewIsOurs = ours,
                        salary = sanitizeJobText(salary),
                        timeText = candidateTexts.firstOrNull {
                            PlatformTimeParser.parse(it, System.currentTimeMillis()) != null
                        }.orEmpty(),
                    )
                }
                val normalized = normalize(result)
                if (normalized.isNotEmpty()) return normalized
            }

            // 兜底：只接受带“公司 | 职位”分隔符的行，避免把“15薪 · 12月8日发布”等元信息当成公司
            val rowsWithCompany = driver.listRows().filter { row ->
                row.any { it.contains("|") || it.contains("｜") }
            }
            val fromRows = normalize(ConversationListParser.parseRows(rowsWithCompany))
            if (fromRows.isNotEmpty()) return fromRows
            val elements = driver.allElements().filter { it.text.isNotBlank() }.sortedBy { it.centerY }
            val grouped = ArrayList<List<String>>()
            var current = ArrayList<String>()
            var anchor = -10000
            for (e in elements) {
                if (current.isEmpty() || kotlin.math.abs(e.centerY - anchor) <= 150) {
                    if (current.isEmpty()) anchor = e.centerY
                    if (current.lastOrNull() != e.text) current.add(e.text)
                } else {
                    grouped.add(current)
                    current = ArrayList<String>().apply { add(e.text) }
                    anchor = e.centerY
                }
            }
            if (current.isNotEmpty()) grouped.add(current)
            val groupedWithCompany = grouped.filter { row ->
                row.any { it.contains("|") || it.contains("｜") }
            }
            return normalize(ConversationListParser.parseRows(groupedWithCompany))
        }

        // 上次同步可能停在列表底部：先回顶部，确保每次读到完整列表
        repeat(4) {
            driver.swipeVertical(up = false)
            driver.sleep(180)
        }
        val all = LinkedHashMap<String, ScannedConversation>()
        var pages = 0
        var emptyScrolls = 0
        var lastSignature = ""
        val bottomMarkers = listOf(
            UiSelector(textContains = "没有更多"),
            UiSelector(textContains = "已经到底"),
            UiSelector(textContains = "到底了"),
        )
        while (pages < 80) {
            if (SyncProgressBus.cancelRequested) break
            val page = parseVisible()
            var added = 0
            for (c in page) {
                val key = c.hrName + "|" + c.company
                val prev = all[key]
                if (prev == null) {
                    all[key] = c
                    added++
                } else {
                    // 先扫到的无时间、后扫到有时间时补上，不保留空值
                    all[key] = ConversationListParser.mergeScanned(prev, c)
                }
            }
            pages++
            val signature = driver.allElements().filter { it.text.isNotBlank() }
                .map { it.text.trim() }.sorted().joinToString("\n")
            val samePage = signature == lastSignature
            lastSignature = signature
            com.jobmate.app.automation.SyncProgressBus.update(
                platform = "智联招聘",
                detail = "正在上滑读取全部会话…",
                pages = pages,
                conversations = all.size,
                companies = all.values.map { it.company.trim() }.filter { it.isNotBlank() }.distinct().size,
            )
            var atBottom = false
            for (marker in bottomMarkers) {
                if (driver.exists(marker)) {
                    atBottom = true
                    break
                }
            }
            if (atBottom) break
            if (added == 0 && samePage) emptyScrolls++ else emptyScrolls = 0
            if (emptyScrolls >= 3) break
            if (!driver.swipeVertical(up = true)) break
            driver.sleep(550)
        }
        com.jobmate.app.automation.ZhaopinScanDebug.lines = zhaoDebug.takeLast(12)
        return all.values.toList()
    }

    override suspend fun openConversation(driver: UiDriver, conv: Conversation): Boolean {
        lastOpenNotFound = false
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1100)
        if (!driver.waitAndClick(Sel.tabMsgs, 9000)) return false
        driver.sleep(800)
        // 追聊/发消息固定只在消息页「全部」分类下查找会话，不切换其他分类
        var allSelected = false
        val allCategory = automationSelectorList(
            Platform.ZHAOPIN, "zhaopin.all_category",
            UiSelector(text = "全部"),
            UiSelector(textStartsWith = "全部"),
        )
        for (attempt in 0 until 4) {
            val candidate = driver.findElements(allCategory.first(), 20) +
                driver.findElements(allCategory.last(), 20)
            val pick = candidate.distinctBy { it.left to it.top }.filter { el ->
                el.centerY < driver.screenHeight() * 45 / 100 && !el.text.contains("平台")
            }.minWithOrNull(compareBy({ it.centerY }, { it.centerX }))
            if (pick != null) {
                val clicked = driver.clickElement(pick)
                driver.sleep(600)
                if (clicked) {
                    allSelected = true
                    break
                }
            }
            driver.sleep(350)
        }
        if (!allSelected) return false
        repeat(4) {
            driver.swipeVertical(up = false)
            driver.sleep(150)
        }
        suspend fun findConv(): UiElement? =
            driver.findElements(UiSelector(text = conv.hrName), 3).firstOrNull()
                ?: driver.findElements(UiSelector(textContains = conv.hrName), 3).firstOrNull()
        var found = findConv()
        var waitTries = 0
        while (found == null && waitTries < 12) {
            driver.sleep(350)
            found = findConv()
            waitTries++
        }
        var tries = 0
        while (found == null && tries < 20) {
            if (!driver.swipeVertical(up = true)) break
            driver.sleep(450)
            found = findConv()
            tries++
        }
        if (found == null) {
            lastOpenNotFound = true
            return false
        }
        if (!driver.clickElement(found)) return false
        driver.sleep(1000)
        return driver.waitAny(listOf(editTextSelector()), 4500)
    }

    override suspend fun sendText(driver: UiDriver, conv: Conversation, text: String): Boolean =
        driver.sendChatMessage(text, Sel.send, preferPaste = false)
}
