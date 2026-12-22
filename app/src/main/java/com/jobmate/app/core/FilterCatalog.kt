package com.jobmate.app.core

/** 薪资档位：minK=0 表示下限不限，maxK=0 表示上限不限。 */
data class SalaryBand(val label: String, val minK: Int, val maxK: Int)

/** 单个平台的筛选字典，字段顺序与平台筛选页一致（来自真机截图）。 */
data class PlatformFilterCatalog(
    val hotFilter: List<String> = emptyList(),
    val salary: List<SalaryBand> = emptyList(),
    val benefits: List<String> = emptyList(),
    val education: List<String> = emptyList(),
    val publishDate: List<String> = emptyList(),
    val experience: List<String> = emptyList(),
    val companyNature: List<String> = emptyList(),
    val financing: List<String> = emptyList(),
    val companySize: List<String> = emptyList(),
    val jobType: List<String> = emptyList(),
    val activeStatus: List<String> = emptyList(),
)

/**
 * 按真机截图整理的 BOSS直聘 14.220 / 智联招聘 8.16.1 筛选面板选项。
 * 选项文案与 App 上一致（“不限/全部”这类默认项用“不限”统一表示，保存时归一化为空）。
 */
object FilterCatalog {

    private val boss = PlatformFilterCatalog(
        hotFilter = emptyList(), // BOSS 筛选页为“为你推荐”，选项随账号推荐变化，暂不自动设置
        salary = listOf(
            // 2026-12-22 真机校准（搜索结果页「筛选」）：推荐页与搜索页的筛选项不同
            SalaryBand("不限", 0, 0), SalaryBand("3K以下", 0, 3), SalaryBand("3-5K", 3, 5),
            SalaryBand("5-10K", 5, 10), SalaryBand("10-20K", 10, 20), SalaryBand("20-50K", 20, 50),
            SalaryBand("50K以上", 50, 0),
        ),
        benefits = emptyList(), // 搜索结果页筛选面板没有“福利待遇”分区
        education = listOf("不限", "初中及以下", "中专/中技", "高中", "大专", "本科", "硕士", "博士"),
        publishDate = emptyList(),
        experience = listOf("不限", "在校生", "应届生", "经验不限", "1年以内", "1-3年", "3-5年", "5-10年", "10年以上"),
        companyNature = emptyList(),
        financing = listOf("不限", "已上市", "不需要融资", "B轮", "未融资", "天使轮", "D轮及以上", "A轮", "C轮"),
        companySize = listOf("不限", "20-99人", "0-20人", "100-499人", "1000-9999人", "10000人以上", "500-999人"),
        jobType = emptyList(),
        activeStatus = listOf("不限", "1日内活跃", "3日内活跃", "本周活跃", "本月活跃"),
    )

    private val zhaopin = PlatformFilterCatalog(
        hotFilter = listOf("不限", "公司直招", "未看过"),
        salary = listOf(
            SalaryBand("不限", 0, 0), SalaryBand("4千以下", 0, 4), SalaryBand("4千-6千", 4, 6),
            SalaryBand("6千-8千", 6, 8), SalaryBand("8千-1万", 8, 10), SalaryBand("1万-1.5万", 10, 15),
            SalaryBand("1.5万-2.5万", 15, 25), SalaryBand("2.5万-3.5万", 25, 35),
            SalaryBand("3.5万-5万", 35, 50), SalaryBand("5万以上", 50, 0),
        ),
        benefits = listOf("五险一金", "周末双休", "包吃", "包住", "带薪假期", "餐补"),
        education = listOf("不限", "初中及以下", "高中", "中专/中技", "大专", "本科", "硕士", "MBA/EMBA", "博士"),
        publishDate = listOf("不限", "今天", "最近三天", "最近一周", "最近一个月"),
        experience = listOf("不限", "1年以下", "1-3年", "3-5年", "5-10年", "10年以上"),
        companyNature = listOf("不限", "国企", "外企", "中外合资", "港澳台企业", "民营", "机关/事业单位", "其他"),
        financing = listOf("不限", "已上市", "有融资", "不需要融资", "未融资"),
        companySize = listOf("不限", "20人以下", "20-99人", "100-299人", "300-499人", "500-999人", "1000-9999人", "10000人以上"),
        jobType = emptyList(), // 智联筛选页无“工作性质”
        activeStatus = emptyList(),
    )

    fun of(platform: Platform): PlatformFilterCatalog = if (platform == Platform.BOSS) boss else zhaopin

    /** 根据薪资上下限找平台标签；都没有匹配时回退“不限”。 */
    fun labelOf(platform: Platform, minK: Int, maxK: Int): String =
        of(platform).salary.firstOrNull { it.minK == minK && it.maxK == maxK }?.label ?: "不限"

    fun bandOf(platform: Platform, label: String): SalaryBand? =
        of(platform).salary.firstOrNull { it.label == label }

    /** 供 FilterProfile.salaryText 使用：无薪资条件时返回空字符串。 */
    fun salaryLabel(platform: Platform, minK: Int, maxK: Int): String = resolveSalaryLabel(platform, "", minK, maxK)

    /**
     * 把已保存的方案映射到当前平台可用的薪资档位：
     * 1) 保存的文案仍在平台选项里就用它；2) 同上下限；3) 同下限；4) 同上限；5) 最接近的档位。
     */
    fun resolveSalaryLabel(platform: Platform, savedLabel: String, minK: Int, maxK: Int): String {
        val opts = of(platform).salary.filter { it.label != "不限" }
        if (savedLabel.isNotBlank() && savedLabel != "不限" && opts.any { it.label == savedLabel }) return savedLabel
        if (minK <= 0 && maxK <= 0) return ""
        opts.firstOrNull { it.minK == minK && it.maxK == maxK }?.let { return it.label }
        if (minK > 0) opts.firstOrNull { it.minK == minK }?.let { return it.label }
        if (maxK > 0) opts.firstOrNull { it.maxK == maxK }?.let { return it.label }
        val targetMax = if (maxK == 0) 999 else maxK
        return opts.minByOrNull {
            kotlin.math.abs(it.minK - minK) + kotlin.math.abs((if (it.maxK == 0) 999 else it.maxK) - targetMax)
        }?.label ?: ""
    }

    /** 把“不限/全部/经验不限/所有日期”等默认项归一化为空字符串。 */
    fun normalize(label: String): String {
        val t = label.trim()
        return if (t == "不限" || t == "全部" || t == "经验不限" || t == "所有日期") "" else t
    }
}
