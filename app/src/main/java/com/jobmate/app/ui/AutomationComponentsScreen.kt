package com.jobmate.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.AutomationComponentDef
import com.jobmate.app.core.AutomationComponentOverride
import com.jobmate.app.core.AutomationComponents
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Platform
import com.jobmate.app.core.SelectorType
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationComponentsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var platformIndex by rememberSaveable { mutableStateOf(0) }
    var editingDef by remember { mutableStateOf<AutomationComponentDef?>(null) }
    var editingOverride by remember { mutableStateOf<AutomationComponentOverride?>(null) }
    var label by remember { mutableStateOf("") }
    var selectorType by remember { mutableStateOf(SelectorType.TEXT) }
    var selectorValue by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }

    fun openEditor(def: AutomationComponentDef) {
        val override = data.automationComponents.firstOrNull {
            it.platform == def.platform && it.key == def.key
        }
        editingDef = def
        editingOverride = override
        label = override?.label?.ifBlank { def.label } ?: def.label
        selectorType = override?.type ?: def.defaultType
        selectorValue = override?.value?.ifBlank { def.defaultValue } ?: def.defaultValue
        dialogError = null
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        SubNav(title = "自动化组件", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                "选择招聘软件，按流程查看和管理组件定位。修改保存后立即生效；自动化会优先使用自定义定位，再回退到内置备选。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Platform.entries.forEachIndexed { index, platform ->
                        val selected = index == platformIndex
                        val tint = componentPlatformTint(platform)
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tint.copy(alpha = 0.14f) else colors.fill)
                                .clickable { platformIndex = index }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                platform.label,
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

            val platform = Platform.entries[platformIndex]
            val tint = componentPlatformTint(platform)
            val flows = AutomationComponents.definitions
                .filter { it.platform == platform }
                .groupBy { it.flow }
            flows.forEach { (flow, defs) ->
                SectionHeader(flow, Modifier.padding(start = 16.dp))
                IosCard(Modifier.padding(horizontal = 16.dp)) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        defs.forEachIndexed { index, def ->
                            val override = data.automationComponents.firstOrNull {
                                it.platform == def.platform && it.key == def.key
                            }
                            val type = override?.type ?: def.defaultType
                            val value = override?.value?.ifBlank { def.defaultValue } ?: def.defaultValue
                            val title = override?.label?.ifBlank { def.label } ?: def.label
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        Modifier.size(24.dp).clip(CircleShape)
                                            .background(tint.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "${index + 1}",
                                            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tint,
                                        )
                                    }
                                    if (index < defs.lastIndex) {
                                        Box(
                                            Modifier.width(2.dp).height(42.dp)
                                                .background(colors.separator.copy(alpha = 0.6f)),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                        .background(colors.fill)
                                        .clickable { openEditor(def) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            title,
                                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                            color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (override != null) {
                                            Text(
                                                "已自定义",
                                                fontSize = 11.sp, fontWeight = FontWeight.Medium, color = tint,
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Icon(
                                            Icons.Filled.KeyboardArrowRight,
                                            contentDescription = "编辑组件",
                                            tint = colors.tertiary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Text(
                                        "${type.label}：$value",
                                        fontSize = 12.sp, color = colors.secondary,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    editingDef?.let { def ->
        IosDialog(
            title = "编辑组件",
            onDismiss = { editingDef = null },
            onConfirm = {
                val newLabel = label.trim()
                val newValue = selectorValue.trim()
                if (newLabel.isEmpty() || newValue.isEmpty()) {
                    dialogError = "请填写组件名称和定位内容"
                } else {
                    scope.launch {
                        app.store.saveAutomationComponent(
                            platform = def.platform,
                            key = def.key,
                            label = newLabel,
                            type = selectorType,
                            value = newValue,
                        )
                        editingDef = null
                        context.toast("已保存组件定位")
                    }
                }
            },
            confirmText = "保存",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    def.description,
                    fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                )
                IosField(
                    value = label,
                    onValueChange = { label = it },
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
                        val selected = type == selectorType
                        Box(
                            Modifier.clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.accentFill else colors.fill)
                                .clickable { selectorType = type }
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
                    value = selectorValue,
                    onValueChange = { selectorValue = it },
                    placeholder = "输入定位内容",
                    label = "定位内容",
                    required = true,
                    hint = "默认：${def.defaultType.label} · ${def.defaultValue}",
                )
                dialogError?.let {
                    Text(it, fontSize = 12.sp, color = colors.red)
                }
                if (editingOverride != null) {
                    Text(
                        "恢复默认",
                        fontSize = 13.sp, color = colors.red, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable {
                            scope.launch {
                                app.store.resetAutomationComponent(def.platform, def.key)
                                editingDef = null
                                context.toast("已恢复默认组件定位")
                            }
                        }.padding(vertical = 6.dp),
                    )
                }
            }
        }
    }
}
