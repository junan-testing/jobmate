package com.jobmate.app.automation

/**
 * 无障碍层抽象：适配器只依赖 UiDriver，便于真机实现与单元测试替身。
 */
data class UiSelector(
    val text: String? = null,
    val textContains: String? = null,
    val textStartsWith: String? = null,
    val desc: String? = null,
    val descContains: String? = null,
    val resId: String? = null,
    val className: String? = null,
    val clickable: Boolean? = null,
    val index: Int = 0,
)

data class UiElement(
    val text: String = "",
    val desc: String = "",
    val resId: String? = null,
    val className: String? = null,
    val clickable: Boolean = false,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
    val packageName: String? = null,
    /** 节点原始 text（不受 text 字段“取更长描述”的影响），供需要原始文案的解析使用。 */
    val rawText: String = text,
    internal val node: Any? = null,
) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
}

interface UiDriver {
    suspend fun launchApp(packageName: String): Boolean
    suspend fun waitFor(selector: UiSelector, timeoutMs: Long = 6000): Boolean
    suspend fun exists(selector: UiSelector): Boolean = findElements(selector, 1).isNotEmpty()
    suspend fun findElements(selector: UiSelector, limit: Int = 20): List<UiElement>

    /** 列表容器（RecyclerView 等）的每一行文本，用于稳定解析职位/会话列表。 */
    suspend fun listRows(): List<List<String>>

    /** 当前窗口全部带文本节点的扁平列表（含坐标）。 */
    suspend fun allElements(): List<UiElement>

    suspend fun allTexts(): List<String> = allElements().map { it.text }.filter { it.isNotBlank() }
    suspend fun click(selector: UiSelector): Boolean {
        val el = findElements(selector, 1).firstOrNull() ?: return false
        return clickElement(el)
    }

    suspend fun clickElement(element: UiElement): Boolean
    suspend fun typeElement(element: UiElement, text: String, submit: Boolean = false): Boolean
    suspend fun type(selector: UiSelector, text: String, submit: Boolean = false): Boolean {
        val el = findElements(selector, 1).firstOrNull() ?: return false
        return typeElement(el, text, submit)
    }

    /** 通过剪贴板粘贴输入，模拟真实输入事件（部分 App 的发送按钮只认真实输入变化）。 */
    suspend fun pasteInto(element: UiElement, text: String): Boolean = typeElement(element, text, submit = false)
    suspend fun imeEnter(): Boolean
    suspend fun pressBack(): Boolean
    suspend fun scrollForward(): Boolean
    suspend fun scrollBackward(): Boolean
    /** 明确做纵向滑动：列表页面避免误触横向分类标签栏。 */
    suspend fun swipeVertical(up: Boolean): Boolean = if (up) scrollForward() else scrollBackward()
    suspend fun screenWidth(): Int
    suspend fun screenHeight(): Int
    suspend fun currentPackage(): String?
    suspend fun sleep(ms: Long)
    /** 按屏幕比例点击（0~1），用于没有文本/描述/资源的图标兜底。 */
    suspend fun tapAtFraction(fx: Float, fy: Float): Boolean = false
}

// ---------------------------------------------------------------------------
// 选择器组合工具
// ---------------------------------------------------------------------------

/** 等待目标 App 真正成为前台应用（MIUI 的“启动应用”确认、冷启动都可能比较慢）。 */
suspend fun UiDriver.waitForPackage(pkg: String, timeoutMs: Long = 8000): Boolean {
    val end = System.currentTimeMillis() + timeoutMs
    while (true) {
        if (currentPackage() == pkg) return true
        if (System.currentTimeMillis() >= end) return false
        sleep(300)
    }
}

suspend fun UiDriver.waitAny(
    selectors: List<UiSelector>,
    timeoutMs: Long,
    shouldCancel: () -> Boolean = { false },
): Boolean {
    val end = System.currentTimeMillis() + timeoutMs
    while (true) {
        if (shouldCancel()) return false
        if (selectors.any { exists(it) }) return true
        if (System.currentTimeMillis() >= end) return false
        sleep(250)
    }
}

suspend fun UiDriver.firstMatch(selectors: List<UiSelector>): UiElement? {
    for (s in selectors) {
        val list = findElements(s, 1)
        if (list.isNotEmpty()) return list.first()
    }
    return null
}

suspend fun UiDriver.waitAndClick(
    selectors: List<UiSelector>,
    timeoutMs: Long = 6000,
    shouldCancel: () -> Boolean = { false },
): Boolean {
    if (!waitAny(selectors, timeoutMs, shouldCancel)) return false
    if (shouldCancel()) return false
    val el = firstMatch(selectors) ?: return false
    return clickElement(el)
}

suspend fun UiDriver.clickAny(selectors: List<UiSelector>, timeoutMs: Long = 1500): Boolean {
    if (!waitAny(selectors, timeoutMs)) return false
    for (s in selectors) if (click(s)) return true
    return false
}

/** 常见 EditText 选择器（中文 App 输入框文本多为 hint）。 */
fun editTextSelector(index: Int = 0): UiSelector = UiSelector(className = "EditText", index = index)
