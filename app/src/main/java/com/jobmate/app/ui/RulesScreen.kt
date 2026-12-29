package com.jobmate.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jobmate.app.core.Account
import com.jobmate.app.core.FollowUpRule
import com.jobmate.app.core.Formatters
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Platform
import com.jobmate.app.core.Template
import com.jobmate.app.core.TemplateRenderer
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.core.VariableOrder
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosSearchField
import com.jobmate.app.ui.components.IosSegmented
import com.jobmate.app.ui.components.IosSwitch
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun RulesScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var openAccountId by remember { mutableStateOf(0L) }

    val editingAccount = data.accounts.firstOrNull { it.id == openAccountId }
    if (editingAccount != null) {
        val rule = data.rules[editingAccount.id] ?: FollowUpRule(accountId = editingAccount.id)
        val templates = data.templates.filter { it.scene == TemplateScene.FOLLOW_UP }
        RuleEditorScreen(
            account = editingAccount,
            rule = rule,
            templates = templates,
            customVars = data.customVars,
            builtinVarOrder = data.builtinVarOrder,
            onBack = { openAccountId = 0L },
            onSave = { updated ->
                scope.launch {
                    app.store.saveRule(updated)
                    openAccountId = 0L
                    context.toast("规则已保存")
                }
            },
        )
        return
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        SubNav("追聊规则", onBack)
        if (data.accounts.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Person,
                title = "还没有账号",
                message = "先添加招聘平台账号，再设置追聊规则。",
            )
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                data.accounts.forEach { account ->
                    val rule = data.rules[account.id] ?: FollowUpRule(accountId = account.id)
                    RuleCard(account, rule, onEdit = { openAccountId = account.id })
                }
                Text(
                    "规则说明：\n· 投递后超过设定小时数仍未收到回复，才会进入待追聊；\n· 每次追聊后会标记「今日已追聊」，当天不再重复；\n· 对方回复后自动停止追聊，可随时在会话页手动恢复；\n· 到达最大追聊次数后不再自动发送。",
                    fontSize = 13.sp,
                    color = colors.secondary,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                )
                Spacer(Modifier.height(100.dp))
            }
        }
    }
}

@Composable
private fun RuleCard(account: Account, rule: FollowUpRule, onEdit: () -> Unit) {
    val colors = Ios.colors
    val tint = when (account.platform) {
        Platform.BOSS -> Color(0xFF129E96)
        Platform.ZHAOPIN -> Color(0xFF2B7BFF)
    }
    IosCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    account.nickname,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                IosPill(
                    if (rule.enabled) "已开启" else "已关闭",
                    if (rule.enabled) colors.green else colors.secondary,
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
                Spacer(Modifier.width(5.dp))
                Text(
                    "${account.platform.label} · 自动追聊",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                RuleMetric("等待", "${rule.delayHours} 小时", colors.blue, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(34.dp).background(colors.separator))
                RuleMetric(
                    "最多",
                    "${rule.maxCount} 次",
                    colors.green,
                    Modifier.weight(1f).padding(horizontal = 10.dp),
                )
                Box(Modifier.width(1.dp).height(34.dp).background(colors.separator))
                RuleMetric(
                    "最小间隔",
                    "${rule.minIntervalDays} 天",
                    colors.orange,
                    Modifier.weight(1f).padding(start = 10.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("每日时段", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                Spacer(Modifier.weight(1f))
                Text(
                    "${Formatters.minutesToHHmm(rule.startMinute)}–${Formatters.minutesToHHmm(rule.endMinute)}",
                    fontSize = 12.sp,
                    color = colors.secondary,
                )
            }
            Spacer(Modifier.height(10.dp))
            IosButton(
                text = "编辑规则",
                onClick = onEdit,
                modifier = Modifier.fillMaxWidth(),
                style = IosButtonStyle.Secondary,
                height = 44.dp,
            )
        }
    }
}

@Composable
private fun RuleMetric(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    val colors = Ios.colors
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = colors.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun RuleEditorScreen(
    account: Account,
    rule: FollowUpRule,
    templates: List<Template>,
    customVars: Map<String, String>,
    builtinVarOrder: List<String>,
    onBack: () -> Unit,
    onSave: (FollowUpRule) -> Unit,
) {
    val colors = Ios.colors
    // 追聊内容默认为空：不预填模板文本，用户自己填写或点选上方模板
    val initialTemplate = remember(rule.template) { rule.template }
    val initialStart = remember { Formatters.minutesToHHmm(rule.startMinute) }
    val initialEnd = remember { Formatters.minutesToHHmm(rule.endMinute) }
    var enabled by remember { mutableStateOf(rule.enabled) }
    var delayHours by remember { mutableStateOf(rule.delayHours.toString()) }
    var maxCount by remember { mutableStateOf(rule.maxCount.toString()) }
    var minIntervalDays by remember { mutableStateOf(rule.minIntervalDays.toString()) }
    var start by remember { mutableStateOf(initialStart) }
    var end by remember { mutableStateOf(initialEnd) }
    var templateField by remember {
        mutableStateOf(TextFieldValue(initialTemplate, TextRange(initialTemplate.length)))
    }
    val template: String = templateField.text
    val scope = rememberCoroutineScope()
    var showVarSheet by remember { mutableStateOf(false) }

    fun insertToken(token: String) {
        val sel = templateField.selection
        val start = minOf(sel.start, sel.end).coerceIn(0, template.length)
        val end = maxOf(sel.start, sel.end).coerceIn(0, template.length)
        val next = template.substring(0, start) + token + template.substring(end)
        templateField = TextFieldValue(next, TextRange(start + token.length))
    }
    var error by remember { mutableStateOf<String?>(null) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var pendingTemplate by remember { mutableStateOf<Template?>(null) }
    var confirmDiscard by remember { mutableStateOf(false) }

    val dirty = enabled != rule.enabled ||
        delayHours != rule.delayHours.toString() ||
        maxCount != rule.maxCount.toString() ||
        minIntervalDays != rule.minIntervalDays.toString() ||
        start != initialStart ||
        end != initialEnd ||
        template != initialTemplate
    val selectedTemplateIndex = templates.indexOfFirst { it.content.trim() == template.trim() }
    val accountStatus = buildString {
        append(account.loginState.label)
        if (!account.enabled) append(" · 账号已停用")
    }
    val delaySummary = delayHours.trim().toIntOrNull()?.let { "$it 小时" } ?: "—"
    val countSummary = maxCount.trim().toIntOrNull()?.let { "$it 次" } ?: "—"
    val intervalSummary = minIntervalDays.trim().toIntOrNull()?.let { "$it 天" } ?: "—"
    val previewText = if (template.isBlank()) {
        "填写追聊内容后，这里会显示预览"
    } else {
        TemplateRenderer.render(template, jobTitle = "岗位名", name = "你的称呼", extraVars = customVars)
    }

    fun attemptBack() {
        if (dirty) confirmDiscard = true else onBack()
    }

    BackHandler(enabled = dirty && pendingTemplate == null && !confirmDiscard) {
        attemptBack()
    }

    fun chooseTemplate(item: Template) {
        val current = template.trim()
        val isTemplateContent = current.isEmpty() || templates.any { it.content.trim() == current }
        if (isTemplateContent) {
            templateField = TextFieldValue(item.content, TextRange(item.content.length))
        } else {
            pendingTemplate = item
        }
    }

    fun save() {
        val delay = delayHours.trim().toIntOrNull()
        val max = maxCount.trim().toIntOrNull()
        val days = minIntervalDays.trim().toIntOrNull()
        val startMinute = Formatters.parseHHmm(start)
        val endMinute = Formatters.parseHHmm(end)
        when {
            delay == null || delay < 0 -> error = "等待小时数需为不小于 0 的整数"
            max == null || max < 0 -> error = "追聊次数需为不小于 0 的整数"
            days == null || days < 0 -> error = "最小间隔天数需为不小于 0 的整数"
            enabled && max == 0 -> error = "启用自动追聊时，最多追聊次数至少为 1"
            startMinute == null || endMinute == null -> error = "请选择有效的开始时间和结束时间"
            endMinute <= startMinute -> error = "结束时间需要晚于开始时间"
            template.isBlank() -> error = "请填写追聊话术"
            else -> {
                error = null
                onSave(
                    FollowUpRule(
                        accountId = account.id,
                        enabled = enabled,
                        delayHours = delay,
                        maxCount = max,
                        minIntervalDays = days,
                        startMinute = startMinute,
                        endMinute = endMinute,
                        template = template.trim(),
                    ),
                )
            }
        }
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        SubNav(title = "追聊设置", onBack = { attemptBack() })
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            IosCard(Modifier.padding(top = 10.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${account.platform.label} · ${account.nickname}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            accountStatus,
                            fontSize = 12.sp,
                            color = colors.secondary,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IosPill(
                        if (account.enabled) "已启用" else "已停用",
                        if (account.enabled) colors.green else colors.secondary,
                    )
                }
            }
            if (!account.enabled) {
                Text(
                    "账号已停用，保存后规则也不会执行。",
                    fontSize = 12.sp,
                    color = colors.red,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }

            SectionHeader("自动追聊")
            IosCard {
                IosRow(
                    title = "启用自动追聊",
                    subtitle = "关闭后不再自动追聊，仍可在会话页手动追聊",
                    trailing = { IosSwitch(enabled) { enabled = it } },
                )
            }

            SectionHeader("触发与频率")
            IosCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IosField(
                            value = delayHours,
                            onValueChange = { delayHours = it.filter(Char::isDigit) },
                            placeholder = "24",
                            label = "投递后等待回复（小时）",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                            required = true,
                        )
                        IosField(
                            value = maxCount,
                            onValueChange = { maxCount = it.filter(Char::isDigit) },
                            placeholder = "3",
                            label = "最多追聊次数",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                            required = true,
                        )
                    }
                    IosField(
                        value = minIntervalDays,
                        onValueChange = { minIntervalDays = it.filter(Char::isDigit) },
                        placeholder = "1",
                        label = "两次追聊最小间隔（天）",
                        keyboardType = KeyboardType.Number,
                        required = true,
                    )
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(colors.fill).padding(12.dp),
                    ) {
                        Text(
                            "投递后等待 $delaySummary 未回复\n每天 $start–$end 内发送 · 最多 $countSummary · 间隔至少 $intervalSummary",
                            fontSize = 12.sp,
                            color = colors.secondary,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }

            SectionHeader("发送时段")
            IosCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TimeField(
                            label = "每天开始时间",
                            value = start,
                            modifier = Modifier.weight(1f),
                            onClick = { pickerTarget = "start" },
                        )
                        TimeField(
                            label = "每天结束时间",
                            value = end,
                            modifier = Modifier.weight(1f),
                            onClick = { pickerTarget = "end" },
                        )
                    }
                    Text(
                        "仅在每天这个时段内发送；结束时间需晚于开始时间。",
                        fontSize = 12.sp,
                        color = colors.secondary,
                        lineHeight = 18.sp,
                    )
                }
            }

            SectionHeader("追聊内容")
            IosCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (templates.isNotEmpty()) {
                        Text("话术模板", fontSize = 12.sp, color = colors.secondary)
                        IosSegmented(
                            options = templates.map { it.name },
                            selectedIndex = selectedTemplateIndex,
                            onSelect = { chooseTemplate(templates[it]) },
                        )
                        Text(
                            "当前：${if (selectedTemplateIndex >= 0) templates[selectedTemplateIndex].name else "自定义内容"}。选择模板只替换内容，不会改变发送次数。",
                            fontSize = 12.sp,
                            color = colors.secondary,
                            lineHeight = 18.sp,
                        )
                    } else {
                        Text("暂无追聊模板，可直接编写下面的内容。", fontSize = 12.sp, color = colors.secondary)
                    }
                    val automationVars = VariableOrder.applyOrder(
                        listOf("{岗位}", "{姓名}"), builtinVarOrder,
                    ) { it }
                    Text("自动化变量", fontSize = 12.sp, color = colors.secondary)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        automationVars.forEach { token ->
                            VarChip(token) { insertToken(token) }
                        }
                    }
                    Text("自定义变量（可右划）", fontSize = 12.sp, color = colors.secondary)
                    if (customVars.isEmpty()) {
                        Text(
                            "暂无自定义变量，可在变量管理添加",
                            fontSize = 12.sp, color = colors.secondary,
                        )
                    } else {
                        val customScroll = rememberScrollState()
                        val canScrollForward by remember {
                            derivedStateOf { customScroll.canScrollForward }
                        }
                        val fadeAlpha by animateFloatAsState(
                            targetValue = if (canScrollForward) 1f else 0f,
                            label = "custom-var-fade",
                        )
                        Box(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().horizontalScroll(customScroll)
                                    .padding(end = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                customVars.keys.take(8).forEach { name ->
                                    VarChip("{$name}") { insertToken("{$name}") }
                                }
                                VarChip("更多 ›") { showVarSheet = true }
                            }
                            if (fadeAlpha > 0f) {
                                Box(
                                    Modifier.align(Alignment.CenterEnd).alpha(fadeAlpha),
                                ) {
                                    Box(
                                        Modifier.size(width = 44.dp, height = 44.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color.Transparent, colors.card),
                                                ),
                                            ),
                                    )
                                    Box(
                                        Modifier.align(Alignment.CenterEnd)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(colors.fill)
                                            .clickable {
                                                scope.launch {
                                                    customScroll.animateScrollTo(
                                                        customScroll.value + 180,
                                                    )
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("›", fontSize = 16.sp, color = colors.accentText)
                                    }
                                }
                            }
                        }
                    }
                    IosField(
                        value = templateField,
                        onValueChange = { templateField = it },
                        placeholder = "输入追聊内容",
                        label = "追聊内容",
                        singleLine = false,
                        minLines = 4,
                        required = true,
                        hint = "必填：点击上方变量可插入到光标处",
                    )
                    Text("发送预览", fontSize = 12.sp, color = colors.secondary)
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(colors.fill).padding(12.dp),
                    ) {
                        Text(
                            previewText,
                            fontSize = 14.sp,
                            color = if (template.isBlank()) colors.secondary else colors.text,
                            lineHeight = 21.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(100.dp))
        }
        error?.let { message ->
            Text(
                message,
                fontSize = 13.sp,
                color = colors.red,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
        }
        IosButton("保存设置", { save() }, Modifier.fillMaxWidth().padding(16.dp))
    }

    if (showVarSheet) {
        CustomVarSheet(
            customVars = customVars,
            onDismiss = { showVarSheet = false },
            onPick = { name ->
                insertToken("{$name}")
                showVarSheet = false
            },
        )
    }

    pickerTarget?.let { target ->
        val isStart = target == "start"
        val initialMinute = (
            Formatters.parseHHmm(if (isStart) start else end)
                ?: if (isStart) 9 * 60 else 21 * 60
            ).coerceIn(0, 23 * 60 + 59)
        TimePickerDialog(
            title = if (isStart) "选择开始时间" else "选择结束时间",
            initialMinute = initialMinute,
            onDismiss = { pickerTarget = null },
            onConfirm = { minute ->
                if (isStart) start = Formatters.minutesToHHmm(minute) else end = Formatters.minutesToHHmm(minute)
                pickerTarget = null
            },
        )
    }

    pendingTemplate?.let { target ->
        IosDialog(
            title = "替换追聊内容",
            onDismiss = { pendingTemplate = null },
            onConfirm = {
                templateField = TextFieldValue(target.content, TextRange(target.content.length))
                pendingTemplate = null
            },
            confirmText = "替换",
        ) {
            Text(
                "当前内容已被修改，将用模板「${target.name}」替换。",
                fontSize = 14.sp,
                color = colors.secondary,
                lineHeight = 20.sp,
            )
        }
    }

    if (confirmDiscard) {
        IosDialog(
            title = "放弃修改",
            onDismiss = { confirmDiscard = false },
            onConfirm = {
                confirmDiscard = false
                onBack()
            },
            confirmText = "放弃",
            destructive = true,
        ) {
            Text("当前修改尚未保存，返回后将丢失。", fontSize = 14.sp, color = colors.secondary, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun TimeField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(12.dp)
    Column(modifier) {
        Row(
            Modifier.padding(start = 4.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 12.sp, color = colors.secondary)
            Text(" *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.red)
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape)
                .background(colors.inputBackground)
                .border(1.dp, colors.separator, shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                value,
                fontSize = 16.sp,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "选择时间",
                tint = colors.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val colors = Ios.colors
    val state = rememberTimePickerState(
        initialHour = (initialMinute / 60).coerceIn(0, 23),
        initialMinute = initialMinute % 60,
        is24Hour = true,
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(22.dp))
                .background(colors.card).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            TimePicker(state = state)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IosButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    style = IosButtonStyle.Secondary,
                    height = 44.dp,
                )
                IosButton(
                    text = "确定",
                    onClick = { onConfirm(state.hour * 60 + state.minute) },
                    modifier = Modifier.weight(1f),
                    style = IosButtonStyle.Primary,
                    height = 44.dp,
                )
            }
        }
    }
}

@Composable
private fun VarChip(label: String, onClick: () -> Unit) {
    val colors = Ios.colors
    Box(
        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
            .background(colors.fill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.sp, color = colors.accentText, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomVarSheet(
    customVars: Map<String, String>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val colors = Ios.colors
    var query by remember { mutableStateOf("") }
    val filtered = if (query.isBlank()) {
        customVars.entries.toList()
    } else {
        val q = query.trim()
        customVars.entries.filter {
            it.key.contains(q, ignoreCase = true) || it.value.contains(q, ignoreCase = true)
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = colors.card,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(
                "自定义变量",
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.text,
            )
            IosSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索自定义变量",
                modifier = Modifier.padding(vertical = 10.dp),
            )
            if (filtered.isEmpty()) {
                Text(
                    "没有找到包含「${query.trim()}」的自定义变量，换个关键词或清空搜索。",
                    fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(filtered, key = { it.key }) { entry ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(entry.key) }
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "{${entry.key}}",
                                fontSize = 15.sp, color = colors.accentText,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                entry.value.ifBlank { "（空）" },
                                fontSize = 13.sp, color = colors.secondary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
