package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import kotlin.random.Random

class TemplateRendererTest {

    @Test
    fun replacesKnownVariables() {
        val text = TemplateRenderer.render(
            "您好，我对{岗位}很感兴趣，我是{姓名}。",
            jobTitle = "Android 开发", name = "刘先生",
        )
        assertEquals("您好，我对Android 开发很感兴趣，我是刘先生。", text)
    }

    @Test
    fun companyVariableNoLongerReplaced() {
        // 内置 {公司} 已删除：无自定义变量时原样保留
        assertEquals("您好，{公司}的测试", TemplateRenderer.render("您好，{公司}的{岗位}", jobTitle = "测试"))
        // 用户自建同名自定义变量不受影响，按自定义变量替换
        assertEquals(
            "您好，某某科技的测试",
            TemplateRenderer.render("您好，{公司}的{岗位}", jobTitle = "测试", extraVars = mapOf("公司" to "某某科技")),
        )
    }

    @Test
    fun stripCompanyVariableKeepsSentencesFluent() {
        assertEquals(
            "您好，看到您在招{岗位}，我的经历比较匹配，很期待有机会和您沟通，谢谢！",
            TemplateRenderer.stripCompanyVariable("您好，看到{公司}在招{岗位}，我的经历比较匹配，很期待有机会和您沟通，谢谢！"),
        )
        assertEquals(
            "您好，我想应聘{岗位}职位，我的简历与岗位要求较为匹配，期待您的回复。",
            TemplateRenderer.stripCompanyVariable("您好，我想应聘{公司}的{岗位}职位，我的简历与岗位要求较为匹配，期待您的回复。"),
        )
        assertEquals(
            "您好，看到{岗位}职位，我的经历比较匹配，方便聊聊吗？",
            TemplateRenderer.stripCompanyVariable("您好，看到{公司}的{岗位}职位，我的经历比较匹配，方便聊聊吗？"),
        )
        assertEquals(
            "您好，打扰一下，想确认{岗位}是否还在招聘，期待您的回复。",
            TemplateRenderer.stripCompanyVariable("您好，打扰一下，想确认{公司}的{岗位}是否还在招聘，期待您的回复。"),
        )
        assertEquals("您好，我对{岗位}很感兴趣", TemplateRenderer.stripCompanyVariable("您好，我对{公司}的{岗位}很感兴趣"))
        assertEquals("您好，。", TemplateRenderer.stripCompanyVariable("您好，{公司}。"))
        assertEquals("没有变量的文本", TemplateRenderer.stripCompanyVariable("没有变量的文本"))
    }

    @Test
    fun unknownVariablesAreKept() {
        assertEquals("薪资{薪资}，岗位测试", TemplateRenderer.render("薪资{薪资}，岗位{岗位}", jobTitle = "测试"))
    }

    @Test
    fun missingValuesBecomeEmpty() {
        assertEquals("您好，。", TemplateRenderer.render("您好，{岗位}。"))
    }

    @Test
    fun rendersForJobAndConversation() {
        val job = JobCard(title = "后端开发", company = "A公司", salary = "20-30K")
        assertEquals("投递后端开发", TemplateRenderer.renderForJob("投递{岗位}", job))
        val conv = Conversation(accountId = 1, platform = Platform.BOSS, hrName = "张女士", company = "B公司", jobTitle = "前端开发")
        assertEquals("前端开发", TemplateRenderer.renderForConversation("{岗位}", conv))
    }
}

class JobFilterTest {

    private val task = Task(
        accountId = 1, name = "t", excludeCompanies = "某某人力|黑名单公司",
    )
    private val blockWords = listOf("销售", "外包", "实习")

    @Test
    fun splitsTermsDeduplicated() {
        assertEquals(listOf("销售", "外包", "实习", "abc"), JobFilter.splitTerms("销售\n外包，实习; 销售 ；abc"))
    }

    @Test
    fun excludesByKeywordInTitleOrCompanyOrTags() {
        assertTrue(JobFilter.isExcluded(JobCard(title = "销售代表", company = "A"), task, blockWords))
        assertTrue(JobFilter.isExcluded(JobCard(title = "开发", company = "A", tags = listOf("外包")), task, blockWords))
        assertFalse(JobFilter.isExcluded(JobCard(title = "Android 开发", company = "正规科技", tags = listOf("双休")), task, blockWords))
    }

    @Test
    fun excludesByCompany() {
        assertTrue(JobFilter.isExcluded(JobCard(title = "开发", company = "某某人力资源有限公司"), task))
        assertFalse(JobFilter.accept(JobCard(title = "开发", company = "某某人力"), task))
    }

    @Test
    fun matchesKeywordFunction() {
        val job = JobCard(title = "Android 开发工程师", company = "某某科技")
        assertTrue(JobFilter.matchesKeyword(job, "android"))
        assertTrue(JobFilter.matchesKeyword(job, ""))
        assertFalse(JobFilter.matchesKeyword(job, "前端"))
    }
}

class LoopMathTest {

    @Test
    fun nextDelayStaysInRange() {
        val random = Random(42)
        repeat(100) {
            val d = LoopMath.nextDelay(8000, 20000, random)
            assertTrue(d in 8000..20000)
        }
    }

    @Test
    fun nextDelayHandlesInvalidBounds() {
        assertEquals(5000L, LoopMath.nextDelay(5000, 5000))
        assertEquals(3000L, LoopMath.nextDelay(3000, 1000))
        assertEquals(0L, LoopMath.nextDelay(-5, -1))
    }

    @Test
    fun remainingDeliveries() {
        assertEquals(25, LoopMath.remainingDeliveries(deliveryCap = 30, executed = 5))
        assertEquals(0, LoopMath.remainingDeliveries(deliveryCap = 10, executed = 10))
        assertEquals(0, LoopMath.remainingDeliveries(deliveryCap = 10, executed = 12))
        // 重置进度后已执行清零，额度完整恢复，不受今日投递记录影响
        assertEquals(30, LoopMath.remainingDeliveries(deliveryCap = 30, executed = 0))
    }

    @Test
    fun mergeLegacyDeliveryCap() {
        assertEquals(30, LoopMath.mergeLegacyDeliveryCap(maxTotal = 100, dailyCap = 30))
        assertEquals(20, LoopMath.mergeLegacyDeliveryCap(maxTotal = 20, dailyCap = 30))
        assertEquals(30, LoopMath.mergeLegacyDeliveryCap(maxTotal = 30, dailyCap = 30))
        assertEquals(30, LoopMath.mergeLegacyDeliveryCap(maxTotal = 0, dailyCap = 30))
        assertEquals(30, LoopMath.mergeLegacyDeliveryCap(maxTotal = 0, dailyCap = 0))
    }

    @Test
    fun parseLines() {
        assertEquals(listOf("Android", "Java"), LoopMath.parseLines("Android\n\nJava, Android"))
        assertTrue(LoopMath.parseLines("   ").isEmpty())
    }

    @Test
    fun singleSearchKeyword() {
        // 引擎单关键词取值：旧任务填了多个只取第一个，空则为空（浏览推荐职位）
        assertEquals("软件测试工程师", LoopMath.parseLines("软件测试工程师，实施工程师").firstOrNull() ?: "")
        assertEquals("软件测试工程师", LoopMath.parseLines(" 软件测试工程师 \n 实施工程师 ").firstOrNull() ?: "")
        assertEquals("", LoopMath.parseLines("").firstOrNull() ?: "")
        assertEquals("", LoopMath.parseLines("   ").firstOrNull() ?: "")
    }
}

class NotificationParserTest {

    @Test
    fun parsesPlatformTitleWithSenderPrefix() {
        val p = NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", "张女士：你好，方便聊聊吗")
        assertEquals("张女士", p?.sender)
        assertEquals("你好，方便聊聊吗", p?.content)
    }

    @Test
    fun parsesSenderAsTitle() {
        val p = NotificationParser.parse("com.zhaopin.social", "李先生", "您好，方便发份简历吗")
        assertEquals("李先生", p?.sender)
        assertEquals("您好，方便发份简历吗", p?.content)
    }

    @Test
    fun keepsColonsInsideContent() {
        val p = NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", "张女士：我的期望是：15K")
        assertEquals("张女士", p?.sender)
        assertEquals("我的期望是：15K", p?.content)
    }

    @Test
    fun ignoresOwnMessages() {
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", "你：好的，谢谢"))
    }

    @Test
    fun ignoresPromotionsAndSystemNotices() {
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", "3位HR看了你的简历"))
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "求职提醒", "完善简历可获得更多曝光"))
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", "职位推荐：Android 开发"))
    }

    @Test
    fun ignoresOtherPackages() {
        assertNull(NotificationParser.parse("com.tencent.mm", "张女士", "你好"))
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", ""))
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "BOSS直聘", null))
    }

    @Test
    fun truncatesOverlongSenderTitles() {
        assertNull(NotificationParser.parse("com.hpbr.bosszhipin", "这是一个非常非常非常非常非常非常长的标题超过二十四个字", "你好"))
    }
}

class JobListParserTest {

    @Test
    fun recognizesSalaryPatterns() {
        assertTrue(JobListParser.looksLikeSalary("15-25K"))
        assertTrue(JobListParser.looksLikeSalary("20K以上"))
        assertTrue(JobListParser.looksLikeSalary("面议"))
        assertTrue(JobListParser.looksLikeSalary("8-10K·13薪"))
        assertTrue(JobListParser.looksLikeSalary("200-300元/天"))
        assertFalse(JobListParser.looksLikeSalary("Android 开发"))
        assertFalse(JobListParser.looksLikeSalary("100-200人"))
    }

    @Test
    fun parsesFlatTextSequence() {
        val texts = listOf(
            "推荐", "Android开发工程师", "15-25K", "某某科技有限公司",
            "不需要融资·1000-9999人·互联网", "杭州·西湖区·经验不限", "张女士·HR",
            "Java开发工程师", "12-18K", "另一家公司",
            "立即沟通",
        )
        val jobs = JobListParser.parse(texts)
        assertEquals(2, jobs.size)
        val first = jobs[0]
        assertEquals("Android开发工程师", first.title)
        assertEquals("15-25K", first.salary)
        assertEquals("某某科技有限公司", first.company)
        assertTrue(first.tags.contains("杭州·西湖区·经验不限"))
    }

    @Test
    fun parsesRowsAndDeduplicates() {
        val rows = listOf(
            listOf("Android开发工程师", "15-25K", "某某科技有限公司", "杭州·西湖区"),
            listOf("Android开发工程师", "15-25K", "某某科技有限公司", "杭州·西湖区"),
            listOf("产品经理", "20-30K", "另一家科技", "北京"),
        )
        val jobs = JobListParser.parseRows(rows)
        assertEquals(2, jobs.size)
        assertEquals("某某科技有限公司", jobs[0].company)
        assertEquals("产品经理", jobs[1].title)
    }

    @Test
    fun parseRowsTagsOnlyFromTagRow() {
        // 按 BOSS 列表截图卡片结构模拟行内文本（职位名/薪资为占位，公司行/标签行/HR 行/地点行取截图原文）
        val rows = listOf(
            listOf(
                "软件测试工程师", "10-15K", "飞天舟", "B轮", "100-499人",
                "3-5年", "大专", "陈锐 · 招聘专员", "2分钟前回复", "地铁5号线直达 南山区 科技园",
            ),
            listOf(
                "测试工程师", "8-12K", "某某科技", "不需要融资", "20-99人",
                "1-3年", "大专", "双休", "五险一金", "李娜 · 人事专员", "今日回复", "南山区 科技园",
            ),
            listOf(
                "高级测试工程师", "15-25K", "某某信息", "C轮", "500-999人",
                "3-5年", "本科", "Golang", "C++", "功能测试", "王强 · 招聘经理", "刚刚回复",
            ),
            // 没有标签行的职位：tags 为空，不拿 HR/地点凑数
            listOf(
                "测试开发工程师", "20-30K", "某某网络", "已上市", "1000-9999人",
                "陈锐 · 招聘专员", "2分钟前回复", "地铁5号线直达 南山区 科技园",
            ),
        )
        val jobs = JobListParser.parseRows(rows)
        assertEquals(4, jobs.size)
        assertEquals(listOf("3-5年", "大专"), jobs[0].tags)
        assertEquals(listOf("1-3年", "大专", "双休", "五险一金"), jobs[1].tags)
        // 5 个标签全取到（含第 5 个「功能测试」）
        assertEquals(listOf("3-5年", "本科", "Golang", "C++", "功能测试"), jobs[2].tags)
        assertEquals(emptyList<String>(), jobs[3].tags)
    }

    @Test
    fun parseFlatTagsStopAtHrAndNextCard() {
        val texts = listOf(
            "软件测试工程师", "10-15K", "飞天舟", "B轮", "100-499人",
            "3-5年", "本科", "功能测试", "陈锐 · 招聘专员", "2分钟前回复",
            "测试工程师", "8-12K", "某某科技", "1-3年", "大专",
        )
        val jobs = JobListParser.parse(texts)
        assertEquals(2, jobs.size)
        assertEquals(listOf("3-5年", "本科", "功能测试"), jobs[0].tags)
        assertEquals(listOf("1-3年", "大专"), jobs[1].tags)
    }

    @Test
    fun ignoresNoiseAndMissingSalary() {
        assertTrue(JobListParser.parse(listOf("职位", "公司", "消息", "我的")).isEmpty())
        assertTrue(JobListParser.parseRows(listOf(listOf("推荐", "职位"))).isEmpty())
    }
}

class ConversationListParserTest {

    @Test
    fun parsesInboundConversationRow() {
        val rows = listOf(
            listOf("张女士", "10:30", "某某科技·Android开发", "您好，方便聊聊吗", "2"),
        )
        val convs = ConversationListParser.parseRows(rows)
        assertEquals(1, convs.size)
        val c = convs[0]
        assertEquals("张女士", c.hrName)
        assertEquals("某某科技", c.company)
        assertEquals("Android开发", c.jobTitle)
        assertEquals("您好，方便聊聊吗", c.preview)
        assertTrue(c.unread)
        assertFalse(c.previewIsOurs)
    }

    @Test
    fun parsesOutboundPreviewPrefix() {
        val rows = listOf(
            listOf("李先生", "昨天", "某某公司", "你：好的，谢谢", ""),
        )
        val c = ConversationListParser.parseRows(rows).first()
        assertEquals("好的，谢谢", c.preview)
        assertTrue(c.previewIsOurs)
        assertFalse(c.unread)
    }

    @Test
    fun handlesSubtitleWithoutSeparator() {
        val rows = listOf(
            listOf("王女士", "09:15", "某某科技有限公司", "想了解下您的期望薪资"),
        )
        val c = ConversationListParser.parseRows(rows).first()
        assertEquals("某某科技有限公司", c.company)
        assertEquals("", c.jobTitle)
        assertEquals("想了解下您的期望薪资", c.preview)
    }

    @Test
    fun skipsSystemAndInvalidRows() {
        val rows = listOf(
            listOf("BOSS直聘", "10:30", "职位推荐"),
            listOf("只有名字"),
            listOf("", ""),
        )
        assertTrue(ConversationListParser.parseRows(rows).isEmpty())
    }

    @Test
    fun parsesBossStatusPrefixes() {
        val rows = listOf(
            listOf("朱女士", "Oceanpayment | 测试工程师", "12-15K", "[已读] 您好，我有4年软件测试经验", "昨天 15:27"),
            listOf("张女士", "北京软通动力云计... | 自动化...", "9-14K", "[新招呼] 你好，我看了你的简历", "昨天 11:20"),
        )
        val convs = ConversationListParser.parseRows(rows)
        assertEquals(2, convs.size)
        assertTrue(convs[0].previewIsOurs)
        assertEquals("您好，我有4年软件测试经验", convs[0].preview)
        assertFalse(convs[1].previewIsOurs)
        assertEquals("你好，我看了你的简历", convs[1].preview)
    }

    @Test
    fun skipsBossPromotionRows() {
        val rows = listOf(
            listOf("纬致芯创科技 发布了新职位", "80位Boss新发布", "03:52"),
            listOf("求职助手", "新岗位推荐", "昨天 10:07"),
        )
        assertTrue(ConversationListParser.parseRows(rows).isEmpty())
    }
}

class FormattersTest {

    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun parsesValidTimes() {
        assertEquals(9 * 60, Formatters.parseHHmm("09:00"))
        assertEquals(9 * 60, Formatters.parseHHmm("9:00"))
        assertEquals(21 * 60 + 30, Formatters.parseHHmm("21：30"))
        assertEquals(24 * 60, Formatters.parseHHmm("24:00"))
        assertNull(Formatters.parseHHmm("24:30"))
        assertNull(Formatters.parseHHmm("25:00"))
        assertNull(Formatters.parseHHmm("12:60"))
        assertNull(Formatters.parseHHmm("abc"))
    }

    @Test
    fun formatsMinutes() {
        assertEquals("09:00", Formatters.minutesToHHmm(540))
        assertEquals("21:00", Formatters.minutesToHHmm(1260))
        assertEquals("24:00", Formatters.minutesToHHmm(2000))
        assertEquals("00:00", Formatters.minutesToHHmm(-10))
    }

    @Test
    fun chatTimeRelativeFormatting() {
        fun ts(date: String, time: String) =
            java.time.LocalDateTime.parse("${date}T${time}:00").atZone(zone).toInstant().toEpochMilli()
        val now = ts("2026-12-22", "12:00")
        assertEquals("10:30", Formatters.chatTime(ts("2026-12-22", "10:30"), now, zone))
        assertEquals("昨天", Formatters.chatTime(ts("2026-12-21", "10:30"), now, zone))
        assertEquals("12月20日", Formatters.chatTime(ts("2026-12-20", "10:30"), now, zone))
        assertEquals("2025-12-20", Formatters.chatTime(ts("2025-12-20", "10:30"), now, zone))
        assertEquals("", Formatters.chatTime(0, now, zone))
    }
}

class FilterProfileTest {

    @Test
    fun summaryShowsSelectedConditions() {
        val profile = FilterProfile(
            name = "杭州 Android", platform = Platform.BOSS, city = "杭州",
            salaryMinK = 15, salaryMaxK = 25, experience = "3-5年", education = "本科",
        )
        val summary = profile.summary()
        assertTrue(summary.contains("杭州"))
        assertTrue(summary.contains("15-25K"))
        assertTrue(summary.contains("3-5年"))
        assertTrue(summary.contains("本科"))
    }

    @Test
    fun summaryIsUnlimitedWhenEmpty() {
        val profile = FilterProfile(name = "空", platform = Platform.ZHAOPIN)
        assertEquals("不限条件", profile.summary())
        assertEquals("", profile.salaryText())
    }

    @Test
    fun salaryTextFormatsOpenRanges() {
        assertEquals("50K以上", FilterProfile(name = "a", platform = Platform.BOSS, salaryMinK = 50).salaryText())
        assertEquals("5K以下", FilterProfile(name = "b", platform = Platform.BOSS, salaryMaxK = 5).salaryText())
        assertEquals("10-15K", FilterProfile(name = "c", platform = Platform.BOSS, salaryMinK = 10, salaryMaxK = 15).salaryText())
    }
}
