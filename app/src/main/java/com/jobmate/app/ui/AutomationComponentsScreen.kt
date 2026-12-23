package com.jobmate.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.AutomationComponentDef
import com.jobmate.app.core.AutomationComponents
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Platform
import com.jobmate.app.core.SelectorType
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

private fun componentPlatformTint(platform: Platform): Color = when (platform) {
    Platform.BOSS -> Color(0xFF129E96)
    Platform.ZHAOPIN -> Color(0xFF2B7BFF)
}

private data class PendingComponentEdit(
    val platform: Platform,
    val flow: String,
    val key: String,
    val label: String,
    val type: SelectorType,
    val value: String,
)

private data class EffectiveComponent(
    val label: String,
    val type: SelectorType,
    val value: String,
    val hasOverride: Boolean,
)

private data class FlowStep(
    val component: AutomationComponentDef? = null,
    val info: String = "",
)

private fun flowIcon(flow: String): ImageVector = when (flow) {
    "同步流程" -> Icons.Filled.Refresh
    "海投流程" -> Icons.Filled.Send
    "追聊流程" -> Icons.Filled.Email
    else -> Icons.Filled.Person
}

private fun flowBadge(flow: String): String = when (flow) {
    "同步流程" -> "全量同步"
    "海投流程" -> "逐屏循环"
    "追聊流程" -> "逐条处理"
    else -> "账号检测"
}

/** 按当前任务实际执行顺序组织步骤：可定位组件 + 固定系统步骤。 */
private fun buildFlowSteps(
    platform: Platform,
    flow: String,
    defs: List<AutomationComponentDef>,
    round: Int = 1,
): List<FlowStep> {
    val byKey = defs.associateBy { it.key }
    fun c(key: String): FlowStep {
        val def = byKey[key] ?: AutomationComponents.def(platform, key)
        return if (def != null) FlowStep(component = def) else FlowStep(info = key)
    }
    fun cs(key: String, note: String): FlowStep = c(key).copy(info = note)
    fun i(text: String) = FlowStep(info = text)
    return when (platform) {
        Platform.BOSS -> when (flow) {
            "同步流程" -> listOf(
                i("启动 BOSS直聘并进入消息页"), c("boss.tab_msgs"), i("等待消息页加载"),
                c("boss.all_category"), i("回到列表顶部，上滑逐页读取全部会话并记录公司"),
                i("同步完成后返回海投助手"),
            )
            "海投流程" -> {
                val jobSteps = listOf(
                    cs("boss.position_title", "点击职位标题进入详情，检查是否已沟通"),
                    c("boss.continue_chat"),
                    cs("boss.apply_now", "点击立即沟通/投递"),
                    c("boss.dialog_ok"),
                    cs("boss.chat_input", "进入聊天页，输入或粘贴打招呼内容"),
                    c("boss.send"),
                    i("校验发送结果并退出聊天页，返回职位列表"),
                )
                val setupSteps = listOf(
                    i("启动 BOSS直聘并校验当前账号"),
                    c("boss.tab_jobs"),
                    i("进入职位页后打开搜索"),
                    c("boss.search_entry"),
                    i("输入职位关键词"),
                    c("boss.search_submit"),
                    i("若方案配置了筛选条件，进入筛选并清除旧条件"),
                    c("boss.filter_entry"),
                    c("boss.filter_clear"),
                    i("按筛选方案选择条件"),
                    c("boss.filter_confirm"),
                )
                if (round <= 1) setupSteps + jobSteps else jobSteps
            }
            "追聊流程" -> listOf(
                i("启动 BOSS直聘并进入消息页"), c("boss.tab_msgs"), i("等待消息页加载"),
                i("打开消息页搜索框，搜索 HR 姓名"),
                i("核对公司名称一致的会话；找不到时移出待追聊并记录日志"),
                i("点击匹配会话进入聊天"), c("boss.chat_input"), i("输入追聊话术"), c("boss.send"),
                i("校验发送结果，返回消息页继续处理下一条会话"),
            )
            "账号流程" -> listOf(
                i("启动 BOSS直聘并回到主标签页"),
                cs("boss.tab_me", "切换到「我的」标签，判断账号登录状态与昵称"),
            )
            else -> defs.map { c(it.key) }
        }
        Platform.ZHAOPIN -> when (flow) {
            "同步流程" -> listOf(
                i("启动智联招聘并进入消息页"), c("zhaopin.tab_msgs"), i("等待消息页加载"),
                c("zhaopin.all_category"), i("回到列表顶部，上滑逐页读取全部会话并记录公司"),
                i("同步完成后返回海投助手"),
            )
            "海投流程" -> {
                val jobSteps = listOf(
                    i("点击职位标题进入详情，检查是否已沟通"),
                    c("zhaopin.apply_now"),
                    c("zhaopin.dialog_ok"),
                    c("zhaopin.applied_mark"),
                    cs("zhaopin.chat_entry", "进入沟通页，输入打招呼内容"),
                    c("zhaopin.chat_input"),
                    c("zhaopin.send"),
                    i("校验发送结果并返回职位列表"),
                )
                val setupSteps = listOf(
                    i("启动智联招聘并校验当前账号"),
                    c("zhaopin.tab_jobs"),
                    i("进入职位页后打开搜索"),
                    c("zhaopin.search_entry"),
                    i("输入职位关键词"),
                    c("zhaopin.search_submit"),
                    i("若方案填写城市或筛选条件，进入筛选并清除旧条件"),
                    c("zhaopin.filter_entry"),
                    c("zhaopin.filter_clear"),
                    i("按筛选方案选择条件"),
                    c("zhaopin.filter_confirm"),
                )
                if (round <= 1) setupSteps + jobSteps else jobSteps
            }
            "追聊流程" -> listOf(
                i("启动智联招聘并进入消息页"), c("zhaopin.tab_msgs"), i("等待消息页加载"),
                c("zhaopin.all_category"), i("固定在「全部」分类中，从列表顶部逐条向下查找目标联系人（不切换其他分类）"),
                i("点击目标会话进入聊天"), c("zhaopin.chat_input"), i("输入追聊话术"), c("zhaopin.send"),
                i("校验发送结果，返回列表继续处理下一条会话"),
            )
            "账号流程" -> listOf(
                i("启动智联招聘并回到主标签页"),
                cs("zhaopin.tab_me", "切换到「我的」标签，判断账号登录状态与昵称"),
            )
            else -> defs.map { c(it.key) }
        }
    }
}

@Composable
private fun FlowStepItem(
    index: Int,
    step: FlowStep,
    effective: EffectiveComponent?,
    tint: Color,
    selected: Boolean,
    onClick: (() -> Unit)?,
) {
    val colors = Ios.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(24.dp).clip(CircleShape)
                .background(if (step.component != null) tint.copy(alpha = 0.14f) else colors.fill)
                .border(
                    1.dp,
                    if (step.component != null) tint.copy(alpha = 0.32f) else colors.separator,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${index + 1}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (step.component != null) tint else colors.secondary,
            )
        }
        Spacer(Modifier.width(10.dp))
        if (step.component == null) {
            Text(
                step.info,
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f).padding(top = 3.dp),
            )
        } else {
            val shape = RoundedCornerShape(13.dp)
            Column(
                Modifier.weight(1f).clip(shape)
                    .background(if (selected) tint.copy(alpha = 0.08f) else colors.fill.copy(alpha = 0.62f))
                    .border(
                        if (selected) 1.5.dp else 1.dp,
                        if (selected) tint else colors.separator.copy(alpha = 0.6f),
                        shape,
                    )
                    .clickable(enabled = onClick != null) { onClick?.invoke() }
                    .padding(horizontal = 11.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        effective?.label ?: step.component.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "编辑",
                        tint = tint,
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (step.info.isNotBlank()) {
                    Text(
                        step.info,
                        fontSize = 11.sp,
                        color = colors.secondary,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
                if (effective != null) {
                    Row(
                        Modifier.padding(top = 7.dp).clip(RoundedCornerShape(8.dp))
                            .background(colors.card).padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(effective.type.label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = tint)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            effective.value,
                            fontSize = 10.sp,
                            color = colors.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationComponentsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var platformIndex by rememberSaveable { mutableStateOf(0) }
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var selectedDef by remember { mutableStateOf<AutomationComponentDef?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var draftLabel by remember { mutableStateOf("") }
    var draftType by remember { mutableStateOf(SelectorType.TEXT) }
    var draftValue by remember { mutableStateOf("") }
    var showExitDialog by remember { mutableStateOf(false) }
    val pending = remember { mutableStateMapOf<String, PendingComponentEdit>() }

    val platform = Platform.entries[platformIndex]
    val defs = AutomationComponents.definitions.filter { it.platform == platform }
    val tint = componentPlatformTint(platform)

    fun pendingId(def: AutomationComponentDef): String = def.platform.id + "|" + def.key

    fun effectiveOf(def: AutomationComponentDef): EffectiveComponent {
        pending[pendingId(def)]?.let {
            return EffectiveComponent(it.label, it.type, it.value, hasOverride = true)
        }
        val override = data.automationComponents.firstOrNull {
            it.platform == def.platform && it.key == def.key
        }
        return EffectiveComponent(
            label = override?.label?.ifBlank { def.label } ?: def.label,
            type = override?.type ?: def.defaultType,
            value = override?.value?.ifBlank { def.defaultValue } ?: def.defaultValue,
            hasOverride = override != null,
        )
    }

    fun syncPending(def: AutomationComponentDef, newLabel: String, newType: SelectorType, newValue: String) {
        val override = data.automationComponents.firstOrNull {
            it.platform == def.platform && it.key == def.key
        }
        val baseLabel = override?.label?.ifBlank { def.label } ?: def.label
        val baseType = override?.type ?: def.defaultType
        val baseValue = override?.value?.ifBlank { def.defaultValue } ?: def.defaultValue
        val id = pendingId(def)
        if (newLabel.trim() == baseLabel.trim() && newType == baseType && newValue.trim() == baseValue.trim()) {
            pending.remove(id)
        } else {
            pending[id] = PendingComponentEdit(def.platform, def.flow, def.key, newLabel, newType, newValue)
        }
    }

    fun selectComponent(def: AutomationComponentDef) {
        selectedDef = def
        selectedKey = def.key
        val current = effectiveOf(def)
        draftLabel = current.label
        draftType = current.type
        draftValue = current.value
        showEditDialog = true
    }

    fun savePending(onDone: () -> Unit = {}) {
        val edits = pending.values.toList()
        if (edits.isEmpty()) {
            onDone()
            return
        }
        if (edits.any { it.label.trim().isEmpty() || it.value.trim().isEmpty() }) {
            context.toast("请填写组件名称和定位内容")
            return
        }
        scope.launch {
            edits.forEach { edit ->
                app.store.saveAutomationComponent(
                    platform = edit.platform,
                    key = edit.key,
                    label = edit.label.trim(),
                    type = edit.type,
                    value = edit.value.trim(),
                    flow = edit.flow,
                )
            }
            pending.clear()
            context.toast("已保存 ${edits.size} 项修改")
            onDone()
        }
    }

    fun handleBack() {
        if (pending.isNotEmpty()) showExitDialog = true else onBack()
    }

    BackHandler { handleBack() }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        SubNav(title = "自动化组件", onBack = { handleBack() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(8.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(tint.copy(alpha = 0.16f), colors.card, colors.blue.copy(alpha = 0.05f)),
                            ),
                        )
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                            .background(tint.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Build,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("自动化组件", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                        Text(
                            "按真实执行顺序查看流程，点击步骤调整定位",
                            fontSize = 12.sp,
                            color = colors.secondary,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Platform.entries.forEachIndexed { index, item ->
                        val selected = index == platformIndex
                        val itemTint = componentPlatformTint(item)
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(13.dp))
                                .background(if (selected) itemTint else colors.fill)
                                .clickable {
                                    platformIndex = index
                                    selectedKey = null
                                    selectedDef = null
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                Modifier.size(7.dp).clip(CircleShape)
                                    .background(if (selected) Color.White else itemTint),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                item.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) Color.White else colors.text,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Text(
                "执行流程",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondary,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
            )

            val flowNames = listOf("同步流程", "海投流程", "追聊流程", "账号流程")
            flowNames.forEach { flowName ->
                val flowRounds = if (flowName == "海投流程") {
                    listOf(
                        buildFlowSteps(platform, flowName, defs, round = 1),
                        buildFlowSteps(platform, flowName, defs, round = 2),
                    )
                } else {
                    listOf(buildFlowSteps(platform, flowName, defs))
                }
                IosCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp))
                                .background(tint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                flowIcon(flowName),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(flowName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                            Text(
                                if (flowRounds.size > 1) {
                                    "每个职位为一轮 · 第 2 轮起循环"
                                } else {
                                    "${flowRounds.first().size} 步 · 按实际执行顺序"
                                },
                                fontSize = 11.sp,
                                color = colors.secondary,
                            )
                        }
                        Box(
                            Modifier.clip(RoundedCornerShape(999.dp)).background(tint.copy(alpha = 0.1f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                flowBadge(flowName),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = tint,
                            )
                        }
                    }
                    if (flowRounds.size > 1) {
                        Text(
                            "第 1 轮包含关键词搜索与筛选；第 2 轮起直接点击职位标题继续投递",
                            fontSize = 11.sp,
                            color = colors.secondary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                        )
                    }
                    IosDivider(inset = 14.dp)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        flowRounds.forEachIndexed { roundIndex, steps ->
                            Column(
                                Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (flowRounds.size > 1) {
                                    Box(
                                        Modifier.clip(RoundedCornerShape(10.dp))
                                            .background(tint.copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            if (roundIndex == 0) "第 1 轮" else "第 2 轮起",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tint,
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                Column(
                                    Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    steps.forEachIndexed { index, step ->
                                        val def = step.component
                                        FlowStepItem(
                                            index = index,
                                            step = step,
                                            effective = def?.let { effectiveOf(it) },
                                            tint = tint,
                                            selected = def != null && def.key == selectedKey,
                                            onClick = if (def != null) {
                                                { selectComponent(def) }
                                            } else {
                                                null
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (flowRounds.size > 1) {
                        Text(
                            "当前屏剩余职位处理完后上滑进入下一屏，再按第 2 轮起流程继续投递。",
                            fontSize = 11.sp,
                            color = colors.secondary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                        )
                    }
                }
            }
            Text(
                "点击带编辑图标的步骤即可修改；修改会暂存，底部统一保存。",
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            Spacer(Modifier.height(24.dp))
        }

        if (pending.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().background(colors.card).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(colors.blue))
                Text(
                    "有 ${pending.size} 项修改未保存",
                    fontSize = 13.sp,
                    color = colors.secondary,
                    modifier = Modifier.weight(1f),
                )
                IosButton(
                    text = "保存修改",
                    onClick = { savePending() },
                    modifier = Modifier.width(130.dp),
                    height = 44.dp,
                )
            }
        }
    }

    if (showEditDialog && selectedDef != null) {
        val def = selectedDef!!
        val defTint = componentPlatformTint(def.platform)
        IosDialog(
            title = "编辑组件",
            onDismiss = { showEditDialog = false },
            onConfirm = {
                if (draftLabel.trim().isEmpty() || draftValue.trim().isEmpty()) {
                    context.toast("请填写组件名称和定位内容")
                } else {
                    syncPending(def, draftLabel, draftType, draftValue)
                    showEditDialog = false
                    context.toast("已加入待保存修改")
                }
            },
            confirmText = "保存",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                            .background(defTint.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Build,
                            contentDescription = null,
                            tint = defTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            def.flow,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = defTint,
                        )
                        Text(
                            def.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(def.description, fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp)
                IosField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    placeholder = "例如：立即沟通按钮",
                    label = "组件名称",
                    required = true,
                )
                Text("定位方式", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.secondary)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectorType.entries.forEach { type ->
                        val selected = type == draftType
                        Box(
                            Modifier.clip(RoundedCornerShape(999.dp))
                                .background(if (selected) defTint.copy(alpha = 0.14f) else colors.fill)
                                .border(
                                    1.dp,
                                    if (selected) defTint else colors.separator,
                                    RoundedCornerShape(999.dp),
                                )
                                .clickable { draftType = type }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                type.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) defTint else colors.text,
                            )
                        }
                    }
                }
                IosField(
                    value = draftValue,
                    onValueChange = { draftValue = it },
                    placeholder = "输入定位内容",
                    label = "定位内容",
                    required = true,
                    hint = "默认：${def.defaultType.label} · ${def.defaultValue}",
                )
                if (effectiveOf(def).hasOverride) {
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                            scope.launch {
                                app.store.resetAutomationComponent(def.platform, def.key)
                                pending.remove(pendingId(def))
                                draftLabel = def.label
                                draftType = def.defaultType
                                draftValue = def.defaultValue
                                showEditDialog = false
                                context.toast("已恢复默认组件定位")
                            }
                        }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = colors.red,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "恢复默认",
                            fontSize = 13.sp,
                            color = colors.red,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }

    if (showExitDialog) {
        IosDialog(
            title = "有未保存的修改",
            onDismiss = { showExitDialog = false },
            onConfirm = {
                savePending {
                    showExitDialog = false
                    onBack()
                }
            },
            confirmText = "保存并退出",
            dismissText = "取消",
        ) {
            Text(
                "当前有 ${pending.size} 项组件修改尚未保存，是否保存后退出？",
                fontSize = 14.sp, color = colors.text, lineHeight = 21.sp,
            )
            Text(
                "不保存并退出",
                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.red,
                modifier = Modifier.clickable {
                    pending.clear()
                    showExitDialog = false
                    onBack()
                }.padding(vertical = 6.dp),
            )
        }
    }
}
