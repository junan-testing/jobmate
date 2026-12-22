package com.jobmate.app.ui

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.ThemeColorSlot
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.HsvColorWheel
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

private val themeColorPresets = listOf(
    0xFFFFFFFF.toInt(), 0xFFF4F6FB.toInt(), 0xFFEEF3FA.toInt(), 0xFF111827.toInt(),
    0xFF1F2937.toInt(), 0xFF0071EC.toInt(), 0xFF129E96.toInt(), 0xFF22C55E.toInt(),
    0xFFF59E0B.toInt(), 0xFFEF4444.toInt(), 0xFF8B5CF6.toInt(), 0xFFEC4899.toInt(),
    0xFF14B8A6.toInt(), 0xFFF97316.toInt(),
)

private fun parseThemeColorInput(input: String): Int? {
    val s = input.trim().removePrefix("#")
    if (s.length != 6 && s.length != 8) return null
    val raw = s.toLongOrNull(16) ?: return null
    return if (s.length == 6) (0xFF000000L or raw).toInt() else raw.toInt()
}

private fun themeColorHex(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceSettingsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var editingSlot by remember { mutableStateOf<ThemeColorSlot?>(null) }
    var hexInput by remember { mutableStateOf("") }
    var previewArgB by remember { mutableStateOf(0xFFFFFFFF.toInt()) }
    var dialogError by remember { mutableStateOf<String?>(null) }
    var bubbleAlpha by remember(data.themeConfig.bubbleAlpha) {
        mutableStateOf(data.themeConfig.bubbleAlpha ?: 1f)
    }

    fun openEditor(slot: ThemeColorSlot) {
        val current = data.themeConfig.valueOf(slot) ?: slot.defaultColor
        editingSlot = slot
        hexInput = themeColorHex(current)
        previewArgB = current
        dialogError = null
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        SubNav(title = "颜色与外观", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                "可调整气泡颜色与透明度、主题色，以及未选中组件、输入框和提示框的统一颜色。修改后立即生效。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            SectionHeader("颜色设置", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                ThemeColorSlot.entries.forEachIndexed { index, slot ->
                    if (index > 0) IosDivider(inset = 16.dp)
                    val override = data.themeConfig.valueOf(slot)
                    val current = override ?: slot.defaultColor
                    IosRow(
                        title = slot.label,
                        subtitle = if (override == null) slot.description else "${slot.description} · 已自定义",
                        showChevron = true,
                        onClick = { openEditor(slot) },
                        trailing = {
                            Box(
                                Modifier.size(24.dp).clip(CircleShape)
                                    .background(Color(current))
                                    .border(1.dp, colors.separator, CircleShape),
                            )
                        },
                    )
                }
            }
            SectionHeader("气泡", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("气泡透明度", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.text, modifier = Modifier.weight(1f))
                        Text("${(bubbleAlpha * 100).toInt()}%", fontSize = 13.sp, color = colors.secondary)
                    }
                    Slider(
                        value = bubbleAlpha,
                        onValueChange = { bubbleAlpha = it },
                        onValueChangeFinished = {
                            scope.launch { app.store.setBubbleAlpha(bubbleAlpha) }
                        },
                        valueRange = 0.2f..1f,
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "透明度越低，气泡越透明；保存后立即生效。",
                            fontSize = 12.sp, color = colors.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        if (data.themeConfig.bubbleAlpha != null) {
                            Text(
                                "恢复默认",
                                fontSize = 12.sp, color = colors.red,
                                modifier = Modifier.clickable {
                                    bubbleAlpha = 1f
                                    scope.launch { app.store.setBubbleAlpha(1f) }
                                }.padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            Text(
                "气泡颜色和透明度用于悬浮窗；主题色会影响按钮、选中态和进度条；未选中组件、输入框和提示框会统一使用对应颜色。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    editingSlot?.let { slot ->
        val override = data.themeConfig.valueOf(slot)
        IosDialog(
            title = "编辑：${slot.label}",
            onDismiss = { editingSlot = null },
            onConfirm = {
                val parsed = parseThemeColorInput(hexInput)
                if (parsed == null) {
                    dialogError = "请输入正确的颜色值，例如 #3B82F6"
                } else {
                    scope.launch {
                        app.store.setThemeColor(slot, parsed)
                        editingSlot = null
                        context.toast("已保存${slot.label}")
                    }
                }
            },
            confirmText = "保存",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(slot.description, fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(42.dp).clip(CircleShape).background(Color(previewArgB))
                            .border(1.dp, colors.separator, CircleShape),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(themeColorHex(previewArgB), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.text)
                }
                HsvColorWheel(
                    color = previewArgB,
                    onColorChange = {
                        previewArgB = it
                        hexInput = themeColorHex(it)
                        dialogError = null
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                val hsv = remember(previewArgB) {
                    FloatArray(3).also { android.graphics.Color.colorToHSV(previewArgB, it) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("亮度", fontSize = 13.sp, color = colors.secondary)
                    Slider(
                        value = hsv[2].coerceIn(0.18f, 1f),
                        onValueChange = { value ->
                            val adjusted = android.graphics.Color.HSVToColor(
                                floatArrayOf(hsv[0], hsv[1], value.coerceIn(0.18f, 1f), 1f),
                            )
                            previewArgB = adjusted
                            hexInput = themeColorHex(adjusted)
                            dialogError = null
                        },
                        valueRange = 0.18f..1f,
                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                    )
                }
                Text("预设颜色", fontSize = 13.sp, color = colors.secondary)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    themeColorPresets.forEach { argb ->
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Color(argb))
                                .border(
                                    if (argb == previewArgB) 2.dp else 1.dp,
                                    if (argb == previewArgB) colors.blue else colors.separator,
                                    CircleShape,
                                )
                                .clickable {
                                    previewArgB = argb
                                    hexInput = themeColorHex(argb)
                                    dialogError = null
                                },
                        )
                    }
                }
                IosField(
                    value = hexInput,
                    onValueChange = { value ->
                        hexInput = value
                        parseThemeColorInput(value)?.let {
                            previewArgB = it
                            dialogError = null
                        }
                    },
                    placeholder = "#RRGGBB",
                    label = "自定义颜色",
                    hint = "输入 6 位十六进制颜色，例如 #3B82F6",
                )
                dialogError?.let { Text(it, fontSize = 12.sp, color = colors.red) }
                if (override != null) {
                    Text(
                        "恢复默认",
                        fontSize = 13.sp, color = colors.red, fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable {
                            scope.launch {
                                app.store.setThemeColor(slot, null)
                                editingSlot = null
                                context.toast("已恢复${slot.label}默认色")
                            }
                        }.padding(vertical = 6.dp),
                    )
                }
            }
        }
    }
}
