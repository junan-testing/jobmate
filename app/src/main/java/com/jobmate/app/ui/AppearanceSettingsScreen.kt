package com.jobmate.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.AppIconStyle
import com.jobmate.app.core.AppThemeMode
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.ThemeColorSlot
import com.jobmate.app.core.ThemePalettes
import com.jobmate.app.R
import com.jobmate.app.ui.components.ColorGradientSlider
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosSwitch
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

@Composable
private fun ModePreviewCard(
    mode: AppThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(96.dp).clip(shape)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) colors.accentText else colors.separator,
                    shape = shape,
                )
                .background(colors.card)
                .padding(6.dp),
        ) {
            if (mode == AppThemeMode.SYSTEM) {
                Row(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))) {
                    ModePreviewMock(light = true, modifier = Modifier.weight(1f).fillMaxHeight())
                    ModePreviewMock(light = false, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                ModePreviewMock(
                    light = mode == AppThemeMode.LIGHT,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp)),
                )
            }
        }
        Text(
            mode.label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.accentText else colors.secondary,
        )
    }
}

@Composable
private fun ModePreviewMock(light: Boolean, modifier: Modifier = Modifier) {
    val colors = Ios.colors
    val bg = if (light) Color(0xFFF4F6FB) else Color(0xFF0B0E14)
    val card = if (light) Color(0xFFFFFFFF) else Color(0xFF171B24)
    val line = if (light) Color(0xFFD2DCEB) else Color(0xFF394252)
    val accent = if (light) colors.blue else Color(0xFF3F9EFF)
    Column(
        modifier.background(bg).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(34.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(line))
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        }
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(4.dp)).background(card))
        Box(Modifier.width(42.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(line))
        Box(Modifier.width(54.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(line))
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(5.dp)).background(card))
    }
}

@Composable
private fun IconStylePreview(
    style: AppIconStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(16.dp)
    val previewIcons: List<ImageVector> = listOf(
        Icons.Filled.Search, Icons.Filled.Email, Icons.Filled.PlayArrow, Icons.Filled.Send,
    )
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(96.dp).clip(shape)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) colors.accentText else colors.separator,
                    shape = shape,
                )
                .background(colors.card)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    previewIcons.take(2).forEach { icon -> IconStyleSample(style, icon) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    previewIcons.drop(2).forEach { icon -> IconStyleSample(style, icon) }
                }
            }
        }
        Text(
            style.label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.accentText else colors.secondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun IconStyleSample(style: AppIconStyle, icon: ImageVector) {
    val colors = Ios.colors
    when (style) {
        AppIconStyle.FLAT_DUAL -> Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colors.blue.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
        }
        AppIconStyle.MINIMAL_GEOMETRIC -> Icon(
            icon, contentDescription = null,
            tint = colors.text.copy(alpha = 0.72f),
            modifier = Modifier.size(22.dp),
        )
        AppIconStyle.GLASS_GRADIENT -> Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(listOf(colors.blue.copy(alpha = 0.30f), colors.blue.copy(alpha = 0.06f))),
                )
                .border(0.8.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.blue, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun BubbleStylePreview(alpha: Float, background: Int) {
    Box(
        Modifier.size(76.dp).alpha(alpha.coerceIn(0.15f, 1f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(60.dp).clip(CircleShape)
                .background(Color(background).copy(alpha = 0.30f)),
        )
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Color(background))
                .border(1.5.dp, Color.Black.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.splash_cat),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(CircleShape),
            )
        }
    }
}

@Composable
private fun PanelStylePreview(alpha: Float, primary: Int) {
    val shape = RoundedCornerShape(18.dp)
    val primaryColor = Color(primary)
    val luminance = primaryColor.red * 0.299f + primaryColor.green * 0.587f + primaryColor.blue * 0.114f
    val onPrimary = if (luminance > 0.58f) Color(0xFF111827) else Color.White
    Box(
        Modifier.width(132.dp).alpha(alpha.coerceIn(0.2f, 1f)).clip(shape)
            .background(Color(0xFFFAFCFF))
            .border(1.dp, Color(0xFFE5E7EB), shape)
            .padding(horizontal = 9.dp, vertical = 8.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.width(26.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF9CA3AF).copy(alpha = 0.55f)),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "海投助手",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827),
                    modifier = Modifier.weight(1f),
                )
                Text("收起", fontSize = 11.sp, color = Color(0xFF6B7280))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "已投递 12/40（30%）",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "投递：测试工程师",
                fontSize = 11.sp,
                color = Color(0xFF6B7280),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
            )
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFE5E7EB)),
            ) {
                Box(Modifier.fillMaxWidth(0.3f).fillMaxHeight().background(primaryColor))
            }
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(17.dp).clip(RoundedCornerShape(6.dp))
                    .background(primaryColor),
                contentAlignment = Alignment.Center,
            ) {
                Text("暂停", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = onPrimary)
            }
            Spacer(Modifier.height(5.dp))
            Box(
                Modifier.fillMaxWidth().height(0.5.dp)
                    .background(Color(0xFFD1D5DB).copy(alpha = 0.7f)),
            )
            Text(
                "退出当前任务",
                fontSize = 11.sp,
                color = Color(0xFFD92B21),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ColorSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    gradient: Brush,
    onValueChange: (Float) -> Unit,
) {
    val colors = Ios.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.text, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = 11.sp, color = colors.secondary)
        }
        ColorGradientSlider(
            value = value,
            range = range,
            gradient = gradient,
            onValueChange = onValueChange,
        )
    }
}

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
    var panelAlpha by remember(data.themeConfig.panelAlpha) {
        mutableStateOf(data.themeConfig.panelAlpha ?: 1f)
    }

    val currentMode = AppThemeMode.entries.firstOrNull { it.key == data.themeConfig.themeMode } ?: AppThemeMode.SYSTEM
    val currentIconStyle = AppIconStyle.entries.firstOrNull { it.key == data.themeConfig.iconStyle } ?: AppIconStyle.FLAT_DUAL
    val currentPrimary = data.themeConfig.primary ?: ThemeColorSlot.PRIMARY.defaultColor
    val currentPalette = ThemePalettes.firstOrNull { it.primary == currentPrimary }
    val customPaletteSelected = !data.themeConfig.followWallpaper && currentPalette == null

    fun openEditor(slot: ThemeColorSlot) {
        val current = data.themeConfig.valueOf(slot) ?: slot.defaultColor
        editingSlot = slot
        hexInput = themeColorHex(current)
        previewArgB = current
        dialogError = null
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(title = "主题与配色", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            SectionHeader("明暗", Modifier.padding(start = 16.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppThemeMode.entries.forEach { mode ->
                    ModePreviewCard(
                        mode = mode,
                        selected = currentMode == mode,
                        onClick = {
                            scope.launch {
                                app.store.setThemeMode(mode)
                                context.toast("已切换为${mode.label}")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SectionHeader("配色", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        ThemePalettes.forEach { palette ->
                            val selected = !data.themeConfig.followWallpaper && currentPrimary == palette.primary
                            Column(
                                Modifier.clickable {
                                    scope.launch {
                                        if (data.themeConfig.followWallpaper) {
                                            app.store.setFollowWallpaper(false)
                                        }
                                        app.store.setThemeColor(ThemeColorSlot.PRIMARY, palette.primary)
                                    }
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape)
                                        .border(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) colors.blue else colors.separator,
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        Modifier.size(32.dp).clip(CircleShape).background(Color(palette.primary)),
                                    )
                                }
                                Text(
                                    palette.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) colors.accentText else colors.secondary,
                                )
                            }
                        }
                        Column(
                            Modifier.clickable { openEditor(ThemeColorSlot.PRIMARY) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .border(
                                        if (customPaletteSelected) 2.dp else 1.dp,
                                        if (customPaletteSelected) colors.blue else colors.separator,
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape)
                                        .background(
                                            Brush.sweepGradient(
                                                listOf(
                                                    Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF22C55E),
                                                    Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF8B5CF6),
                                                    Color(0xFFEF4444),
                                                ),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(Modifier.size(17.dp).clip(CircleShape).background(colors.card))
                                }
                            }
                            Text(
                                "自定义",
                                fontSize = 12.sp,
                                fontWeight = if (customPaletteSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (customPaletteSelected) colors.accentText else colors.secondary,
                            )
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("跟随壁纸", fontSize = 15.sp, color = colors.text)
                            Text(
                                if (Build.VERSION.SDK_INT >= 31) "使用系统壁纸动态取色" else "需要 Android 12 及以上系统",
                                fontSize = 12.sp, color = colors.secondary,
                            )
                        }
                        IosSwitch(data.themeConfig.followWallpaper) { checked ->
                            if (Build.VERSION.SDK_INT < 31) {
                                context.toast("当前系统不支持跟随壁纸")
                            } else {
                                scope.launch {
                                    app.store.setFollowWallpaper(checked)
                                    context.toast(if (checked) "已开启跟随壁纸" else "已关闭跟随壁纸")
                                }
                            }
                        }
                    }
                }
            }

            SectionHeader("图标样式", Modifier.padding(start = 16.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIconStyle.entries.forEach { style ->
                    IconStylePreview(
                        style = style,
                        selected = currentIconStyle == style,
                        onClick = {
                            scope.launch {
                                app.store.setIconStyle(style)
                                context.toast("图标样式已切换为${style.label}")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SectionHeader("悬浮窗", Modifier.padding(start = 16.dp))
            val bubbleBg = data.themeConfig.bubbleBackground
                ?: ThemeColorSlot.BUBBLE_BACKGROUND.defaultColor
            val overlayPrimary = data.themeConfig.primary
                ?: ThemeColorSlot.PRIMARY.defaultColor
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(132.dp), contentAlignment = Alignment.Center) {
                        BubbleStylePreview(alpha = bubbleAlpha, background = bubbleBg)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "气泡不透明度",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${(bubbleAlpha * 100).toInt()}%", fontSize = 13.sp, color = colors.secondary)
                        }
                        Slider(
                            value = bubbleAlpha,
                            onValueChange = { bubbleAlpha = it },
                            onValueChangeFinished = {
                                scope.launch { app.store.setBubbleAlpha(bubbleAlpha) }
                            },
                            valueRange = 0.2f..1f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("20%", fontSize = 11.sp, color = colors.secondary)
                            Text("100%", fontSize = 11.sp, color = colors.secondary)
                        }
                        if (data.themeConfig.bubbleAlpha != null) {
                            Box(
                                Modifier.heightIn(min = 44.dp).clickable {
                                    bubbleAlpha = 1f
                                    scope.launch { app.store.setBubbleAlpha(1f) }
                                },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text("恢复默认", fontSize = 13.sp, color = colors.red)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(132.dp), contentAlignment = Alignment.Center) {
                        PanelStylePreview(alpha = panelAlpha, primary = overlayPrimary)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "面板不透明度",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.text,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${(panelAlpha * 100).toInt()}%", fontSize = 13.sp, color = colors.secondary)
                        }
                        Slider(
                            value = panelAlpha,
                            onValueChange = { panelAlpha = it },
                            onValueChangeFinished = {
                                scope.launch { app.store.setPanelAlpha(panelAlpha) }
                            },
                            valueRange = 0.2f..1f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("20%", fontSize = 11.sp, color = colors.secondary)
                            Text("100%", fontSize = 11.sp, color = colors.secondary)
                        }
                        if (data.themeConfig.panelAlpha != null) {
                            Box(
                                Modifier.heightIn(min = 44.dp).clickable {
                                    panelAlpha = 1f
                                    scope.launch { app.store.setPanelAlpha(1f) }
                                },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text("恢复默认", fontSize = 13.sp, color = colors.red)
                            }
                        }
                    }
                }
            }
            Text(
                "不透明度越高，悬浮窗越清晰；100% 为完全不透明。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            Text(
                "明暗影响整个界面配色；配色决定按钮、选中态与进度条的主色；图标样式用于列表与底部导航的着色风格。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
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
                        if (slot == ThemeColorSlot.PRIMARY && data.themeConfig.followWallpaper) {
                            app.store.setFollowWallpaper(false)
                        }
                        editingSlot = null
                        context.toast("已保存${slot.label}")
                    }
                }
            },
            confirmText = "保存",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(slot.description, fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp)
                val hsv = remember(previewArgB) {
                    FloatArray(3).also { android.graphics.Color.colorToHSV(previewArgB, it) }
                }
                val hue = hsv[0]
                val saturation = hsv[1]
                val brightness = hsv[2].coerceIn(0.18f, 1f)
                fun updateHsv(h: Float, s: Float, v: Float) {
                    val argb = android.graphics.Color.HSVToColor(
                        floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0.18f, 1f), 1f),
                    )
                    previewArgB = argb
                    hexInput = themeColorHex(argb)
                    dialogError = null
                }
                val previewColor = Color(previewArgB)
                val luminance = previewColor.red * 0.299f + previewColor.green * 0.587f + previewColor.blue * 0.114f
                val onPreview = if (luminance > 0.58f) Color(0xFF111827) else Color.White
                Box(
                    Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(14.dp))
                        .background(previewColor)
                        .border(1.dp, colors.separator, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Column(Modifier.align(Alignment.BottomStart)) {
                        Text("当前颜色", fontSize = 11.sp, color = onPreview.copy(alpha = 0.72f))
                        Text(
                            themeColorHex(previewArgB),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onPreview,
                        )
                    }
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.fill)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ColorSliderRow(
                        label = "色相",
                        valueText = "${hue.toInt()}°",
                        value = hue,
                        range = 0f..360f,
                        gradient = Brush.horizontalGradient(
                            listOf(
                                Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF22C55E),
                                Color(0xFF06B6D4), Color(0xFF3B82F6), Color(0xFF8B5CF6),
                                Color(0xFFEF4444),
                            ),
                        ),
                        onValueChange = { updateHsv(it, saturation, brightness) },
                    )
                    ColorSliderRow(
                        label = "饱和度",
                        valueText = "${(saturation * 100).toInt()}%",
                        value = saturation,
                        range = 0f..1f,
                        gradient = Brush.horizontalGradient(
                            listOf(Color.White, Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, brightness, 1f)))),
                        ),
                        onValueChange = { updateHsv(hue, it, brightness) },
                    )
                    ColorSliderRow(
                        label = "亮度",
                        valueText = "${(brightness * 100).toInt()}%",
                        value = brightness,
                        range = 0.18f..1f,
                        gradient = Brush.horizontalGradient(
                            listOf(
                                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 0.18f, 1f))),
                                Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, 1f, 1f))),
                            ),
                        ),
                        onValueChange = { updateHsv(hue, saturation, it) },
                    )
                }
                Text("预设颜色", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.secondary)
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
