package com.jobmate.app.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jobmate.app.ui.theme.Ios
import com.jobmate.app.core.AppIconStyle
import com.jobmate.app.ui.theme.LocalAppIconStyle

/** 按“功能图标”风格渲染图标：扁平双色 / 极简几何 / 玻璃渐变。 */
@Composable
fun StyledFeatureIcon(icon: ImageVector, tint: Color? = null, modifier: Modifier = Modifier) {
    val colors = Ios.colors
    val style = LocalAppIconStyle.current
    val color = tint ?: colors.accentText
    when (style) {
        AppIconStyle.MINIMAL_GEOMETRIC -> Icon(
            icon,
            contentDescription = null,
            tint = if (tint != null) color.copy(alpha = 0.88f) else colors.text.copy(alpha = 0.8f),
            modifier = modifier,
        )
        AppIconStyle.GLASS_GRADIENT -> Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0.06f))))
                .border(0.8.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        }
        else -> Icon(icon, contentDescription = null, tint = color, modifier = modifier)
    }
}

// ---------------------------------------------------------------------------
// 标题 / 导航
// ---------------------------------------------------------------------------

@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.displayLarge,
            color = Ios.colors.text,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing()
    }
}

@Composable
fun SubNav(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Box(Modifier.fillMaxWidth().height(44.dp)) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp).heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = Ios.colors.accentText),
        ) {
            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", modifier = Modifier.size(26.dp))
            Text("返回", fontSize = 16.sp)
        }
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ios.colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 88.dp),
        )
        Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) { trailing() }
    }
    HorizontalDivider(thickness = 0.5.dp, color = Ios.colors.separator)
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, required: Boolean = false) {
    Row(
        modifier = modifier.padding(top = 22.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 20.sp,
            color = Ios.colors.secondary,
        )
        if (required) {
            Text(
                text = " *",
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ios.colors.red,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 卡片 / 行
// ---------------------------------------------------------------------------

@Composable
fun IosCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Ios.colors.card,
    ) {
        Column(content = content)
    }
}

@Composable
fun IosDivider(inset: Dp = 16.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = inset),
        thickness = 0.5.dp,
        color = Ios.colors.separator,
    )
}

@Composable
fun IosRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    titleColor: Color? = null,
    trailingText: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = Ios.colors
    Row(
        modifier = modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            StyledFeatureIcon(icon = icon, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                color = titleColor ?: colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = colors.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        if (trailingText != null) {
            Spacer(Modifier.width(6.dp))
            Text(trailingText, fontSize = 15.sp, color = colors.secondary, maxLines = 2)
        }
        if (showChevron) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 控件
// ---------------------------------------------------------------------------

@Composable
fun IosSwitch(checked: Boolean, enabled: Boolean = true, onCheckedChange: (Boolean) -> Unit) {
    val colors = Ios.colors
    val offset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(300, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)),
        label = "switchThumb",
    )
    // 视觉 51x31，触控区保证不小于 44x44
    Box(Modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(width = 51.dp, height = 31.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (checked) colors.accentFill else colors.switchOff)
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .padding(2.dp),
        ) {
            Box(
                Modifier
                    .offset(x = offset)
                    .size(27.dp)
                    .shadow(2.dp, RoundedCornerShape(14.dp))
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

@Composable
fun IosSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ios.colors
    Row(
        modifier = modifier.fillMaxWidth().height(44.dp)
            .clip(RoundedCornerShape(12.dp)).background(colors.fill).padding(3.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.card else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) colors.text else colors.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun IosPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    background: Color? = null,
    outline: Boolean = false,
) {
    var modifier1 = modifier.clip(RoundedCornerShape(6.dp)).background(background ?: color.copy(alpha = 0.13f))
    if (outline) modifier1 = modifier1.border(0.5.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
    val displayColor = if (color == Ios.colors.accentText) Ios.colors.accentText else color
    Box(modifier1.padding(horizontal = 7.dp, vertical = 2.dp)) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = displayColor, maxLines = 1)
    }
}

enum class IosButtonStyle { Primary, Secondary, Danger }

@Composable
fun IosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: IosButtonStyle = IosButtonStyle.Primary,
    loading: Boolean = false,
    height: Dp = 50.dp,
) {
    val colors = Ios.colors
    val container = when (style) {
        IosButtonStyle.Primary -> colors.accentFill
        IosButtonStyle.Secondary -> colors.blue.copy(alpha = 0.13f)
        IosButtonStyle.Danger -> colors.red.copy(alpha = 0.13f)
    }
    val content = when (style) {
        IosButtonStyle.Primary -> Color.White
        IosButtonStyle.Secondary -> colors.accentText
        IosButtonStyle.Danger -> colors.red
    }
    val safeHeight = if (height < 44.dp) 44.dp else height
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.height(safeHeight),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.45f),
            disabledContentColor = content.copy(alpha = 0.7f),
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
        elevation = null,
    ) {
        if (loading) {
            CircularProgressIndicator(color = content, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun IosIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    background: Boolean = true,
) {
    val color = tint ?: Ios.colors.accentText
    // 外层保证 44x44 触控区，内层保持视觉尺寸
    Box(modifier.minimumInteractiveComponentSize().size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.size(size).clip(CircleShape)
                .then(if (background) Modifier.background(color.copy(alpha = 0.10f)) else Modifier)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) color else color.copy(alpha = 0.35f),
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}

@Composable
fun IosField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardType: KeyboardType = KeyboardType.Text,
    hint: String? = null,
    required: Boolean = false,
) {
    val colors = Ios.colors
    Column(modifier) {
        if (label != null) {
            Row(
                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, fontSize = 12.sp, color = colors.secondary)
                if (required) {
                    Text(" *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.red)
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 16.sp, color = colors.text, lineHeight = 22.sp),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = maxLines,
            cursorBrush = SolidColor(colors.blue),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.inputBackground)
                .border(1.dp, colors.separator, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) { innerTextField ->
            Box {
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 16.sp, color = colors.placeholder)
                }
                innerTextField()
            }
        }
        if (hint != null) {
            Text(hint, fontSize = 11.sp, color = colors.secondary, modifier = Modifier.padding(start = 4.dp, top = 5.dp))
        }
    }
}

/** 带光标位置的输入框（插入变量到光标处时用），样式与 IosField 一致。 */
@Composable
fun IosField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardType: KeyboardType = KeyboardType.Text,
    hint: String? = null,
    required: Boolean = false,
) {
    val colors = Ios.colors
    Column(modifier) {
        if (label != null) {
            Row(
                modifier = Modifier.padding(start = 4.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, fontSize = 12.sp, color = colors.secondary)
                if (required) {
                    Text(" *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.red)
                }
            }
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 16.sp, color = colors.text, lineHeight = 22.sp),
            singleLine = singleLine,
            minLines = if (singleLine) 1 else minLines,
            maxLines = maxLines,
            cursorBrush = SolidColor(colors.blue),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colors.inputBackground)
                .border(1.dp, colors.separator, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) { innerTextField ->
            Box {
                if (value.text.isEmpty()) {
                    Text(placeholder, fontSize = 16.sp, color = colors.placeholder)
                }
                innerTextField()
            }
        }
        if (hint != null) {
            Text(hint, fontSize = 11.sp, color = colors.secondary, modifier = Modifier.padding(start = 4.dp, top = 5.dp))
        }
    }
}

@Composable
fun IosStat(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(Ios.colors.card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = tint, letterSpacing = (-0.5).sp, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(label, fontSize = 13.sp, color = Ios.colors.secondary)
        }
        if (onClick != null) {
            Icon(
                Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Ios.colors.secondary.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun IosProgress(fraction: Float, modifier: Modifier = Modifier, tint: Color? = null) {
    Box(
        modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Ios.colors.fill),
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(2.dp)).background(tint ?: Ios.colors.blue),
        )
    }
}

@Composable
fun IosAvatar(name: String, size: Dp = 46.dp) {
    val palette = listOf(Ios.colors.blue, Ios.colors.green, Ios.colors.orange, Ios.colors.purple, Ios.colors.red)
    val color = palette[(name.hashCode() and Int.MAX_VALUE) % palette.size]
    Box(
        Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name.trim().take(1).ifBlank { "招" },
            fontSize = (size.value * 0.4f).sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = Ios.colors.tertiary, modifier = Modifier.size(46.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ios.colors.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 13.sp, color = Ios.colors.secondary, textAlign = TextAlign.Center, lineHeight = 19.sp)
    }
}

@Composable
fun IosDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmText: String = "保存",
    confirmEnabled: Boolean = true,
    dismissText: String = "取消",
    destructive: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Ios.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.card,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content,
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
                Row(Modifier.fillMaxWidth().height(44.dp)) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) { Text(dismissText, fontSize = 16.sp, color = colors.accentText) }
                    Box(Modifier.width(0.5.dp).fillMaxHeight().background(colors.separator))
                    TextButton(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        Text(
                            confirmText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = when {
                                !confirmEnabled -> colors.accentText.copy(alpha = 0.4f)
                                destructive -> colors.red
                                else -> colors.accentText
                            },
                        )
                    }
                }
            }
        }
    }
}

data class IosTab(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val iconRes: Int? = null,
)

@Composable
fun IosTabBar(
    tabs: List<IosTab>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Ios.colors
    Box(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = colors.card.copy(alpha = 0.92f),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = tab.key == selectedKey
                    val tint = if (selected) colors.blue else colors.secondary
                    val iconStyle = LocalAppIconStyle.current
                    val container = when (iconStyle) {
                        AppIconStyle.FLAT_DUAL -> Modifier
                            .background(if (selected) colors.blue.copy(alpha = 0.12f) else Color.Transparent)
                        AppIconStyle.MINIMAL_GEOMETRIC -> Modifier
                        AppIconStyle.GLASS_GRADIENT -> if (selected) {
                            Modifier
                                .background(
                                    Brush.verticalGradient(listOf(colors.blue.copy(alpha = 0.28f), colors.blue.copy(alpha = 0.08f))),
                                    RoundedCornerShape(22.dp),
                                )
                                .border(0.6.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                        } else Modifier
                    }
                    val iconTint = if (iconStyle == AppIconStyle.MINIMAL_GEOMETRIC) {
                        if (selected) colors.blue else colors.text.copy(alpha = 0.65f)
                    } else {
                        tint
                    }
                    Column(
                        Modifier.weight(1f).height(48.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .then(container)
                            .clickable { onSelect(tab.key) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (tab.iconRes != null) {
                            Icon(
                                painter = painterResource(tab.iconRes),
                                contentDescription = tab.label,
                                tint = iconTint,
                                modifier = Modifier.size(23.dp),
                            )
                        } else if (tab.icon != null) {
                            Icon(tab.icon, contentDescription = tab.label, tint = iconTint, modifier = Modifier.size(23.dp))
                        }
                        Spacer(Modifier.height(1.dp))
                        Text(tab.label, fontSize = 11.sp, color = tint, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
    }
}
