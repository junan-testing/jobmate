package com.jobmate.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.SectionHeader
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

/** 按当前任务实际执行顺序组织步骤：可定位组件 + 固定系统步骤。 */
private fun buildFlowSteps(
    platform: Platform,
    flow: String,
    defs: List<AutomationComponentDef>,
): List<FlowStep> {
    val byKey = defs.associateBy { it.key }
    fun c(key: String): FlowStep {
        val def = byKey[key] ?: AutomationComponents.def(platform, key)
        return if (def != null) FlowStep(component = def) else FlowStep(info = key)
    }
    fun i(text: String) = FlowStep(info = text)
    return when (platform) {
        Platform.BOSS -> when (flow) {
            "同步流程" -> listOf(
                i("启动 BOSS直聘并进入消息页"), c("boss.tab_msgs"), i("等待消息页加载"),
                c("boss.all_category"), i("回到列表顶部，上滑逐页读取全部会话并记录公司"),
                i("同步完成后返回海投助手"),
            )
            "海投流程" -> listOf(
                i("启动 BOSS直聘并校验当前账号"), c("boss.tab_jobs"), c("boss.search_entry"),
                i("输入职位关键词"), c("boss.search_submit"),
                i("若方案配置了筛选条件"),
                c("boss.filter_entry"), c("boss.filter_clear"), i("按筛选方案选择条件"), c("boss.filter_confirm"),
                i("扫描当前屏职位，按从上到下顺序处理"),
                c("boss.position_title"), i("检查职位是否已沟通"),
                c("boss.apply_now"), c("boss.continue_chat"), c("boss.dialog_ok"),
                c("boss.chat_input"), i("输入/粘贴打招呼内容并等待发送按钮可用"), c("boss.send"),
                i("校验发送结果并返回职位列表"),
                i("本屏剩余职位处理完后再上滑下一屏"),
            )
            "追聊流程" -> listOf(
                i("启动 BOSS直聘并进入消息页"), c("boss.tab_msgs"), i("等待消息页加载"),
                c("boss.all_category"), i("固定在「全部」分类中，从列表顶部逐条向下查找目标联系人（不切换其他分类）"),
                i("点击目标会话进入聊天"), c("boss.chat_input"), i("输入追聊话术"), c("boss.send"),
                i("校验发送结果，返回列表继续处理下一条会话"),
            )
            "账号流程" -> listOf(
                i("启动 BOSS直聘并回到主标签页"), c("boss.tab_me"), c("boss.settings"),
                c("boss.switch_account"), i("选择目标账号并校验昵称"),
            )
            else -> defs.map { c(it.key) }
        }
        Platform.ZHAOPIN -> when (flow) {
            "同步流程" -> listOf(
                i("启动智联招聘并进入消息页"), c("zhaopin.tab_msgs"), i("等待消息页加载"),
                c("zhaopin.all_category"), i("回到列表顶部，上滑逐页读取全部会话并记录公司"),
                i("同步完成后返回海投助手"),
            )
            "海投流程" -> listOf(
                i("启动智联招聘并校验当前账号"), c("zhaopin.tab_jobs"), c("zhaopin.search_entry"),
                i("输入职位关键词"), c("zhaopin.search_submit"),
                i("若方案填写城市，先在顶部切换城市"), c("zhaopin.filter_entry"), c("zhaopin.filter_clear"),
                i("按筛选方案选择条件"), c("zhaopin.filter_confirm"),
                i("扫描当前屏职位，按从上到下顺序处理"), i("点击职位标题进入详情，检查是否已沟通"),
                c("zhaopin.apply_now"), c("zhaopin.dialog_ok"), c("zhaopin.applied_mark"),
                c("zhaopin.chat_entry"), c("zhaopin.chat_input"), i("输入打招呼内容"), c("zhaopin.send"),
                i("返回职位列表"), i("本屏剩余职位处理完后再上滑下一屏"),
            )
            "追聊流程" -> listOf(
                i("启动智联招聘并进入消息页"), c("zhaopin.tab_msgs"), i("等待消息页加载"),
                c("zhaopin.all_category"), i("固定在「全部」分类中，从列表顶部逐条向下查找目标联系人（不切换其他分类）"),
                i("点击目标会话进入聊天"), c("zhaopin.chat_input"), i("输入追聊话术"), c("zhaopin.send"),
                i("校验发送结果，返回列表继续处理下一条会话"),
            )
            "账号流程" -> listOf(
                i("启动智联招聘并回到主标签页"), c("zhaopin.tab_me"), c("zhaopin.settings"),
                c("zhaopin.switch_account"), i("选择目标账号并校验昵称"),
            )
            else -> defs.map { c(it.key) }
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
            Text(
                "选择招聘软件，按实际任务执行顺序以思维导图查看组件。点击任意步骤即可修改名称、定位方式与定位内容；有修改时底部出现保存按钮，直接返回也会提醒保存。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Platform.entries.forEachIndexed { index, item ->
                        val selected = index == platformIndex
                        val tint = componentPlatformTint(item)
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tint.copy(alpha = 0.14f) else colors.fill)
                                .clickable {
                                    platformIndex = index
                                    selectedKey = null
                                    selectedDef = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                item.label,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) tint else colors.text,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            val tint = componentPlatformTint(platform)
            val flowNames = listOf("同步流程", "海投流程", "追聊流程", "账号流程")
            flowNames.forEach { flowName ->
                val rounds = if (flowName == "海投流程") 2 else 1
                val flowSteps = buildFlowSteps(platform, flowName, defs)
                IosCard(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.14f))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(platform.label, fontSize = 11.sp, color = tint, fontWeight = FontWeight.Medium)
                                Text(flowName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                            }
                        }
                        if (rounds > 1) {
                            Text(
                                "每个职位为一轮，以下按顺序展示第 1 轮与第 2 轮",
                                fontSize = 11.sp, color = colors.secondary,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        MindMapBranchConnector(rounds, tint.copy(alpha = 0.45f))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            repeat(rounds) { round ->
                                Column(
                                    Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    if (rounds > 1) {
                                        Box(
                                            Modifier.clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = 0.12f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text(
                                                "第 ${round + 1} 轮",
                                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tint,
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    flowSteps.forEachIndexed { index, step ->
                                        val def = step.component
                                        if (def == null) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Box(
                                                    Modifier.padding(top = 5.dp).size(4.dp).clip(CircleShape)
                                                        .background(tint.copy(alpha = 0.55f)),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    step.info,
                                                    fontSize = 11.sp,
                                                    color = colors.secondary,
                                                    lineHeight = 15.sp,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        } else {
                                            val eff = effectiveOf(def)
                                            val selected = def.key == selectedKey
                                            val shape = RoundedCornerShape(12.dp)
                                            Column(
                                                Modifier.fillMaxWidth().clip(shape)
                                                    .background(colors.card)
                                                    .border(
                                                        if (selected) 1.5.dp else 1.dp,
                                                        if (selected) tint else colors.separator,
                                                        shape,
                                                    )
                                                    .clickable { selectComponent(def) }
                                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        "${index + 1}. ${eff.label}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.text,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        "编辑",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = tint,
                                                    )
                                                }
                                                Text(
                                                    "${eff.type.label}：${eff.value}",
                                                    fontSize = 10.sp,
                                                    color = colors.secondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 14.sp,
                                                    modifier = Modifier.padding(top = 3.dp),
                                                )
                                            }
                                        }
                                        if (index < flowSteps.lastIndex) {
                                            Box(
                                                Modifier.width(2.dp).height(10.dp)
                                                    .background(tint.copy(alpha = 0.3f)),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Text(
                "点击上方思维导图中的任意可编辑步骤即可打开编辑弹窗；修改尚未保存时底部会出现保存按钮。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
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
                Text(
                    "有 ${pending.size} 项修改未保存",
                    fontSize = 13.sp, color = colors.secondary,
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
            confirmText = "确定",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(def.description, fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp)
                IosField(
                    value = draftLabel,
                    onValueChange = { draftLabel = it },
                    placeholder = "例如：立即沟通按钮",
                    label = "组件名称",
                    required = true,
                )
                Text("定位方式", fontSize = 13.sp, color = colors.secondary)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SelectorType.entries.forEach { type ->
                        val selected = type == draftType
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.accentFill else colors.fill)
                                .clickable { draftType = type }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                type.label,
                                fontSize = 14.sp,
                                color = if (selected) Color.White else colors.text,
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
                    Text(
                        "恢复默认",
                        fontSize = 13.sp, color = colors.red, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable {
                            scope.launch {
                                app.store.resetAutomationComponent(def.platform, def.key)
                                pending.remove(pendingId(def))
                                draftLabel = def.label
                                draftType = def.defaultType
                                draftValue = def.defaultValue
                                showEditDialog = false
                                context.toast("已恢复默认组件定位")
                            }
                        }.padding(vertical = 6.dp),
                    )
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

@Composable
private fun MindMapBranchConnector(count: Int, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(18.dp)) {
        val w = size.width
        val h = size.height
        val stroke = 2.dp.toPx()
        if (count <= 1) {
            drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = stroke)
            return@Canvas
        }
        val xs = (0 until count).map { w * (it + 0.5f) / count }
        drawLine(color, Offset(w / 2f, 0f), Offset(w / 2f, h * 0.45f), strokeWidth = stroke)
        drawLine(color, Offset(xs.first(), h * 0.45f), Offset(xs.last(), h * 0.45f), strokeWidth = stroke)
        xs.forEach { x ->
            drawLine(color, Offset(x, h * 0.45f), Offset(x, h), strokeWidth = stroke)
        }
    }
}
