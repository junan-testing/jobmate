package com.jobmate.app.automation.boss

import com.jobmate.app.automation.ApplyOutcome
import com.jobmate.app.automation.ApplyResult
import com.jobmate.app.automation.AutomationCancelledException
import com.jobmate.app.automation.AutomationException
import com.jobmate.app.automation.PlatformAdapter
import com.jobmate.app.automation.SyncProgressBus
import com.jobmate.app.core.ScannedConversation
import com.jobmate.app.automation.UiDriver
import com.jobmate.app.automation.UiElement
import com.jobmate.app.automation.UiSelector
import com.jobmate.app.automation.automationSelector
import com.jobmate.app.automation.automationSelectorList
import com.jobmate.app.automation.clickAny
import com.jobmate.app.automation.editTextSelector
import com.jobmate.app.automation.findLastEdit
import com.jobmate.app.automation.pickHrName
import com.jobmate.app.automation.pickOptionByText
import com.jobmate.app.automation.typeSearchKeyword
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
import com.jobmate.app.core.Platform
import com.jobmate.app.core.splitFilterTags
import com.jobmate.app.core.splitFilterValues

/**
 * BOSS直聘求职端适配器。
 * 选择器以中文文案为主（不依赖易变的 resource-id），平台改版后优先校准本文件。
 */
class BossAdapter : PlatformAdapter {

    override val platform: Platform = Platform.BOSS
    @Volatile private var lastOpenNotFound = false

    override fun lastConversationNotFound(): Boolean = lastOpenNotFound

    private object Sel {
        private fun list(key: String, vararg defaults: UiSelector) =
            automationSelectorList(Platform.BOSS, key, *defaults)

        private fun one(key: String, default: UiSelector) =
            automationSelector(Platform.BOSS, key, default)

        // 截图确认底部顺序：职位 / 发现 / 消息 / 我的；静态 XML 中 tv_tab_1/2 文案可能动态互换，故用文字优先
        val tabJobs get() = list("boss.tab_jobs", UiSelector(text = "职位"), UiSelector(text = "找工作"), UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_1"))
        val tabMsgs get() = list("boss.tab_msgs", UiSelector(text = "消息"), UiSelector(text = "沟通"), UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_3"))
        val tabMe get() = list("boss.tab_me", UiSelector(text = "我的"), UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_4"))
        val searchEntry get() = list(
            "boss.search_entry",
            UiSelector(textStartsWith = "搜索"), UiSelector(textContains = "搜索职位"), UiSelector(textContains = "搜索公司"),
            UiSelector(desc = "搜索"), UiSelector(descContains = "搜索"),
        )
        val searchSubmit get() = list("boss.search_submit", UiSelector(text = "搜索"), UiSelector(desc = "搜索"))
        val applyNow get() = list(
            "boss.apply_now",
            UiSelector(resId = "com.hpbr.bosszhipin:id/btn_action"),
            UiSelector(resId = "com.hpbr.bosszhipin:id/btn_confirm"),
            UiSelector(text = "立即沟通"),
            UiSelector(textContains = "立即沟通"),
        )
        val continueChat get() = list("boss.continue_chat", UiSelector(text = "继续沟通"), UiSelector(text = "已沟通"))
        val dialogOk get() = list(
            "boss.dialog_ok",
            UiSelector(resId = "com.hpbr.bosszhipin:id/btn_confirm"),
            UiSelector(text = "确定"),
            UiSelector(text = "确认"),
            UiSelector(text = "继续沟通"),
        )
        val chatInputId get() = one("boss.chat_input", UiSelector(resId = "com.hpbr.bosszhipin:id/editText_with_scrollbar"))
        val send get() = list("boss.send", UiSelector(text = "发送"), UiSelector(desc = "发送"))
        val settings get() = list("boss.settings", UiSelector(text = "设置"))
        val switchAccount get() = list("boss.switch_account", UiSelector(text = "切换账号"), UiSelector(textContains = "切换账号"))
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
            throw AutomationException("BOSS直聘：未找到底部“我的”标签（当前包名=${driver.currentPackage()}，文本=${texts.take(12).joinToString("/")}）")
        }
        driver.sleep(900)
        if (driver.isLoginPageSafe()) return null
        val name = driver.readProfileName()
        if (name.isBlank()) {
            val texts = driver.allElements().map { it.text }.filter { it.isNotBlank() }
            throw AutomationException("BOSS直聘：未识别到昵称（当前包名=${driver.currentPackage()}，元素=${driver.allElements().size}，文本=${texts.take(30).joinToString("/")}）")
        }
        return name
    }

    private suspend fun UiDriver.isLoginPageSafe(): Boolean =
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
        val now = detectAccountName(driver)
        return now == account.nickname
    }

    override suspend fun openSearch(driver: UiDriver, keyword: String, shouldCancel: () -> Boolean) {
        if (shouldCancel()) throw AutomationCancelledException()
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1200)
        driver.waitAndClick(Sel.tabJobs, 9000)
        driver.sleep(700)
        if (shouldCancel()) throw AutomationCancelledException()
        if (!driver.waitAndClick(Sel.searchEntry, 2500)) {
            // BOSS 职位页右上角是只有图标的放大镜（无文本/描述），按比例点击兜底
            driver.tapAtFraction(0.92f, 0.089f)
            driver.sleep(800)
            if (driver.findElements(UiSelector(className = "EditText"), 1).isEmpty()) {
                throw AutomationException("BOSS直聘：未找到搜索入口，请在「选择器校准」中调整")
            }
        }
        driver.sleep(700)
        if (shouldCancel()) throw AutomationCancelledException()
        if (keyword.isNotBlank()) {
            // 点击聚焦→输入→回读校验，失败在当前页重试（BUG-036）
            if (!driver.typeSearchKeyword(keyword, shouldCancel)) {
                throw AutomationException("BOSS直聘：搜索词输入失败")
            }
            driver.sleep(300)
            if (!driver.clickAny(Sel.searchSubmit, 700)) {
                driver.imeEnter()
            }
            driver.sleep(1600)
        }
    }

    override suspend fun applySearchFilters(driver: UiDriver, profile: FilterProfile, shouldCancel: () -> Boolean): List<String> {
        val warnings = ArrayList<String>()
        if (profile.city.isNotBlank() &&
            driver.findElements(UiSelector(text = profile.city.trim()), 1).isEmpty()
        ) {
            warnings.add("城市=${profile.city}（请在平台顶部手动切换）")
        }
        val salary = com.jobmate.app.core.FilterCatalog.resolveSalaryLabel(profile.platform, profile.salaryLabel, profile.salaryMinK, profile.salaryMaxK)
        val fields = ArrayList<Pair<String, String>>()
        fun add(section: String, value: String) {
            if (value.isNotBlank()) fields.add(section to value.trim())
        }
        add("薪资", salary)
        // 多选字段保存值为顿号拼接，逐个点击选项；薪资/BOSS活跃为单选
        splitFilterValues(profile.experience).forEach { add("经验", it) }
        splitFilterValues(profile.education).forEach { add("学历", it) }
        splitFilterValues(profile.companySize).forEach { add("公司规模", it) }
        add("行业", profile.industry)
        splitFilterValues(profile.financing).forEach { add("融资", it) }
        add("BOSS活跃", profile.activeStatus)
        splitFilterTags(profile.extra).forEach { add("福利待遇", it) }
        splitFilterTags(profile.extraTags).forEach { add("", it) }
        if (fields.isEmpty()) return warnings

        // 真机确认：filterBarRightTabView 是右侧“职位”分类入口，不是筛选；必须按文字“筛选”进入筛选页
        val entry = automationSelectorList(Platform.BOSS, "boss.filter_entry", UiSelector(text = "筛选"))
        if (!driver.waitAndClick(entry, 2500)) throw AutomationException("BOSS直聘：未找到筛选入口")
        val clearSel = automationSelector(Platform.BOSS, "boss.filter_clear", UiSelector(text = "清除"))
        driver.waitAny(listOf(clearSel, UiSelector(text = "确定")), 5000)
        driver.sleep(400)
        // 清空上次筛选，确保与任务方案一致
        if (driver.exists(clearSel)) {
            driver.click(clearSel)
            driver.sleep(500)
        }
        for ((section, value) in fields) {
            if (shouldCancel()) throw AutomationCancelledException()
            if (section.isNotBlank()) {
                driver.clickLeftNav(section)
                driver.sleep(350)
            }
            if (!driver.pickOptionByText(value, shouldCancel)) {
                warnings.add("${section.ifBlank { "标签" }}=$value")
            }
        }
        val confirm = automationSelectorList(
            Platform.BOSS, "boss.filter_confirm",
            UiSelector(resId = "com.hpbr.bosszhipin:id/tv_confirm"),
            UiSelector(text = "确定"),
        )
        if (!driver.clickAny(confirm, 1500)) {
            driver.pressBack()
            driver.sleep(600)
        }
        driver.sleep(900)
        return warnings
    }

    override suspend fun scanJobs(driver: UiDriver): List<JobCard> {
        // 优先使用逆向确认的 resource-id
        val titles = driver.findElements(
            automationSelector(
                Platform.BOSS, "boss.position_title",
                UiSelector(resId = "com.hpbr.bosszhipin:id/tv_position_name"),
            ),
            50,
        )
        if (titles.isNotEmpty()) {
            val salaries = driver.findElements(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_salary_statue"), 50)
            val companies = driver.findElements(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_company_name"), 50)
            val employers = driver.findElements(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_employer"), 50)
            fun pickElement(list: List<UiElement>, index: Int, y: Int): UiElement? {
                if (list.size == titles.size) return list[index]
                return list.minByOrNull { kotlin.math.abs(it.centerY - y) }
                    ?.takeIf { kotlin.math.abs(it.centerY - y) < 420 }
            }
            // 标签行（经验/学历/福利/技能小标签）没有已知 resource-id：
            // 取公司行与 HR 行（tv_employer）之间、按坐标排序的文本，再用解析器截断规则过滤。
            // 此前 tags 只放了 HR 文本，标签黑名单查不到真正的标签。
            val allElements = driver.allElements()
            val cards = titles.mapIndexed { index, title ->
                val companyEl = pickElement(companies, index, title.centerY)
                val employerEl = pickElement(employers, index, title.centerY)
                val nextTitleY = titles.getOrNull(index + 1)?.centerY ?: Int.MAX_VALUE
                val tagTopY = companyEl?.centerY ?: title.centerY
                val tagBottomY = employerEl?.centerY?.takeIf { it > tagTopY } ?: nextTitleY
                val knownTexts = setOf(
                    title.text.trim(),
                    pickElement(salaries, index, title.centerY)?.text?.trim().orEmpty(),
                    companyEl?.text?.trim().orEmpty(),
                    employerEl?.text?.trim().orEmpty(),
                )
                val tagTexts = allElements
                    .filter { el ->
                        el.text.isNotBlank() && el.centerY > tagTopY && el.centerY < tagBottomY &&
                            el.text.trim() !in knownTexts
                    }
                    .sortedWith(compareBy({ it.centerY }, { it.centerX }))
                    .map { it.text.trim() }
                JobCard(
                    title = title.text.trim(),
                    company = companyEl?.text?.trim().orEmpty(),
                    salary = pickElement(salaries, index, title.centerY)?.text?.trim().orEmpty(),
                    tags = JobListParser.extractTags(tagTexts),
                )
            }.filter { it.title.isNotBlank() }
            if (cards.isNotEmpty()) {
                return cards.distinctBy { it.key }
            }
        }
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
        suspend fun findTitle(): com.jobmate.app.automation.UiElement? =
            driver.findElements(UiSelector(text = job.title), 2).firstOrNull()
                ?: driver.findElements(UiSelector(textContains = job.title), 2).firstOrNull()

        var title = findTitle()
        if (title == null) {
            // 上一次投递后列表滚动位置可能变化：先回顶部再往下逐屏找
            repeat(4) {
                if (shouldCancel()) return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未打开职位")
                if (title == null) {
                    driver.scrollBackward()
                    driver.sleep(400)
                    title = findTitle()
                }
            }
            repeat(6) {
                if (shouldCancel()) return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未打开职位")
                if (title == null) {
                    driver.scrollForward()
                    driver.sleep(400)
                    title = findTitle()
                }
            }
        }
        if (title == null) return ApplyResult(ApplyOutcome.FAILED, message = "列表中未找到职位：${job.title}")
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

        // 详情页已显示「已沟通」时无需再次投递
        if (driver.exists(UiSelector(text = "已沟通")) || driver.exists(UiSelector(textContains = "沟通过"))) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.ALREADY, hrName = pickHrName(job.tags))
        }

        val applyVisible = driver.waitAny(Sel.applyNow, 3500)
        if (!applyVisible) {
            if (driver.exists(Sel.continueChat.first()) || driver.exists(Sel.continueChat[1])) {
                driver.pressBack()
                driver.sleep(500)
                return ApplyResult(ApplyOutcome.ALREADY, hrName = pickHrName(job.tags))
            }
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.FAILED, message = "未找到沟通按钮")
        }

        if (shouldCancel()) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停，未投递")
        }
        driver.clickAny(Sel.applyNow, 800)
        driver.sleep(1000)
        driver.clickAny(Sel.dialogOk, 900)
        driver.sleep(600)

        // 已在聊天页：输入框可用
        if (!driver.waitAny(listOf(Sel.chatInputId, editTextSelector()), 4500)) {
            driver.pressBack()
            driver.sleep(500)
            return ApplyResult(ApplyOutcome.FAILED, message = "未进入聊天页")
        }
        val hrName = pickHrName(job.tags).ifBlank { driver.readTopName() }
        var greetingSent = false
        // 已点「立即沟通」即已建立沟通；暂停只阻止发送话术，投递如实记录
        val pausedBeforeSend = shouldCancel()
        if (greeting.isNotBlank() && !pausedBeforeSend) {
            greetingSent = driver.sendChatMessage(greeting, Sel.send, 0.92f to 0.62f, shouldCancel = shouldCancel)
        }
        // 打招呼后必须验证已经真正回到职位列表（含底部“职位”标签）；
        // 输入法、发送提示或弹窗可能吃掉返回键，不能按固定次数返回后就当作已退出聊天页。
        driver.sleep(250)
        val leftChat = exitChatToJobList(driver)
        return ApplyResult(
            outcome = ApplyOutcome.APPLIED,
            hrName = hrName,
            greetingSent = greetingSent,
            message = when {
                pausedBeforeSend -> "已投递，已暂停，未发送打招呼"
                !leftChat && greetingSent -> "已投递，但未能自动返回职位列表"
                !leftChat -> "已投递，打招呼发送未确认，且未能自动返回职位列表"
                !greetingSent -> "已投递，打招呼发送未确认"
                else -> ""
            },
        )
    }

    /** 聊天页输入框在屏幕下半部；职位页顶部搜索框也是 EditText，不能按 EditText 直接判定聊天页。 */
    private suspend fun isChatPage(driver: UiDriver): Boolean {
        if (driver.exists(Sel.chatInputId)) return true
        val h = driver.screenHeight().coerceAtLeast(1)
        return driver.findElements(editTextSelector(), 6)
            .any { it.centerY > h * 55 / 100 }
    }

    private suspend fun onJobList(driver: UiDriver): Boolean {
        val hasJobsTab = driver.findElements(UiSelector(text = "职位"), 1).isNotEmpty() ||
            driver.exists(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_1"))
        if (!hasJobsTab) return false
        // 聊天页、消息页或职位详情页不能算职位列表
        if (isChatPage(driver)) return false
        if (driver.exists(UiSelector(text = "立即沟通")) ||
            driver.exists(UiSelector(text = "继续沟通")) ||
            driver.exists(UiSelector(text = "已沟通"))
        ) return false
        return driver.findElements(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_position_name"), 1).isNotEmpty() ||
            driver.exists(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_salary_statue")) ||
            driver.exists(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_company_name")) ||
            driver.exists(UiSelector(text = "推荐")) ||
            driver.exists(UiSelector(text = "最新")) ||
            driver.exists(UiSelector(text = "附近"))
    }

    private suspend fun waitForJobList(driver: UiDriver, timeoutMs: Long): Boolean {
        var waited = 0L
        while (waited < timeoutMs) {
            if (onJobList(driver)) return true
            driver.sleep(180)
            waited += 180
        }
        return onJobList(driver)
    }

    private suspend fun exitChatToJobList(driver: UiDriver): Boolean {
        var guard = 0
        while (guard < 10) {
            if (driver.currentPackage() != platform.packageName) {
                driver.launchApp(platform.packageName)
                driver.waitForPackage(platform.packageName, 6000)
                driver.sleep(700)
            }
            if (waitForJobList(driver, 500)) return true
            val inChat = isChatPage(driver)
            val inDetail = driver.exists(UiSelector(text = "立即沟通")) ||
                driver.exists(UiSelector(text = "继续沟通")) ||
                driver.exists(UiSelector(text = "已沟通"))
            val mainTabs = driver.findElements(UiSelector(text = "职位"), 1).isNotEmpty() ||
                driver.exists(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_1"))
            if (mainTabs && !inChat && !inDetail) {
                // 已经回到主界面：直接点底部「职位」回职位页，避免继续按返回把应用退出去
                if (waitForJobList(driver, 1800)) return true
                driver.clickAny(Sel.tabJobs, 1500)
                driver.sleep(700)
                if (waitForJobList(driver, 2500)) return true
                break
            }
            driver.pressBack()
            driver.sleep(500)
            guard++
            if (waitForJobList(driver, 1500)) return true
        }
        if (waitForJobList(driver, 1000)) return true
        // 兜底离开聊天页：切到职位页签（可能回到推荐列表，由引擎后续重新搜索）
        recoverToJobList(driver)
        return waitForJobList(driver, 2000)
    }

    override suspend fun recoverToJobList(driver: UiDriver): Boolean {
        if (driver.currentPackage() != platform.packageName) {
            driver.launchApp(platform.packageName)
            driver.waitForPackage(platform.packageName, 8000)
            driver.sleep(900)
        }
        var backs = 0
        while (backs < 6) {
            val inChat = isChatPage(driver)
            val inDetail = driver.exists(UiSelector(text = "立即沟通")) ||
                driver.exists(UiSelector(text = "继续沟通")) ||
                driver.exists(UiSelector(text = "已沟通"))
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
            !driver.exists(UiSelector(text = "职位")) &&
            !driver.exists(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_1"))) {
            driver.pressBack()
            driver.sleep(450)
            guard++
        }
        if (driver.findElements(UiSelector(text = "我的"), 1).isEmpty() &&
            driver.findElements(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_tab_4"), 1).isEmpty()) {
            driver.launchApp(platform.packageName)
            driver.waitForPackage(platform.packageName, 8000)
            driver.sleep(900)
        }
        val clicked = driver.clickAny(Sel.tabJobs, 2500)
        driver.sleep(800)
        return clicked ||
            driver.exists(UiSelector(resId = "com.hpbr.bosszhipin:id/tv_position_name")) ||
            driver.exists(UiSelector(textStartsWith = "搜索")) ||
            driver.exists(UiSelector(textContains = "搜索职位")) ||
            driver.exists(UiSelector(descContains = "搜索"))
    }

    override suspend fun scanConversations(driver: UiDriver): List<ScannedConversation> {
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(1100)
        if (!driver.waitAndClick(Sel.tabMsgs, 9000)) throw AutomationException("BOSS直聘：未能打开消息页（找不到底部“消息”）")
        driver.sleep(1200)
        // 如果仍停留在“我的”页，重试一次
        if (driver.exists(UiSelector(text = "在线简历")) || driver.exists(UiSelector(text = "常用功能"))) {
            if (!driver.waitAndClick(Sel.tabMsgs, 5000)) throw AutomationException("BOSS直聘：仍停留在“我的”页，未能切到消息页")
            driver.sleep(1200)
        }

        suspend fun parseVisible(): List<ScannedConversation> {
            val elements = driver.allElements()
            // 当前版本每条会话是一个完整文本节点（姓名 · 公司 | 职位 · 薪资 · 状态 · 预览），
            // 优先按整行解析，避免按纵坐标拼字段时把相邻行的公司错配给另一个 HR。
            // 整行文案不含时间，时间是独立节点：按纵坐标把时间节点关联回对应行，
            // 否则 timeText 为空、同步会把日期写成同步时刻（BUG-032）。
            val mergedLines = ConversationListParser.parseMergedWithTimes(
                elements.map { ConversationListParser.PositionedText(it.text, it.top, it.bottom) },
            )
            if (mergedLines.isNotEmpty()) {
                return mergedLines
            }
            val rows = driver.listRows()
            val fromRows = ConversationListParser.parseRows(rows)
            // BOSS 消息页的无障碍节点把每行拆成多个字段（姓名/公司|职位/薪资/时间/状态/预览各占一个节点），
            // 按屏幕纵坐标把节点聚成“行”再解析。
            val grouped = ArrayList<List<String>>()
            val sorted = elements.filter { it.text.isNotBlank() }.sortedBy { it.centerY }
            var current = ArrayList<String>()
            var anchor = -10000
            for (e in sorted) {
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
            val fromFields = ConversationListParser.parseBossFieldRows(grouped)
            return (fromFields + fromRows).distinctBy { it.hrName + "|" + it.company }
        }

        // 只同步聊天列表的「全部」分类，不切换其他分类
        repeat(6) {
            driver.swipeVertical(up = false)
            driver.sleep(160)
        }
        var allSelected = false
        for (attempt in 0 until 3) {
            val candidate = driver.findElements(
                automationSelector(Platform.BOSS, "boss.all_category", UiSelector(textStartsWith = "全部")),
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
        if (!allSelected) throw AutomationException("BOSS直聘：未找到「全部」会话分类")
        repeat(4) {
            driver.swipeVertical(up = false)
            driver.sleep(160)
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
                platform = "BOSS直聘",
                detail = "正在读取「全部」分类（第 $pages 页）…",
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
            driver.sleep(650)
        }
        return all.values.toList()
    }

    override suspend fun openConversation(driver: UiDriver, conv: Conversation): Boolean {
        lastOpenNotFound = false
        driver.launchApp(platform.packageName)
        driver.waitForPackage(platform.packageName, 8000)
        driver.sleep(900)
        // 退出当前聊天/搜索结果页，回到带底部标签的主页面
        var guard = 0
        while (guard < 6 && driver.findElements(UiSelector(text = "职位"), 1).isEmpty()) {
            driver.pressBack()
            driver.sleep(450)
            guard++
            if (driver.currentPackage() != platform.packageName) {
                driver.launchApp(platform.packageName)
                driver.waitForPackage(platform.packageName, 8000)
                driver.sleep(700)
            }
        }
        if (!driver.waitAndClick(Sel.tabMsgs, 9000)) return false
        driver.sleep(800)
        // 不点击任何分类标签：先回到列表顶部露出搜索框，再用消息页自带搜索查找
        // 当前会话可能停在很靠下的位置（会话多时页面很长），必须一直回到列表顶部再重新查找
        var previousSignature = ""
        var topTries = 0
        while (topTries < 40) {
            val signature = driver.allElements().filter { it.text.isNotBlank() }
                .map { it.text }.sorted().joinToString("\n")
            if (signature == previousSignature) break
            previousSignature = signature
            if (!driver.scrollBackward()) break
            driver.sleep(200)
            topTries++
        }
        val name = conv.hrName.trim()
        if (name.isEmpty()) return false
        // 1. 先打开搜索框并搜索 HR 姓名
        var searchEntry = driver.findElements(UiSelector(className = "EditText"), 6).firstOrNull()
        if (searchEntry == null) {
            // 搜索入口不是 EditText 时，轻点聊天页顶部搜索区域打开搜索页
            driver.tapAtFraction(0.5f, 0.095f)
            driver.sleep(700)
            searchEntry = driver.findElements(UiSelector(className = "EditText"), 6).firstOrNull()
        }
        if (searchEntry == null) return false
        if (!driver.clickElement(searchEntry)) return false
        driver.sleep(650)
        val searchInput = driver.findElements(UiSelector(className = "EditText"), 6).firstOrNull()
            ?: return false
        var typed = driver.typeElement(searchInput, name, submit = true)
        if (!typed) {
            val again = driver.findElements(UiSelector(className = "EditText"), 6).firstOrNull()
                ?: return false
            typed = driver.typeElement(again, name, submit = true)
        }
        if (!typed) return false
        driver.sleep(900)
        // 2. 搜索 HR 姓名后，必须再核对公司名称一致才进入会话，避免同名 HR 错配
        val companyKey = conv.company.trim().removeSuffix("...").removeSuffix("…").take(6)
        var result: UiElement? = null
        var tries = 0
        while (result == null && tries < 8) {
            val candidates = driver.findElements(UiSelector(textContains = name), 20)
                .filter { el ->
                    val cls = el.className.orEmpty()
                    !cls.contains("EditText") &&
                        (el.text.contains(name) || el.desc.contains(name))
                }
            result = if (companyKey.length >= 2) {
                candidates.firstOrNull { el ->
                    el.text.contains(companyKey) || el.desc.contains(companyKey)
                }
            } else {
                candidates.firstOrNull()
            }
            if (result == null) {
                driver.sleep(400)
                tries++
            }
        }
        if (result == null) {
            lastOpenNotFound = true
            return false
        }
        if (!driver.clickElement(result)) return false
        driver.sleep(1000)
        return driver.waitAny(listOf(Sel.chatInputId, editTextSelector()), 4500)
    }

    override suspend fun sendText(driver: UiDriver, conv: Conversation, text: String): Boolean =
        driver.sendChatMessage(text, Sel.send, 0.92f to 0.62f)
}
