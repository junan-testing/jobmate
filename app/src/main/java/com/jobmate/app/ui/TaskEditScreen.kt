package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Task
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun TaskEditScreen(
    taskId: Long,
    data: LoadedData,
    engineBusy: Boolean,
    onBack: () -> Unit,
) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    val existing = data.tasks.firstOrNull { it.id == taskId }
    val accounts = data.accounts

    var name by rememberSaveable(taskId) { mutableStateOf(existing?.name ?: "") }
    var accountId by rememberSaveable(taskId) {
        mutableStateOf(existing?.accountId ?: accounts.firstOrNull { it.enabled }?.id ?: 0L)
    }
    var keywords by rememberSaveable(taskId) { mutableStateOf(existing?.keywords ?: "") }
    var excludeKeywords by rememberSaveable(taskId) { mutableStateOf(existing?.excludeKeywords ?: "") }
    var excludeCompanies by rememberSaveable(taskId) { mutableStateOf(existing?.excludeCompanies ?: "") }
    var maxTotal by rememberSaveable(taskId) { mutableStateOf((existing?.maxTotal ?: 30).toString()) }
    var dailyCap by rememberSaveable(taskId) { mutableStateOf((existing?.dailyCap ?: 30).toString()) }
    var minSeconds by rememberSaveable(taskId) { mutableStateOf(((existing?.intervalMinMs ?: 8000) / 1000).toString()) }
    var maxSeconds by rememberSaveable(taskId) { mutableStateOf(((existing?.intervalMaxMs ?: 20000) / 1000).toString()) }
    var greeting by rememberSaveable(taskId) {
        mutableStateOf(
            existing?.greeting ?: data.templates.firstOrNull { it.scene == TemplateScene.GREETING }?.content.orEmpty(),
        )
    }
    var showAccountPicker by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedAccount = accounts.firstOrNull { it.id == accountId }

    fun save(startAfter: Boolean) {
        val account = selectedAccount
        when {
            account == null -> { error = "请先添加投递账号"; return }
            !account.enabled -> { error = "该账号已停用，请先启用或换一个账号"; return }
        }
        val total = maxTotal.trim().toIntOrNull()
        val cap = dailyCap.trim().toIntOrNull()
        val minS = minSeconds.trim().toLongOrNull()
        val maxS = maxSeconds.trim().toLongOrNull()
        when {
            total == null || total < 1 -> { error = "目标任务数需为大于 0 的整数"; return }
            cap == null || cap < 1 -> { error = "每日上限需为大于 0 的整数"; return }
            minS == null || minS < 1 -> { error = "最小间隔需为不小于 1 的整数（秒）"; return }
        }
        val maxSec = maxS ?: minS
        if (maxSec < minS) { error = "最大间隔不能小于最小间隔"; return }
        if (greeting.isBlank()) { error = "请填写打招呼话术"; return }

        error = null
        scope.launch {
            val id = app.store.saveTask(
                Task(
                    id = existing?.id ?: 0L,
                    accountId = account.id,
                    name = name.trim().ifEmpty { "海投任务" },
                    keywords = keywords,
                    excludeKeywords = excludeKeywords,
                    excludeCompanies = excludeCompanies,
                    maxTotal = total,
                    dailyCap = cap,
                    intervalMinMs = minS * 1000,
                    intervalMaxMs = maxSec * 1000,
                    greeting = greeting.trim(),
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

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().imePadding().navigationBarsPadding()) {
        SubNav(
            title = if (existing == null) "新建海投任务" else "编辑海投任务",
            onBack = onBack,
            trailing = {
                TextButton(onClick = { save(false) }) { Text("保存", fontSize = 16.sp, color = colors.accentText) }
            },
        )
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            SectionHeader("基本信息", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    IosField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "任务名称，例如：后端开发 · 杭州",
                        label = "任务名称",
                    )
                }
                IosDivider()
                IosRow(
                    title = "投递账号",
                    subtitle = selectedAccount?.let { "${it.platform.label} · ${it.nickname}" } ?: "未选择账号",
                    showChevron = true,
                    onClick = { showAccountPicker = true },
                )
            }

            SectionHeader("投递范围", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    IosField(
                        value = keywords,
                        onValueChange = { keywords = it },
                        placeholder = "每行一个关键词，例如：Android 开发",
                        label = "搜索关键词",
                        singleLine = false,
                        minLines = 3,
                        hint = "留空则浏览首页推荐职位；多个关键词会依次搜索",
                    )
                    IosField(
                        value = excludeKeywords,
                        onValueChange = { excludeKeywords = it },
                        placeholder = "例如：销售、外包、实习",
                        label = "排除关键词",
                        singleLine = false,
                        minLines = 2,
                        hint = "用逗号或换行分隔，命中职位名/标签/公司名即跳过",
                    )
                    IosField(
                        value = excludeCompanies,
                        onValueChange = { excludeCompanies = it },
                        placeholder = "例如：某某人力",
                        label = "排除公司",
                        singleLine = false,
                        minLines = 2,
                    )
                }
            }

            SectionHeader("投递节奏", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IosField(
                            value = maxTotal,
                            onValueChange = { maxTotal = it.filter { ch -> ch.isDigit() } },
                            placeholder = "30",
                            label = "目标任务数",
                            modifier = Modifier.weight(1f),
                            keyboardType = KeyboardType.Number,
                        )
                        IosField(
                            value = dailyCap,
                            onValueChange = { dailyCap = it.filter { ch -> ch.isDigit() } },
                            placeholder = "30",
                            label = "每日上限",
                            modifier = Modifier.weight(1f),
                            keyboardType = KeyboardType.Number,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IosField(
                            value = minSeconds,
                            onValueChange = { minSeconds = it.filter { ch -> ch.isDigit() } },
                            placeholder = "8",
                            label = "最小间隔（秒）",
                            modifier = Modifier.weight(1f),
                            keyboardType = KeyboardType.Number,
                        )
                        IosField(
                            value = maxSeconds,
                            onValueChange = { maxSeconds = it.filter { ch -> ch.isDigit() } },
                            placeholder = "20",
                            label = "最大间隔（秒）",
                            modifier = Modifier.weight(1f),
                            keyboardType = KeyboardType.Number,
                        )
                    }
                    Text(
                        "平台对高频投递有限制，建议间隔 8 秒以上、每日不超过 40 条，并遵守平台提示的额度。",
                        fontSize = 12.sp,
                        color = colors.secondary,
                        lineHeight = 18.sp,
                    )
                }
            }

            SectionHeader("打招呼话术", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                IosRow(
                    title = "选择模板",
                    subtitle = "点击可替换下方内容",
                    trailingText = "模板库",
                    showChevron = true,
                    onClick = { showTemplatePicker = true },
                )
                IosDivider()
                Column(Modifier.padding(16.dp)) {
                    IosField(
                        value = greeting,
                        onValueChange = { greeting = it },
                        placeholder = "输入打招呼话术",
                        singleLine = false,
                        minLines = 4,
                        hint = "可用变量：{岗位} {公司} {姓名}",
                    )
                }
            }

            error?.let { message ->
                Text(
                    message,
                    color = colors.red,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            IosButton(
                text = "保存任务",
                onClick = { save(false) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(10.dp))
            IosButton(
                text = "保存并开始海投",
                onClick = { save(true) },
                modifier = Modifier.padding(horizontal = 16.dp),
                style = IosButtonStyle.Secondary,
                enabled = !engineBusy,
            )
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showAccountPicker) {
        IosDialog(
            title = "选择投递账号",
            onDismiss = { showAccountPicker = false },
            onConfirm = { showAccountPicker = false },
            confirmText = "完成",
        ) {
            if (accounts.isEmpty()) {
                Text("暂无账号，请先到「设置 → 招聘账号」中添加。", fontSize = 14.sp, color = colors.secondary)
            }
            accounts.forEach { acc ->
                IosRow(
                    title = acc.nickname,
                    subtitle = acc.platform.label + " · " + acc.loginState.label + if (!acc.enabled) " · 已停用" else "",
                    trailingText = if (acc.id == accountId) "已选" else "",
                    onClick = {
                        accountId = acc.id
                        showAccountPicker = false
                    },
                )
            }
        }
    }

    if (showTemplatePicker) {
        IosDialog(
            title = "选择打招呼模板",
            onDismiss = { showTemplatePicker = false },
            onConfirm = { showTemplatePicker = false },
            confirmText = "完成",
        ) {
            val templates = data.templates.filter { it.scene == TemplateScene.GREETING }
            if (templates.isEmpty()) {
                Text("暂无打招呼模板，请先到「设置 → 话术模板」中添加。", fontSize = 14.sp, color = colors.secondary)
            }
            templates.forEach { template ->
                IosRow(
                    title = template.name,
                    subtitle = template.content,
                    onClick = {
                        greeting = template.content
                        showTemplatePicker = false
                    },
                )
            }
        }
    }
}
