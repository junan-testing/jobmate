package com.jobmate.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import com.jobmate.app.core.FilterCatalog
import com.jobmate.app.core.FilterProfile
import com.jobmate.app.core.Platform
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.LoopMath
import com.jobmate.app.core.Task
import com.jobmate.app.core.TaskStatus
import com.jobmate.app.core.TemplateRenderer
import com.jobmate.app.core.isFilterValueSelected
import com.jobmate.app.core.splitFilterTags
import com.jobmate.app.core.splitFilterValues
import com.jobmate.app.core.toggleFilterValue
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosSwitch
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

private val SALARY_RANGES = listOf(
    Triple("不限", 0, 0),
    Triple("5K以下", 0, 5),
    Triple("5-10K", 5, 10),
    Triple("10-15K", 10, 15),
    Triple("15-25K", 15, 25),
    Triple("25-50K", 25, 50),
    Triple("50K以上", 50, 0),
)
private val EDU_OPTIONS = listOf("不限", "初中", "高中", "中专", "大专", "本科", "硕士", "博士")
private val EXP_OPTIONS = listOf("不限", "应届", "1年以内", "1-3年", "3-5年", "5-10年", "10年以上")
private val SIZE_OPTIONS = listOf("不限", "0-20人", "20-99人", "100-499人", "500-999人", "1000-9999人", "10000人以上")
private val NATURE_OPTIONS = listOf("不限", "民营", "国企", "外资", "合资", "上市公司", "创业公司", "事业单位", "政府机关")
private val TYPE_OPTIONS = listOf("不限", "全职", "兼职", "实习")

private val GREETING_PRESETS = listOf(
    "简短" to "您好，我对{岗位}岗位很感兴趣，方便聊聊吗？",
    "热情" to "您好，看到您在招{岗位}，我的经历比较匹配，很期待有机会和您沟通，谢谢！",
    "正式" to "您好，我想应聘{岗位}职位，我的简历与岗位要求较为匹配，期待您的回复。",
)

private val GREETING_OTHER_LABEL = "其他"
private val GREETING_OTHER_INDEX = GREETING_PRESETS.size

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskWizardScreen(taskId: Long, data: LoadedData, engineBusy: Boolean, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    val existing = data.tasks.firstOrNull { it.id == taskId }
    val existingProfile = existing?.filterProfileId?.let { data.filterProfile(it) }
    val accounts = data.accounts

    var step by rememberSaveable(taskId) { mutableStateOf(0) }
    var accountId by rememberSaveable(taskId) {
        mutableStateOf(existing?.accountId ?: accounts.firstOrNull { it.enabled }?.id ?: 0L)
    }
    var keywords by rememberSaveable(taskId) { mutableStateOf(existing?.keywords ?: "") }
    val platform = accounts.firstOrNull { it.id == accountId }?.platform ?: Platform.BOSS
    var city by rememberSaveable(taskId) { mutableStateOf(existingProfile?.city ?: "") }
    var salaryLabel by rememberSaveable(taskId) {
        mutableStateOf(
            FilterCatalog.resolveSalaryLabel(
                platform,
                existingProfile?.salaryLabel.orEmpty(),
                existingProfile?.salaryMinK ?: 0,
                existingProfile?.salaryMaxK ?: 0,
            ).ifBlank { "不限" },
        )
    }
    var education by rememberSaveable(taskId) { mutableStateOf(existingProfile?.education?.ifBlank { "不限" } ?: "不限") }
    var experience by rememberSaveable(taskId) { mutableStateOf(existingProfile?.experience?.ifBlank { "不限" } ?: "不限") }
    var companySize by rememberSaveable(taskId) { mutableStateOf(existingProfile?.companySize?.ifBlank { "不限" } ?: "不限") }
    var companyNature by rememberSaveable(taskId) { mutableStateOf(existingProfile?.companyNature?.ifBlank { "不限" } ?: "不限") }
    var jobType by rememberSaveable(taskId) { mutableStateOf(existingProfile?.jobType?.ifBlank { "不限" } ?: "不限") }
    var industry by rememberSaveable(taskId) { mutableStateOf(existingProfile?.industry ?: "") }
    var extra by rememberSaveable(taskId) { mutableStateOf(existingProfile?.extra ?: "") }
    var financingStage by rememberSaveable(taskId) { mutableStateOf(existingProfile?.financing?.ifBlank { "不限" } ?: "不限") }
    var publishDate by rememberSaveable(taskId) { mutableStateOf(existingProfile?.publishDate?.ifBlank { "不限" } ?: "不限") }
    var hotFilter by rememberSaveable(taskId) { mutableStateOf(existingProfile?.hotFilter?.ifBlank { "不限" } ?: "不限") }
    var activeStatus by rememberSaveable(taskId) { mutableStateOf(existingProfile?.activeStatus?.ifBlank { "不限" } ?: "不限") }

    var presetIndex by rememberSaveable(taskId) {
        val initial = existing?.greeting ?: GREETING_PRESETS.first().second
        val idx = GREETING_PRESETS.indexOfFirst { it.second == initial }
        mutableStateOf(if (idx >= 0) idx else GREETING_OTHER_INDEX)
    }
    var greeting by rememberSaveable(taskId) {
        mutableStateOf(existing?.greeting ?: GREETING_PRESETS.first().second)
    }
    var deliveryCap by rememberSaveable(taskId) { mutableStateOf((existing?.deliveryCap ?: 30).toString()) }
    var minSec by rememberSaveable(taskId) { mutableStateOf(((existing?.intervalMinMs ?: 8000) / 1000).toString()) }
    var maxSec by rememberSaveable(taskId) { mutableStateOf(((existing?.intervalMaxMs ?: 20000) / 1000).toString()) }
    var taskName by rememberSaveable(taskId) { mutableStateOf(existing?.name ?: "") }
    var showAccountPicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedAccount = accounts.firstOrNull { it.id == accountId }

    fun validateStep(current: Int): Boolean {
        error = null
        when (current) {
            0 -> {
                if (selectedAccount == null) {
                    error = "请先选择投递账号"
                    return false
                }
                if (!selectedAccount.enabled) {
                    error = "该账号已停用，请先在「设置 → 招聘账号」中启用"
                    return false
                }
                if (taskName.isBlank()) {
                    error = "请填写任务名称"
                    return false
                }
                val cap = deliveryCap.trim().toIntOrNull()
                if (cap == null || cap <= 0) {
                    error = "请填写任务投递上限（需大于 0）"
                    return false
                }
                val minS = minSec.trim().toLongOrNull()
                if (minS == null || minS <= 0) {
                    error = "请填写最小间隔（需大于 0）"
                    return false
                }
                val maxS = maxSec.trim().toLongOrNull()
                if (maxS == null || maxS < minS) {
                    error = "请填写最大间隔（需不小于最小间隔）"
                    return false
                }
            }
            2 -> {
                if (greeting.isBlank()) {
                    error = "请填写话术内容"
                    return false
                }
            }
        }
        return true
    }

    fun save(startAfter: Boolean) {
        val account = selectedAccount
        if (account == null || !account.enabled) {
            error = "请先选择可用的投递账号"
            step = 0
            return
        }
        if (taskName.isBlank()) {
            error = "请填写任务名称"
            step = 0
            return
        }
        if (greeting.isBlank()) {
            error = "请填写话术内容"
            step = 2
            return
        }
        val cap = deliveryCap.trim().toIntOrNull() ?: 30
        val minS = (minSec.trim().toLongOrNull() ?: 8L).coerceAtLeast(1L)
        val maxS = (maxSec.trim().toLongOrNull() ?: 20L).coerceAtLeast(minS)
        val range = FilterCatalog.bandOf(account.platform, salaryLabel)
            ?: FilterCatalog.of(account.platform).salary.first()
        val finalName = taskName.trim()
        val finalProfileName = taskName.trim()
        val existingPid = existing?.filterProfileId?.takeIf { it > 0L } ?: 0L
        val sharedByOtherTasks = existingPid > 0L && data.tasks.count { it.filterProfileId == existingPid } > 1
        scope.launch {
            val profileId = app.store.saveFilterProfile(
                FilterProfile(
                    id = if (sharedByOtherTasks) 0L else existingPid,
                    name = finalProfileName,
                    platform = account.platform,
                    city = city.trim(),
                    salaryMinK = range.minK,
                    salaryMaxK = range.maxK,
                    experience = splitFilterValues(experience).joinToString("、"),
                    education = splitFilterValues(education).joinToString("、"),
                    companySize = splitFilterValues(companySize).joinToString("、"),
                    companyNature = splitFilterValues(companyNature).joinToString("、"),
                    industry = industry.trim(),
                    jobType = splitFilterValues(jobType).joinToString("、"),
                    extra = extra.trim(),
                    salaryLabel = salaryLabel.takeIf { it != "不限" }.orEmpty(),
                    financing = splitFilterValues(financingStage).joinToString("、"),
                    publishDate = splitFilterValues(publishDate).joinToString("、"),
                    hotFilter = splitFilterValues(hotFilter).joinToString("、"),
                    activeStatus = activeStatus.takeIf { it != "不限" }.orEmpty(),
                    // 「其他标签」已从向导移除；保留旧值，避免编辑任务时丢数据，适配器仍会应用
                    extraTags = existingProfile?.extraTags ?: "",
                ),
            )
            val id = app.store.saveTask(
                Task(
                    id = existing?.id ?: 0L,
                    accountId = account.id,
                    name = finalName,
                    keywords = keywords,
                    // 岗位屏蔽词/标签黑名单已改全局共用管理；旧列保留原值不动，避免编辑任务时清掉历史数据
                    excludeKeywords = existing?.excludeKeywords ?: "",
                    excludeCompanies = existing?.excludeCompanies ?: "",
                    tagBlacklist = existing?.tagBlacklist ?: "",
                    deliveryCap = cap.coerceAtLeast(1),
                    intervalMinMs = minS * 1000,
                    intervalMaxMs = maxS * 1000,
                    greeting = greeting.trim(),
                    filterProfileId = profileId,
                ),
            )
            if (startAfter) {
                app.engine.startTask(id)
                context.toast("任务已保存并开始")
            } else {
                context.toast("任务已保存")
            }
            onBack()
        }
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().imePadding()) {
        SubNav(
            title = if (existing == null) "新建海投" else "编辑海投",
            onBack = { if (step > 0) step-- else onBack() },
        )
        WizardStepBar(step)

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            error?.let { message ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp)).background(colors.red.copy(alpha = 0.10f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(message, color = colors.red, fontSize = 13.sp)
                }
            }
            when (step) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("基础信息", Modifier.padding(start = 16.dp))
                        IosCard(Modifier.padding(horizontal = 16.dp)) {
                            Column(Modifier.padding(16.dp)) {
                                IosField(
                                    value = taskName,
                                    onValueChange = { taskName = it },
                                    placeholder = "例如：深圳 · 软件测试",
                                    label = "任务名称",
                                    required = true,
                                    hint = "显示在任务列表中，用于区分不同任务。",
                                )
                            }
                        }
                        SectionHeader("投递账号", Modifier.padding(start = 16.dp), required = true)
                        IosCard(Modifier.padding(horizontal = 16.dp)) {
                            IosRow(
                                title = selectedAccount?.let { "${it.platform.label} · ${it.nickname}" } ?: "选择账号",
                                subtitle = selectedAccount?.loginState?.label ?: "请选择一个已启用的账号",
                                showChevron = true,
                                onClick = { showAccountPicker = true },
                            )
                        }
                        SectionHeader("职位搜索", Modifier.padding(start = 16.dp))
                        IosCard(Modifier.padding(horizontal = 16.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                IosField(
                                    value = keywords,
                                    onValueChange = { keywords = it },
                                    placeholder = "例如：软件测试工程师",
                                    label = "职位搜索关键词",
                                    singleLine = false,
                                    minLines = 3,
                                    hint = "去平台搜索职位用的关键词，只填一个；不填则浏览平台推荐职位",
                                )
                            }
                        }
                        SectionHeader("投递数量与间隔", Modifier.padding(start = 16.dp))
                        IosCard(Modifier.padding(horizontal = 16.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    IosField(deliveryCap, { deliveryCap = it.filter(Char::isDigit) }, "30", label = "任务投递上限", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true, hint = "本任务实际投递的简历份数，达到后自动停止")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    IosField(minSec, { minSec = it.filter(Char::isDigit) }, "8", label = "最小间隔（秒）", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true)
                                    IosField(maxSec, { maxSec = it.filter(Char::isDigit) }, "20", label = "最大间隔（秒）", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val catalog = FilterCatalog.of(platform)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("职位要求", Modifier.padding(start = 16.dp))
                        IosCard(Modifier.padding(horizontal = 16.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                IosField(value = city, onValueChange = { city = it }, placeholder = "例如：深圳", label = "城市")
                                if (catalog.hotFilter.isNotEmpty()) {
                                    MultiOptionChips("热门筛选", catalog.hotFilter, hotFilter) { hotFilter = it }
                                }
                                OptionChips("薪资范围", catalog.salary.map { it.label }, salaryLabel) { salaryLabel = it }
                                MultiOptionChips("学历要求", catalog.education, education) { education = it }
                                MultiOptionChips("经验要求", catalog.experience, experience) { experience = it }
                                if (catalog.jobType.isNotEmpty()) {
                                    MultiOptionChips("工作性质", catalog.jobType, jobType) { jobType = it }
                                }
                                if (catalog.publishDate.isNotEmpty()) {
                                    MultiOptionChips("发布日期", catalog.publishDate, publishDate) { publishDate = it }
                                }
                                if (catalog.activeStatus.isNotEmpty()) {
                                    OptionChips("活跃状态", catalog.activeStatus, activeStatus) { activeStatus = it }
                                }
                                if (catalog.benefits.isNotEmpty()) {
                                    BenefitsChips(catalog.benefits, extra) { extra = it }
                                }
                            }
                        }
                        SectionHeader("公司要求", Modifier.padding(start = 16.dp))
                        IosCard(Modifier.padding(horizontal = 16.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                MultiOptionChips("公司规模", catalog.companySize, companySize) { companySize = it }
                                if (catalog.companyNature.isNotEmpty()) {
                                    MultiOptionChips("公司性质", catalog.companyNature, companyNature) { companyNature = it }
                                }
                                if (catalog.financing.isNotEmpty()) {
                                    MultiOptionChips("融资阶段", catalog.financing, financingStage) { financingStage = it }
                                }
                                if (platform == Platform.ZHAOPIN) {
                                    IosField(value = industry, onValueChange = { industry = it }, placeholder = "例如：互联网电商", label = "行业")
                                }
                            }
                        }
                        Text(
                            "条件会在开始海投时自动应用到平台筛选；全部留空表示不限。",
                            fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                }
                else -> {
                    SectionHeader("招呼话术", Modifier.padding(start = 16.dp))
                    IosCard(Modifier.padding(horizontal = 16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            FlowRow(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val presetLabels = GREETING_PRESETS.map { it.first } + GREETING_OTHER_LABEL
                                presetLabels.forEachIndexed { index, label ->
                                    val isOther = index == GREETING_OTHER_INDEX
                                    val selected = if (isOther) {
                                        presetIndex == index
                                    } else {
                                        presetIndex == index && greeting == GREETING_PRESETS[index].second
                                    }
                                    Box(
                                        Modifier.clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) colors.accentFill else colors.fill)
                                            .clickable {
                                                if (isOther) {
                                                    // 从预设切到“其他”时清空旧内容，避免残留模板文字
                                                    if (presetIndex != GREETING_OTHER_INDEX) greeting = ""
                                                } else {
                                                    greeting = GREETING_PRESETS[index].second
                                                }
                                                presetIndex = index
                                            }
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                    ) {
                                        Text(label, fontSize = 14.sp, color = if (selected) Color.White else colors.text)
                                    }
                                }
                            }
                            Text("话术预览", fontSize = 12.sp, color = colors.secondary)
                            val previewText = TemplateRenderer.render(
                                greeting, "Android 开发",
                                selectedAccount?.nickname ?: data.myName,
                                data.customVars,
                            ).trim()
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.fill).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (previewText.isBlank()) {
                                    Text("填写话术内容后，这里会实时显示发送效果", fontSize = 12.sp, color = colors.secondary)
                                } else {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.Bottom,
                                    ) {
                                        Box(
                                            Modifier.weight(1f, fill = false)
                                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp))
                                                .background(colors.accentFill)
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                        ) {
                                            Text(previewText, fontSize = 13.sp, color = Color.White, lineHeight = 18.sp)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Image(
                                            painter = painterResource(R.drawable.splash_cat),
                                            contentDescription = null,
                                            modifier = Modifier.size(28.dp).clip(CircleShape),
                                        )
                                    }
                                }
                            }
                            IosField(
                                value = greeting,
                                onValueChange = { value ->
                                    greeting = value
                                    val idx = GREETING_PRESETS.indexOfFirst { it.second == value }
                                    presetIndex = if (idx >= 0) idx else GREETING_OTHER_INDEX
                                },
                                placeholder = "请输入话术内容",
                                label = "话术内容",
                                singleLine = false,
                                minLines = 3,
                                required = true,
                                hint = "必填：可选择上方预设，或输入自定义内容。",
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(100.dp))
        }

        Row(
            Modifier.fillMaxWidth().background(colors.bg).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            if (step > 0) {
                IosButton("上一步", { step-- }, Modifier.weight(1f), style = IosButtonStyle.Secondary)
            }
            if (step < 2) {
                IosButton("下一步", {
                    if (validateStep(step)) step++
                }, Modifier.weight(1.6f))
            } else {
                IosButton("仅保存", { save(false) }, Modifier.weight(1f), style = IosButtonStyle.Secondary)
                IosButton("保存并开始", { save(true) }, Modifier.weight(1.3f), enabled = !engineBusy)
            }
        }
    }

    if (showAccountPicker) {
        IosDialog(
            title = "选择投递账号",
            onDismiss = { showAccountPicker = false },
            onConfirm = { showAccountPicker = false },
            confirmText = "完成",
        ) {
            Text(
                "选择投递平台与账号。不同账号/平台会分别保留各自的投递进度。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Platform.entries.forEach { platform ->
                    val accountsOfPlatform = accounts.filter { it.platform == platform && it.enabled }
                    val tint = when (platform) {
                        Platform.BOSS -> Color(0xFF129E96)
                        Platform.ZHAOPIN -> Color(0xFF2B7BFF)
                    }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(tint.copy(alpha = 0.10f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(tint))
                            Spacer(Modifier.width(6.dp))
                            Text(platform.label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = tint)
                        }
                        if (accountsOfPlatform.isEmpty()) {
                            Text("未添加启用账号", fontSize = 11.sp, color = colors.secondary)
                        } else {
                            accountsOfPlatform.forEach { acc ->
                                val selected = acc.id == accountId
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .background(colors.card)
                                        .then(if (selected) Modifier.border(1.dp, tint, RoundedCornerShape(10.dp)) else Modifier)
                                        .clickable {
                                            accountId = acc.id
                                            showAccountPicker = false
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            acc.nickname,
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = colors.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "当前",
                                                tint = tint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(acc.loginState.label, fontSize = 11.sp, color = colors.secondary)
                                }
                            }
                        }
                    }
                }
            }
            if (accounts.none { it.enabled }) {
                Text("没有已启用的账号，请先在「设置 → 招聘账号」里添加并启用。", fontSize = 14.sp, color = colors.secondary)
            }
        }
    }

}

@Composable
private fun WizardStepBar(step: Int) {
    val colors = Ios.colors
    val labels = listOf("基础设置", "筛选条件", "招呼话术")
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        labels.forEachIndexed { index, label ->
            if (index > 0) {
                Box(
                    Modifier.weight(1f).padding(top = 14.dp).height(2.dp)
                        .background(if (index <= step) colors.accentFill else colors.separator),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(30.dp).clip(CircleShape)
                        .background(if (index <= step) colors.accentFill else colors.fill),
                    contentAlignment = Alignment.Center,
                ) {
                    if (index < step) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    } else {
                        Text(
                            "${index + 1}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (index == step) Color.White else colors.secondary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    label,
                    fontSize = 11.sp,
                    color = if (index == step) colors.text else colors.secondary,
                    fontWeight = if (index == step) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BenefitsChips(options: List<String>, value: String, onChange: (String) -> Unit) {
    val colors = Ios.colors
    val selected = remember(value) {
        splitFilterTags(value).toSet()
    }
    Column {
        Text("职位福利", fontSize = 13.sp, color = colors.secondary, modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val isSelected = if (option == "不限") selected.isEmpty() else option in selected
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.accentFill else colors.fill)
                        .clickable {
                            if (option == "不限") {
                                onChange("")
                            } else {
                                val next = if (option in selected) selected - option else selected + option
                                onChange(next.joinToString(","))
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(option, fontSize = 14.sp, color = if (isSelected) Color.White else colors.text, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionChips(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    val colors = Ios.colors
    Column {
        Text(label, fontSize = 13.sp, color = colors.secondary, modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.accentFill else colors.fill)
                        .clickable { onSelect(option) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(option, fontSize = 14.sp, color = if (isSelected) Color.White else colors.text, maxLines = 1)
                }
            }
        }
    }
}

/** 多选 chips：点选切换可多选，「不限」与具体选项互斥；value 为顿号拼接的保存值。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiOptionChips(label: String, options: List<String>, value: String, onChange: (String) -> Unit) {
    val colors = Ios.colors
    Column {
        Text(label, fontSize = 13.sp, color = colors.secondary, modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(6.dp))
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                val isSelected = isFilterValueSelected(value, option)
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) colors.accentFill else colors.fill)
                        .clickable { onChange(toggleFilterValue(value, option)) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(option, fontSize = 14.sp, color = if (isSelected) Color.White else colors.text, maxLines = 1)
                }
            }
        }
    }
}
