package com.jobmate.app.core

import com.jobmate.app.automation.ApplyOutcome
import com.jobmate.app.automation.UiDriver
import com.jobmate.app.automation.UiElement
import com.jobmate.app.automation.UiSelector
import com.jobmate.app.automation.boss.BossAdapter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 用脚本化的 FakeDriver 模拟 BOSS直聘「列表 → 详情 → 聊天」界面，
 * 验证适配器流程（点击、输入、发送、返回列表）与状态判断。
 */
class BossAdapterFlowTest {

    private class FakeDriver : UiDriver {
        var screen = "list"
        var detailAction = "立即沟通"
        var ignoreBacks = 0
        val title = "Android开发工程师"
        var input = ""
        val sent = mutableListOf<String>()
        val clicks = mutableListOf<String>()
        private var elements: List<UiElement> = emptyList()

        private fun el(
            text: String, left: Int, top: Int, clickable: Boolean = false,
            className: String = "android.widget.TextView", resId: String? = null,
        ) = UiElement(
            text = text, className = className, clickable = clickable, resId = resId,
            left = left, top = top, right = left + 300, bottom = top + 80, packageName = PKG,
        )

        private fun rebuild() {
            elements = when (screen) {
                "list" -> listOf(
                    el(title, 60, 900, resId = "com.hpbr.bosszhipin:id/tv_position_name"),
                    el("职位", 400, 2350, clickable = true, resId = "com.hpbr.bosszhipin:id/tv_tab_1"),
                )
                "result" -> listOf(
                    el("筛选", 900, 400, clickable = true, resId = "com.hpbr.bosszhipin:id/filterBarRightTabView"),
                )
                "filter_panel" -> listOf(
                    el("10-20K", 100, 500, clickable = true),
                    el("本科", 100, 700, clickable = true),
                    el("3-5年", 100, 900, clickable = true),
                    el("确定", 900, 2200, clickable = true, resId = "com.hpbr.bosszhipin:id/tv_confirm"),
                )
                "list_cards" -> listOf(
                    el("Android开发工程师", 60, 900, resId = "com.hpbr.bosszhipin:id/tv_position_name"),
                    el("20-30K", 800, 900, resId = "com.hpbr.bosszhipin:id/tv_salary_statue"),
                    el("某某科技", 60, 960, resId = "com.hpbr.bosszhipin:id/tv_company_name"),
                    el("B轮", 300, 960),
                    el("100-499人", 420, 960),
                    el("3-5年", 60, 990),
                    el("本科", 200, 990),
                    el("双休", 320, 990),
                    el("张女士", 60, 1020, resId = "com.hpbr.bosszhipin:id/tv_employer"),
                    el("iOS开发工程师", 60, 1500, resId = "com.hpbr.bosszhipin:id/tv_position_name"),
                    el("15-20K", 800, 1500, resId = "com.hpbr.bosszhipin:id/tv_salary_statue"),
                    el("另一科技", 60, 1560, resId = "com.hpbr.bosszhipin:id/tv_company_name"),
                    el("李先生", 60, 1620, resId = "com.hpbr.bosszhipin:id/tv_employer"),
                )
                "detail" -> listOf(el(title, 60, 300), el(detailAction, 800, 2100, clickable = true))
                "chat" -> listOf(
                    el("张女士", 420, 60),
                    el("发送", 980, 2300, clickable = true),
                    el("", 100, 2300, clickable = true, className = "android.widget.EditText").copy(
                        text = input, right = 900, bottom = 2380,
                    ),
                )
                else -> emptyList()
            }
        }

        private fun matches(e: UiElement, s: UiSelector): Boolean {
            s.text?.let { if (!e.text.equals(it, ignoreCase = true)) return false }
            s.textContains?.let { if (!e.text.contains(it, ignoreCase = true)) return false }
            s.textStartsWith?.let { if (!e.text.startsWith(it, ignoreCase = true)) return false }
            s.desc?.let { if (!e.desc.equals(it, ignoreCase = true)) return false }
            s.descContains?.let { if (!e.desc.contains(it, ignoreCase = true)) return false }
            s.className?.let {
                val cn = e.className.orEmpty()
                if (!(cn == it || cn.endsWith(".$it"))) return false
            }
            s.clickable?.let { if (e.clickable != it) return false }
            s.resId?.let { if (e.resId != it) return false }
            return true
        }

        override suspend fun launchApp(packageName: String) = true
        override suspend fun waitFor(selector: UiSelector, timeoutMs: Long) = exists(selector)
        override suspend fun findElements(selector: UiSelector, limit: Int): List<UiElement> {
            rebuild()
            return elements.filter { matches(it, selector) }.drop(selector.index).take(limit)
        }
        override suspend fun listRows(): List<List<String>> = emptyList()
        override suspend fun allElements(): List<UiElement> { rebuild(); return elements }
        override suspend fun clickElement(element: UiElement): Boolean {
            rebuild()
            clicks.add(element.text.ifEmpty { element.className.orEmpty() })
            when {
                element.resId?.endsWith("filterBarRightTabView") == true && screen == "result" -> screen = "filter_panel"
                element.text == "确定" && screen == "filter_panel" -> screen = "result"
                element.text == title && screen == "list" -> screen = "detail"
                element.text == "立即沟通" && screen == "detail" -> screen = "chat"
                element.text == "发送" && screen == "chat" -> {
                    if (input.isNotBlank()) {
                        sent.add(input)
                        input = ""
                    }
                }
            }
            return true
        }
        override suspend fun typeElement(element: UiElement, text: String, submit: Boolean): Boolean {
            if (element.className?.endsWith("EditText") != true) return false
            input = text
            return true
        }
        override suspend fun imeEnter() = false
        override suspend fun pressBack(): Boolean {
            if (ignoreBacks > 0) {
                ignoreBacks--
                return true
            }
            screen = when (screen) { "chat" -> "detail"; "detail" -> "list"; else -> "list" }
            return true
        }
        override suspend fun scrollForward() = false
        override suspend fun scrollBackward() = false
        override suspend fun screenWidth() = 1080
        override suspend fun screenHeight() = 2400
        override suspend fun currentPackage() = PKG
        override suspend fun sleep(ms: Long) = Unit

        companion object { const val PKG = "com.hpbr.bosszhipin" }
    }

    private val job = JobCard(title = "Android开发工程师", company = "某某科技", salary = "20-30K")

    @Test
    fun applyGreetAndSendFlow() = runBlocking {
        val driver = FakeDriver()
        val adapter = BossAdapter()
        val greeting = "您好，我对贵公司的Android开发岗位很感兴趣，期待沟通。"
        val result = adapter.applyAndGreet(driver, job, greeting)
        assertEquals(ApplyOutcome.APPLIED, result.outcome)
        assertTrue(result.greetingSent)
        assertEquals("张女士", result.hrName)
        assertEquals(listOf(greeting), driver.sent)
        assertEquals("list", driver.screen)
        assertTrue(driver.clicks.contains("立即沟通"))
    }

    @Test
    fun alreadyCommunicatedJobIsSkipped() = runBlocking {
        val driver = FakeDriver()
        driver.detailAction = "已沟通"
        val result = BossAdapter().applyAndGreet(driver, job, "您好")
        assertEquals(ApplyOutcome.ALREADY, result.outcome)
        assertTrue(driver.sent.isEmpty())
        assertEquals("list", driver.screen)
    }

    @Test
    fun missingJobTitleFailsWithoutSideEffects() = runBlocking {
        val driver = FakeDriver()
        val result = BossAdapter().applyAndGreet(driver, job.copy(title = "不存在的职位"), "您好")
        assertEquals(ApplyOutcome.FAILED, result.outcome)
        assertTrue(driver.sent.isEmpty())
        assertEquals("list", driver.screen)
    }

    @Test
    fun applySearchFiltersSelectsOptionsAndConfirms() = runBlocking {
        val driver = FakeDriver()
        driver.screen = "result"
        val profile = FilterProfile(
            name = "t", platform = Platform.BOSS, salaryMinK = 10, salaryMaxK = 15,
            education = "本科", experience = "3-5年",
        )
        val warnings = BossAdapter().applySearchFilters(driver, profile)
        assertTrue(warnings.isEmpty())
        assertEquals("result", driver.screen)
        assertTrue(driver.clicks.contains("10-20K"))
        assertTrue(driver.clicks.contains("本科"))
        assertTrue(driver.clicks.contains("3-5年"))
    }

    @Test
    fun applySearchFiltersReportsMissingOptions() = runBlocking {
        val driver = FakeDriver()
        driver.screen = "result"
        val profile = FilterProfile(
            name = "t", platform = Platform.BOSS, salaryMinK = 10, salaryMaxK = 15,
            education = "博士",
        )
        val warnings = BossAdapter().applySearchFilters(driver, profile)
        assertTrue(warnings.any { it.contains("学历") && it.contains("博士") })
        assertEquals("result", driver.screen)
    }

    @Test
    fun scanJobsReadsCardsByStableIds() = runBlocking {
        val driver = FakeDriver()
        driver.screen = "list_cards"
        val jobs = BossAdapter().scanJobs(driver)
        assertEquals(2, jobs.size)
        assertEquals("Android开发工程师", jobs[0].title)
        assertEquals("20-30K", jobs[0].salary)
        assertEquals("某某科技", jobs[0].company)
        // tags 只取标签行小标签，HR（张女士）与公司信息（B轮/规模）不进 tags
        assertEquals(listOf("3-5年", "本科", "双休"), jobs[0].tags)
        assertEquals(emptyList<String>(), jobs[1].tags)
        assertEquals("iOS开发工程师", jobs[1].title)
        assertEquals("另一科技", jobs[1].company)
    }

    @Test
    fun blankGreetingStillAppliesWithoutSending() = runBlocking {
        val driver = FakeDriver()
        val result = BossAdapter().applyAndGreet(driver, job, "")
        assertEquals(ApplyOutcome.APPLIED, result.outcome)
        assertTrue(!result.greetingSent)
        assertTrue(driver.sent.isEmpty())
        assertEquals("list", driver.screen)
    }

    @Test
    fun greetingExitSurvivesKeyboardAndPopupSwallowingBack() = runBlocking {
        val driver = FakeDriver()
        driver.ignoreBacks = 4 // 模拟输入法、发送提示或弹窗暂时吃掉返回键
        val result = BossAdapter().applyAndGreet(driver, job, "您好")
        assertEquals(ApplyOutcome.APPLIED, result.outcome)
        assertTrue(result.greetingSent)
        assertEquals("list", driver.screen)
        assertEquals("", result.message)
    }
}
