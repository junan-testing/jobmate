package com.jobmate.app.automation

import com.jobmate.app.core.AutomationSelectorRegistry
import com.jobmate.app.core.Platform
import com.jobmate.app.core.SelectorType

private fun selectorFromOverride(type: SelectorType, value: String): UiSelector = when (type) {
    SelectorType.TEXT -> UiSelector(text = value)
    SelectorType.TEXT_STARTS_WITH -> UiSelector(textStartsWith = value)
    SelectorType.TEXT_CONTAINS -> UiSelector(textContains = value)
    SelectorType.DESC -> UiSelector(desc = value)
    SelectorType.RES_ID -> UiSelector(resId = value)
}

/** 返回用户自定义定位（如有）加内置备选，供平台适配器每次使用时实时读取。 */
internal fun automationSelectorList(platform: Platform, key: String, vararg defaults: UiSelector): List<UiSelector> {
    val custom = AutomationSelectorRegistry.get(platform, key)
        ?.takeIf { it.value.isNotBlank() }
        ?.let { selectorFromOverride(it.type, it.value.trim()) }
    return if (custom != null) (listOf(custom) + defaults.toList()).distinct() else defaults.toList()
}

internal fun automationSelector(platform: Platform, key: String, default: UiSelector): UiSelector {
    val custom = AutomationSelectorRegistry.get(platform, key)
        ?.takeIf { it.value.isNotBlank() }
        ?.let { selectorFromOverride(it.type, it.value.trim()) }
    return custom ?: default
}


// ---------------------------------------------------------------------------
// 适配器共用工具
// ---------------------------------------------------------------------------

internal suspend fun UiDriver.findLastEdit(): UiElement? =
    findElements(UiSelector(className = "EditText"), 8).lastOrNull()

/**
 * 在当前聊天页输入并发送一条文本。
 * 发送后以「输入框不再保留该文本」作为成功判据（平台忽略发送按钮时回退 IME 回车）。
 */
internal suspend fun UiDriver.sendChatMessage(
    text: String,
    sendSelectors: List<UiSelector>,
    fallbackSendTap: Pair<Float, Float>? = null,
    preferPaste: Boolean = true,
    shouldCancel: () -> Boolean = { false },
): Boolean {
    if (text.isBlank()) return false
    val target = text.trim()
    var edit = findLastEdit() ?: return false
    if (!clickElement(edit)) return false
    // 再真实点一下输入框，确保输入法/发送图标处于激活状态
    tapAtFraction(
        edit.centerX.toFloat() / screenWidth().coerceAtLeast(1),
        edit.centerY.toFloat() / screenHeight().coerceAtLeast(1),
    )
    sleep(350)
    edit = findLastEdit() ?: edit
    sleep(120)

    // BOSS 对 ACTION_SET_TEXT 只保存草稿、不启用发送按钮，需要剪贴板粘贴触发真实输入事件；
    // 智联发送按钮有稳定资源 ID，沿用普通 SET_TEXT，避免额外的输入法/剪贴板操作带来不稳定。
    var typed = false
    var pasteOk = false
    if (preferPaste) {
        typed = pasteInto(edit, target)
        sleep(280)
        var current = findLastEdit()?.text?.trim().orEmpty()
        pasteOk = current.isNotEmpty() && (current == target || current.contains(target) || target.contains(current))
    }
    if (!typed || !pasteOk) {
        edit = findLastEdit() ?: edit
        typed = typeElement(edit, target, submit = false)
        sleep(320)
    }
    val current = findLastEdit()?.text?.trim().orEmpty()
    val hadText = current.isNotEmpty() && (current == target || current.contains(target) || target.contains(current))

    suspend fun inputHasText(): Boolean {
        val cur = findLastEdit()?.text?.trim().orEmpty()
        return cur.isNotEmpty() && (cur == target || cur.contains(target) || target.contains(cur))
    }
    suspend fun messageVisible(): Boolean {
        val probe = target.replace("\n", " ").take(12)
        if (probe.length < 4) return false
        val editTop = findLastEdit()?.top ?: (screenHeight() * 80 / 100)
        return allElements().any { el ->
            val cls = el.className.orEmpty()
            if (cls.contains("EditText")) return@any false
            if (el.bottom >= editTop - 6) return@any false
            val t = el.text.replace("\n", " ")
            val d = el.desc.replace("\n", " ")
            t.contains(probe) || d.contains(probe)
        }
    }
    suspend fun findSendButton(): UiElement? {
        val w = screenWidth()
        val h = screenHeight()
        return allElements()
            .filter { el ->
                val t = el.text.trim()
                val d = el.desc.trim()
                val id = el.resId.orEmpty()
                val label = t == "发送" || d == "发送" || t == "发送消息" || d == "发送消息" ||
                    (t.length <= 6 && t.contains("发送")) || (d.length <= 6 && d.contains("发送")) ||
                    id.endsWith("send") || id.contains("btn_send") || id.contains("send_btn") ||
                    id.contains("buttonSend")
                label && el.centerY > h * 35 / 100 && el.centerX > w * 45 / 100 &&
                    el.right > el.left && el.bottom > el.top
            }
            .maxByOrNull { it.centerY }
    }

    // BOSS 等 App 的发送按钮是输入框同一行最右侧的纸飞机图标，可能没有文字/描述/id。
    suspend fun findSendIconNearEdit(editNow: UiElement): UiElement? {
        val editHeight = (editNow.bottom - editNow.top).coerceAtLeast(80)
        return findElements(UiSelector(clickable = true), 80)
            .filter { el ->
                el.right > el.left && el.bottom > el.top &&
                    kotlin.math.abs(el.centerY - editNow.centerY) <= maxOf(140, editHeight) &&
                    el.centerX > editNow.right - 24 && el.centerX < screenWidth() - 2
            }
            .maxByOrNull { it.centerX }
    }

    suspend fun tapRightOfInput(editNow: UiElement) {
        val fy = editNow.centerY.toFloat() / screenHeight().coerceAtLeast(1)
        tapAtFraction(0.93f, fy)
        sleep(650)
    }

    // 暂停检查：点暂停后绝不再发送（BUG-034）；已输入未发送的草稿清掉避免误发
    if (shouldCancel()) {
        runCatching { findLastEdit()?.let { typeElement(it, "", submit = false) } }
        return false
    }
    // 输入框仍有文字就必须真正尝试发送；不能因为页面上出现相同文字就当作已发送
    var attempts = 0
    while (attempts < 2 && (attempts == 0 || inputHasText())) {
        if (shouldCancel()) return false
        val editNow = findLastEdit() ?: edit
        var button = findSendButton()
        if (button == null) {
            var waited = 0
            while (button == null && waited < 4) {
                sleep(200)
                button = findSendButton() ?: findSendIconNearEdit(editNow)
                waited++
            }
        }
        if (button != null) {
            clickElement(button)
        } else {
            // 没有可读的发送按钮：点输入框同一行最右侧（圆形纸飞机图标）
            tapRightOfInput(editNow)
        }
        sleep(650)
        attempts++
    }

    if (inputHasText()) {
        tapRightOfInput(findLastEdit() ?: edit)
    }
    if (inputHasText()) {
        imeEnter()
        sleep(600)
    }
    if (inputHasText() && fallbackSendTap != null) {
        tapAtFraction(fallbackSendTap.first, fallbackSendTap.second)
        sleep(700)
    }
    if (inputHasText()) {
        clickAny(sendSelectors, 500)
        sleep(650)
    }

    // 输入框原本有文字：只有清空才算发送成功；输入框读不到文字时才用消息气泡兜底
    val ok = if (hadText) !inputHasText() else messageVisible()
    if (!ok) {
        runCatching { findLastEdit()?.let { typeElement(it, "", submit = false) } }
    }
    return ok
}

internal fun pickHrName(tags: List<String>): String {
    val regex = Regex("^([\\u4e00-\\u9fa5A-Za-z]{1,6}(先生|女士|小姐|老师|经理|总监|主管|HR|hr|招聘者)|HR|hr|招聘者)$")
    for (tag in tags) {
        val part = tag.trim().split("·", "|", "｜", " ").firstOrNull { it.isNotBlank() } ?: continue
        if (regex.matches(part)) return part
    }
    return ""
}

internal suspend fun UiDriver.readTopName(): String {
    val h = screenHeight()
    val w = screenWidth()
    val noise = setOf(
        "消息", "返回", "更多", "···", "…", "发送", "职位", "公司", "BOSS直聘", "智联招聘", "在线", "活跃",
        "设置", "搜索", "立即沟通", "继续沟通", "已沟通", "投递", "分享", "收藏", "招呼", "打招呼",
    )
    val els = allElements().filter {
        it.text.isNotBlank() && it.top < h * 18 / 100 && it.text.length in 1..14 &&
            it.text !in noise && !it.text.contains(":") && !it.text.contains("：") &&
            !it.text.matches(Regex("\\d+"))
    }
    return els.sortedWith(compareBy({ it.top / 24 }, { it.left })).firstOrNull { it.left > w / 8 }?.text
        ?: els.firstOrNull()?.text.orEmpty()
}

internal suspend fun UiDriver.readProfileName(): String =
    ProfileNamePicker.pick(allElements(), screenWidth(), screenHeight())

internal suspend fun UiDriver.isLoginPage(): Boolean =
    exists(UiSelector(text = "登录/注册")) ||
        exists(UiSelector(textContains = "登录/注册")) ||
        exists(UiSelector(text = "立即登录")) ||
        exists(UiSelector(text = "去登录")) ||
        exists(UiSelector(text = "手机号登录"))

internal suspend fun UiDriver.backTimes(n: Int) {
    repeat(n) {
        pressBack()
        sleep(550)
    }
}

/**
 * 在当前打开的筛选面板里按文本点选一个选项；面板内可滚动查找。
 * 选项已可见直接点；每次滑动后比对页面签名，无变化判定已到顶/到底并停止，
 * 不再无条件继续上拉/下拉（BUG-035）。shouldCancel 为 true 时抛 AutomationCancelledException。
 */
internal suspend fun UiDriver.pickOptionByText(
    value: String,
    shouldCancel: () -> Boolean = { false },
): Boolean {
    val selector = UiSelector(text = value)
    val contained = UiSelector(textContains = value)

    suspend fun tryClickVisible(): Boolean? {
        // 只点屏幕内可见的节点，避免点到面板外/已滚出屏幕的同名节点
        val h = screenHeight().coerceAtLeast(1)
        val el = (findElements(selector, 4) + findElements(contained, 4))
            .firstOrNull { it.bottom > 0 && it.top < h && it.right > it.left }
            ?: return null
        return clickElement(el)
    }

    suspend fun searchDirection(forward: Boolean): Boolean {
        repeat(10) {
            if (shouldCancel()) throw AutomationCancelledException()
            tryClickVisible()?.let { return it }
            val before = com.jobmate.app.core.AutomationGuards.pageSignature(allTexts())
            if (forward) scrollForward() else scrollBackward()
            sleep(400)
            val after = com.jobmate.app.core.AutomationGuards.pageSignature(allTexts())
            if (com.jobmate.app.core.AutomationGuards.reachedScrollBoundary(before, after)) {
                // 已到顶/到底：最后再确认一次选项是否就在当前屏
                return tryClickVisible() ?: false
            }
        }
        return tryClickVisible() ?: false
    }

    val found = searchDirection(forward = true) || searchDirection(forward = false)
    if (found) sleep(500)
    return found
}

/**
 * 向搜索框输入关键词：点击聚焦 → 重新定位输入框 → 输入 → 回读校验，
 * 失败在当前页重试（粘贴兜底），不整流程重入职位页（BUG-036）。
 * 旧逻辑直接对首次找到的 EditText 做 SET_TEXT 且不回读，节点未聚焦/已失效时
 * 输入静默失败，随后抛错导致引擎退回职位页重走。
 */
internal suspend fun UiDriver.typeSearchKeyword(
    keyword: String,
    shouldCancel: () -> Boolean = { false },
): Boolean {
    repeat(3) { attempt ->
        if (shouldCancel()) throw AutomationCancelledException()
        val input = findElements(UiSelector(className = "EditText"), 4).firstOrNull()
            ?: return false
        if (com.jobmate.app.core.AutomationGuards.searchInputMatches(input.text, keyword)) return true
        clickElement(input)
        sleep(350)
        val focused = findElements(UiSelector(className = "EditText"), 4).firstOrNull() ?: input
        val typed = if (attempt == 1) pasteInto(focused, keyword) else typeElement(focused, keyword)
        sleep(350)
        val readback = findElements(UiSelector(className = "EditText"), 4)
            .firstOrNull()?.text.orEmpty()
        if (typed && com.jobmate.app.core.AutomationGuards.searchInputMatches(readback, keyword)) {
            return true
        }
        if (com.jobmate.app.core.AutomationGuards.searchInputMatches(readback, keyword)) return true
    }
    return false
}

/** 点击筛选页左侧分类栏（左侧 28% 宽度内的同名文字），用于把右侧列表滚动到对应分组。 */
internal suspend fun UiDriver.clickLeftNav(label: String): Boolean {
    val w = screenWidth()
    val elements = findElements(UiSelector(text = label), 8)
    val nav = elements.firstOrNull { it.left < w * 0.28 } ?: return false
    if (!clickElement(nav)) return false
    sleep(450)
    return true
}
