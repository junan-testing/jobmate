package com.jobmate.app.ui.theme

import com.jobmate.app.core.AppThemeConfig
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.jobmate.app.core.AppIconStyle
import com.jobmate.app.core.AppThemeMode

/**
 * iOS 风格配色与排版，取值参照 dickwu/apple-design-skill 的 tokens.md：
 * - 强调色 #007AFF / 深色 #0A84FF
 * - 主按钮填充 #0071EC / 深色 #0974DF（白字 4.5:1）
 * - 蓝色文字 #0062CE / 深色 #3F9EFF
 * - 次要文字、占位符、控件填充按该 skill 的可读性取值
 */
@Immutable
data class IosColors(
    val bg: Color,
    val card: Color,
    val text: Color,
    val secondary: Color,
    val tertiary: Color,
    val placeholder: Color,
    val separator: Color,
    val fill: Color,
    val inputBackground: Color,
    val hintBackground: Color,
    val switchOff: Color,
    val blue: Color,
    val accentFill: Color,
    val accentText: Color,
    val green: Color,
    val orange: Color,
    val red: Color,
    val purple: Color,
)

val LightIosColors = IosColors(
    bg = Color(0xFFF4F6FB),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF111827),
    secondary = Color(0xFF5F6B7A),
    tertiary = Color(0xFFA3ADBC),
    placeholder = Color(0xFF8792A2),
    separator = Color(0xFFE6EBF2),
    fill = Color(0xFFEEF3FA),
    inputBackground = Color(0xFFFFFFFF),
    hintBackground = Color(0xFF111827),
    switchOff = Color(0xFFDDE4EE),
    blue = Color(0xFF007AFF),
    accentFill = Color(0xFF0071EC),
    accentText = Color(0xFF0062CE),
    green = Color(0xFF34C759),
    orange = Color(0xFFE08600),
    red = Color(0xFFD92B21),
    purple = Color(0xFF5856D6),
)

val DarkIosColors = IosColors(
    bg = Color(0xFF0B0E14),
    card = Color(0xFF171B24),
    text = Color(0xFFF5F7FB),
    secondary = Color(0xFFA9B2C2),
    tertiary = Color(0xFF566174),
    placeholder = Color(0xFF788396),
    separator = Color(0xFF2A303C),
    fill = Color(0xFF222936),
    inputBackground = Color(0xFF1C1C1E),
    hintBackground = Color(0xFF111827),
    switchOff = Color(0xFF333A47),
    blue = Color(0xFF0A84FF),
    accentFill = Color(0xFF0974DF),
    accentText = Color(0xFF3F9EFF),
    green = Color(0xFF30D158),
    orange = Color(0xFFFF9F0A),
    red = Color(0xFFFF453A),
    purple = Color(0xFF5E5CE6),
)

val LocalIosColors = staticCompositionLocalOf { LightIosColors }
val LocalAppIconStyle = staticCompositionLocalOf { AppIconStyle.FLAT_DUAL }

object Ios {
    val colors: IosColors
        @Composable get() = LocalIosColors.current
}

/** 字号与行高取自 Apple HIG Dynamic Type（Large 默认档）。 */
val IosTypography = Typography(
    displayLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, lineHeight = 41.sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 13.sp),
)

@Composable
fun JobMateTheme(themeConfig: AppThemeConfig = AppThemeConfig(), content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val themeMode = AppThemeMode.entries.firstOrNull { it.key == themeConfig.themeMode } ?: AppThemeMode.SYSTEM
    val dark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> systemDark
    }
    val baseColors = if (dark) DarkIosColors else LightIosColors
    val dynamicScheme = if (themeConfig.followWallpaper && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    var colors = baseColors
    if (dynamicScheme != null) {
        colors = colors.copy(
            bg = dynamicScheme.background,
            card = dynamicScheme.surface,
            text = dynamicScheme.onBackground,
            secondary = dynamicScheme.onSurfaceVariant,
            separator = dynamicScheme.outlineVariant,
            fill = dynamicScheme.surfaceVariant,
            blue = dynamicScheme.primary,
            accentFill = dynamicScheme.primary,
            accentText = dynamicScheme.primary,
            inputBackground = dynamicScheme.surface,
        )
    }
    // 跟随壁纸开启时使用系统动态取色；否则使用用户选择的预设/自定义主题色
    val primaryOverride = if (themeConfig.followWallpaper && dynamicScheme != null) {
        null
    } else {
        themeConfig.primary?.let { Color(it) }
    }
    colors = colors.copy(
        blue = primaryOverride ?: colors.blue,
        accentFill = primaryOverride ?: colors.accentFill,
        accentText = primaryOverride ?: colors.accentText,
        fill = themeConfig.unselected?.let { Color(it) } ?: colors.fill,
        inputBackground = themeConfig.inputBackground?.let { Color(it) } ?: colors.inputBackground,
        hintBackground = themeConfig.hintBackground?.let { Color(it) } ?: colors.hintBackground,
    )
    val iconStyle = AppIconStyle.entries.firstOrNull { it.key == themeConfig.iconStyle }
        ?: AppIconStyle.FLAT_DUAL
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.blue, onPrimary = Color.White, background = colors.bg,
            surface = colors.card, onSurface = colors.text, onBackground = colors.text,
        )
    } else {
        lightColorScheme(
            primary = colors.blue, onPrimary = Color.White, background = colors.bg,
            surface = colors.card, onSurface = colors.text, onBackground = colors.text,
        )
    }
    CompositionLocalProvider(
        LocalIosColors provides colors,
        LocalAppIconStyle provides iconStyle,
    ) {
        MaterialTheme(colorScheme = scheme, typography = IosTypography, content = content)
    }
}
