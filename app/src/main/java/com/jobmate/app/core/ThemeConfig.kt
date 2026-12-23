package com.jobmate.app.core

enum class AppThemeMode(val key: String, val label: String) {
    LIGHT("light", "浅色"),
    DARK("dark", "深色"),
    SYSTEM("system", "跟随系统"),
}

enum class AppIconStyle(val key: String, val label: String) {
    FLAT_DUAL("flat_dual", "扁平双色"),
    MINIMAL_GEOMETRIC("minimal_geometric", "极简几何"),
    GLASS_GRADIENT("glass_gradient", "玻璃渐变"),
}

data class ThemePalette(
    val key: String,
    val label: String,
    val primary: Int,
)

val ThemePalettes = listOf(
    ThemePalette("blue", "雾蓝", 0xFF0071EC.toInt()),
    ThemePalette("daiqing", "黛青", 0xFF246B7A.toInt()),
    ThemePalette("purple", "暮紫", 0xFF6A5A9E.toInt()),
    ThemePalette("turquoise", "松石", 0xFF2E8B7A.toInt()),
    ThemePalette("amber", "琥珀", 0xFFA57428.toInt()),
    ThemePalette("graphite", "石墨", 0xFF252A32.toInt()),
)

enum class ThemeColorSlot(
    val key: String,
    val label: String,
    val description: String,
    val defaultColor: Int,
) {
    BUBBLE_BACKGROUND("theme_bubble_bg", "气泡背景色", "悬浮窗气泡的背景颜色", 0xFFFFFFFF.toInt()),
    PRIMARY("theme_primary", "主题色", "按钮、选中态、进度条等主色", 0xFF0071EC.toInt()),
    UNSELECTED("theme_unselected", "未选中组件底色", "选项、标签等未选中时的背景", 0xFFEEF3FA.toInt()),
    INPUT_BACKGROUND("theme_input_bg", "输入框底色", "输入框和搜索框的背景", 0xFFFFFFFF.toInt()),
    HINT_BACKGROUND("theme_hint_bg", "提示框底色", "文本提示信息、Toast 的背景", 0xFF111827.toInt()),
}

data class AppThemeConfig(
    val bubbleBackground: Int? = null,
    val bubbleAlpha: Float? = null,
    val panelAlpha: Float? = null,
    val primary: Int? = null,
    val unselected: Int? = null,
    val inputBackground: Int? = null,
    val hintBackground: Int? = null,
    val themeMode: String? = null,
    val followWallpaper: Boolean = false,
    val iconStyle: String? = null,
) {
    fun valueOf(slot: ThemeColorSlot): Int? = when (slot) {
        ThemeColorSlot.BUBBLE_BACKGROUND -> bubbleBackground
        ThemeColorSlot.PRIMARY -> primary
        ThemeColorSlot.UNSELECTED -> unselected
        ThemeColorSlot.INPUT_BACKGROUND -> inputBackground
        ThemeColorSlot.HINT_BACKGROUND -> hintBackground
    }

    fun with(slot: ThemeColorSlot, color: Int?): AppThemeConfig = when (slot) {
        ThemeColorSlot.BUBBLE_BACKGROUND -> copy(bubbleBackground = color)
        ThemeColorSlot.PRIMARY -> copy(primary = color)
        ThemeColorSlot.UNSELECTED -> copy(unselected = color)
        ThemeColorSlot.INPUT_BACKGROUND -> copy(inputBackground = color)
        ThemeColorSlot.HINT_BACKGROUND -> copy(hintBackground = color)
    }
}
