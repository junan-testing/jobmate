package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.data.DataStore
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosRow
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
    onBack: () -> Unit,
    onSave: (FollowUpRule) -> Unit,
) {
    val colors = Ios.colors
    var enabled by remember { mutableStateOf(rule.enabled) }
    var delayHours by remember { mutableStateOf(rule.delayHours.toString()) }
    var maxCount by remember { mutableStateOf(rule.maxCount.toString()) }
    var minIntervalDays by remember { mutableStateOf(rule.minIntervalDays.toString()) }
    var start by remember { mutableStateOf(Formatters.minutesToHHmm(rule.startMinute)) }
    var end by remember { mutableStateOf(Formatters.minutesToHHmm(rule.endMinute)) }
    var template by remember {
        mutableStateOf(rule.template.ifBlank { templates.firstOrNull()?.content ?: DataStore.DEFAULT_FOLLOW_UP_TEMPLATE })
    }
    var error by remember { mutableStateOf<String?>(null) }
    var pickerTarget by remember { mutableStateOf<String?>(null) }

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
            startMinute == null || endMinute == null -> error = "时间格式应为 HH:mm，例如 09:00"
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
        SubNav(
            title = "追聊设置",
            onBack = onBack,
            trailing = {
                TextButton(onClick = { save() }) { Text("保存", fontSize = 16.sp, color = colors.accentText) }
            },
        )
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(
                "${account.platform.label} · ${account.nickname}",
                fontSize = 13.sp, color = colors.secondary,
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp),
            )

            SectionHeader("基本设置")
            IosCard {
                IosRow(
                    title = "启用自动追聊",
                    subtitle = "关闭后不再自动追聊，仍可在会话页手动追聊",
                    trailing = { IosSwitch(enabled) { enabled = it } },
                )
            }

            SectionHeader("什么时候追聊")
            IosCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IosField(delayHours, { delayHours = it.filter(Char::isDigit) }, "24", label = "投递后等待（小时）", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true)
                        IosField(maxCount, { maxCount = it.filter(Char::isDigit) }, "3", label = "最多追聊次数", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f), required = true)
                    }
                    IosField(minIntervalDays, { minIntervalDays = it.filter(Char::isDigit) }, "1", label = "两次追聊最小间隔（天）", keyboardType = KeyboardType.Number, required = true)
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
                        "每次追聊后会标记「今日已追聊」，当天不会重复；对方回复后自动停止；到达次数上限后不再自动发送。",
                        fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                    )
                }
            }

            SectionHeader("追聊说点什么")
            IosCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (templates.isNotEmpty()) {
                        Text("点一下用现成的话术（系统自动带入岗位和公司）", fontSize = 12.sp, color = colors.secondary)
                        templates.forEach { item ->
                            Box(
                                Modifier.clip(RoundedCornerShape(10.dp)).background(colors.fill)
                                    .clickable { template = item.content }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(item.name, fontSize = 13.sp, color = colors.accentText)
                            }
                        }
                    }
                    IosField(
                        value = template,
                        onValueChange = { template = it },
                        placeholder = "输入追聊内容",
                        label = "追聊内容",
                        singleLine = false,
                        minLines = 3,
                        required = true,
                        hint = "必填：系统会自动带入岗位名、公司名和姓名变量",
                    )
                    Text(
                        "预览：" + template.replace("{岗位}", "岗位名").replace("{公司}", "公司名").replace("{姓名}", "你的称呼"),
                        fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                    )
                }
            }
            error?.let { Text(it, color = colors.red, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp, start = 4.dp)) }
            Spacer(Modifier.height(100.dp))
        }
        IosButton("保存设置", { save() }, Modifier.fillMaxWidth().padding(16.dp))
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
