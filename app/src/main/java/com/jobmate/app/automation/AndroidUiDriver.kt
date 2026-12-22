package com.jobmate.app.automation

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.jobmate.app.core.Platform

/**
 * 基于 AccessibilityService 的真实驱动。
 * 所有节点操作切到主线程，等待/间隔使用协程 delay。
 */
class AndroidUiDriver(private val service: AutoAccessibilityService) : UiDriver {

    override suspend fun launchApp(packageName: String): Boolean = withContext(Dispatchers.Main) {
        // 返回本应用时，后台 startActivity 可能被系统拦截：先尝试把自己的任务移到前台，再显式启动
        if (packageName == service.packageName) {
            runCatching {
                service.getSystemService(ActivityManager::class.java)?.appTasks?.firstOrNull()?.moveToFront()
            }
        }
        val intent = service.packageManager.getLaunchIntentForPackage(packageName) ?: return@withContext false
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
        )
        runCatching { service.startActivity(intent) }.isSuccess
    }

    override suspend fun waitFor(selector: UiSelector, timeoutMs: Long): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (true) {
            if (exists(selector)) return true
            if (System.currentTimeMillis() >= end) return false
            delay(250)
        }
    }

    override suspend fun findElements(selector: UiSelector, limit: Int): List<UiElement> = withContext(Dispatchers.Main) {
        val nodes = collect(selector, selector.index + limit)
        nodes.drop(selector.index).take(limit).map { it.toElement() }
    }

    override suspend fun listRows(): List<List<String>> = withContext(Dispatchers.Main) {
        val scroll = findScrollableNode() ?: return@withContext emptyList()
        val rows = ArrayList<List<String>>()
        val childCount = minOf(scroll.childCount, 60)
        for (i in 0 until childCount) {
            val child = scroll.getChild(i) ?: continue
            val texts = collectTexts(child, 30)
            if (texts.isNotEmpty()) rows.add(texts)
        }
        rows
    }

    override suspend fun allElements(): List<UiElement> = withContext(Dispatchers.Main) {
        val out = ArrayList<UiElement>()
        bfs { node ->
            val hasText = !node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()
            // 有些页面（如 BOSS 的“我的”）文本节点的 isVisibleToUser 为 false，但实际在屏幕上；
            // 这里不做可见性过滤，交给后续按屏幕区域/文本规则筛选。
            if (hasText) out.add(node.toElement())
        }
        out
    }

    override suspend fun clickElement(element: UiElement): Boolean = withContext(Dispatchers.Main) {
        val node = element.node as? AccessibilityNodeInfo ?: return@withContext false
        if (performClick(node)) return@withContext true
        var parent: AccessibilityNodeInfo? = node.parent
        var depth = 0
        while (parent != null && depth < 6) {
            if (parent.isClickable && parent.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return@withContext true
            parent = parent.parent
            depth++
        }
        // 兜底：按元素中心点点击
        dispatchTap(element.centerX.toFloat(), element.centerY.toFloat())
    }

    override suspend fun typeElement(element: UiElement, text: String, submit: Boolean): Boolean {
        val node = element.node as? AccessibilityNodeInfo ?: return false
        val ok = withContext(Dispatchers.Main) {
            node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
            }
            var done = node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            if (!done) {
                // 某些自定义输入框不支持 SET_TEXT：剪贴板 + 粘贴兜底
                val cm = service.getSystemService(ClipboardManager::class.java)
                cm?.setPrimaryClip(ClipData.newPlainText("jobmate", text))
                node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                done = node.performAction(AccessibilityNodeInfo.ACTION_PASTE)
            }
            if (done && submit) {
                if (Build.VERSION.SDK_INT >= 30) node.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            }
            done
        }
        if (ok && submit) delay(500)
        return ok
    }

    override suspend fun pasteInto(element: UiElement, text: String): Boolean {
        val node = element.node as? AccessibilityNodeInfo ?: return false
        val prepared = withContext(Dispatchers.Main) {
            runCatching {
                val cm = service.getSystemService(ClipboardManager::class.java) ?: return@runCatching false
                cm.setPrimaryClip(ClipData.newPlainText("jobmate", text))
                node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                val clearArgs = Bundle().apply {
                    putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "")
                }
                node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, clearArgs)
                true
            }.getOrDefault(false)
        }
        if (!prepared) return false
        delay(180)
        return withContext(Dispatchers.Main) {
            runCatching { node.performAction(AccessibilityNodeInfo.ACTION_PASTE) }.getOrDefault(false)
        }
    }

    override suspend fun imeEnter(): Boolean = withContext(Dispatchers.Main) {
        if (Build.VERSION.SDK_INT < 30) return@withContext false
        val focused = service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return@withContext false
        focused.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
    }

    override suspend fun pressBack(): Boolean = withContext(Dispatchers.Main) {
        service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
    }

    override suspend fun scrollForward(): Boolean = run {
        val done = withContext(Dispatchers.Main) {
            val scroll = findScrollableNode()
            scroll != null && scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
        }
        if (done) { delay(600); true } else swipe(up = true)
    }

    override suspend fun scrollBackward(): Boolean = run {
        val done = withContext(Dispatchers.Main) {
            val scroll = findScrollableNode()
            scroll != null && scroll.performAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
        }
        if (done) { delay(600); true } else swipe(up = false)
    }

    override suspend fun swipeVertical(up: Boolean): Boolean = swipe(up)

    override suspend fun screenWidth(): Int = service.resources.displayMetrics.widthPixels

    override suspend fun screenHeight(): Int = service.resources.displayMetrics.heightPixels

    override suspend fun currentPackage(): String? = withContext(Dispatchers.Main) {
        service.rootInActiveWindow?.packageName?.toString()
    }

    override suspend fun tapAtFraction(fx: Float, fy: Float): Boolean = withContext(Dispatchers.Main) {
        val w = service.resources.displayMetrics.widthPixels
        val h = service.resources.displayMetrics.heightPixels
        dispatchTap(w * fx, h * fy)
    }

    // 页面操作提速：等待时间统一缩短 35%（仍保留最短 120ms），轮询类等待会立即响应。
    override suspend fun sleep(ms: Long) = delay((ms * 0.65).toLong().coerceAtLeast(120L))

    // -----------------------------------------------------------------------
    // 内部
    // -----------------------------------------------------------------------

    private suspend fun swipe(up: Boolean): Boolean {
        val w = service.resources.displayMetrics.widthPixels.toFloat()
        val h = service.resources.displayMetrics.heightPixels.toFloat()
        val path = Path()
        if (up) {
            path.moveTo(w * 0.5f, h * 0.72f)
            path.lineTo(w * 0.5f, h * 0.32f)
        } else {
            path.moveTo(w * 0.5f, h * 0.32f)
            path.lineTo(w * 0.5f, h * 0.72f)
        }
        val ok = withContext(Dispatchers.Main) {
            val stroke = GestureDescription.StrokeDescription(path, 0, 320)
            service.dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        }
        delay(500)
        return ok
    }

    private suspend fun dispatchTap(x: Float, y: Float): Boolean = withContext(Dispatchers.Main) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 60)
        service.dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun performClick(node: AccessibilityNodeInfo): Boolean =
        node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)

    private val allowedPackages = setOf(Platform.BOSS.packageName, Platform.ZHAOPIN.packageName)

    private fun rootArea(node: AccessibilityNodeInfo): Int {
        val rect = android.graphics.Rect()
        node.getBoundsInScreen(rect)
        return (rect.width() * rect.height()).coerceAtLeast(0)
    }

    private fun roots(): List<AccessibilityNodeInfo> {
        val list = ArrayList<AccessibilityNodeInfo>(2)
        val active = service.rootInActiveWindow
        // 顶部悬浮窗（如 DSH 胶囊/悬浮球）可能抢走“活动窗口”，这里只接受招聘 App 的窗口
        if (active != null && active.packageName?.toString() in allowedPackages) {
            list.add(active)
        }
        if (list.isEmpty()) {
            runCatching {
                val candidates = service.windows.mapNotNull { it.root }
                    .filter { it.packageName?.toString() in allowedPackages }
                candidates.maxByOrNull { rootArea(it) }?.let { list.add(it) }
            }
        }
        return list
    }

    /** 深度优先遍历：避免宽而深的页面在广度优先时被节点上限截断、读不到内容区文本。 */
    private fun bfs(maxNodes: Int = 4000, visit: (AccessibilityNodeInfo) -> Unit) {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        roots().forEach { stack.addLast(it) }
        var visited = 0
        while (stack.isNotEmpty() && visited < maxNodes) {
            val node = stack.removeLast()
            visited++
            visit(node)
            val n = minOf(node.childCount, 80)
            for (i in 0 until n) {
                node.getChild(i)?.let { stack.addLast(it) }
            }
        }
    }

    private fun matches(node: AccessibilityNodeInfo, sel: UiSelector): Boolean {
        if (!node.isVisibleToUser) {
            // 部分 App（如 BOSS 消息列表）文本节点 isVisibleToUser=false 但真实在屏幕上，
            // 只要节点在屏幕内有可见区域就允许匹配，避免“列表里有人却找不到会话”。
            val rect = android.graphics.Rect()
            node.getBoundsInScreen(rect)
            val dm = service.resources.displayMetrics
            val onScreen = rect.width() > 0 && rect.height() > 0 &&
                rect.right > 0 && rect.bottom > 0 &&
                rect.left < dm.widthPixels && rect.top < dm.heightPixels
            if (!onScreen) return false
        }
        val t = node.text?.toString().orEmpty()
        val d = node.contentDescription?.toString().orEmpty()
        sel.text?.let { if (!t.equals(it, ignoreCase = true)) return false }
        sel.textContains?.let { if (!t.contains(it, ignoreCase = true)) return false }
        sel.textStartsWith?.let { if (!t.startsWith(it, ignoreCase = true)) return false }
        sel.desc?.let { if (!d.equals(it, ignoreCase = true)) return false }
        sel.descContains?.let { if (!d.contains(it, ignoreCase = true)) return false }
        sel.resId?.let { if (node.viewIdResourceName != it) return false }
        sel.className?.let {
            val cn = node.className?.toString().orEmpty()
            if (!(cn == it || cn.endsWith(".$it"))) return false
        }
        sel.clickable?.let { if (node.isClickable != it) return false }
        return true
    }

    private fun collect(selector: UiSelector, limit: Int): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        bfs { node ->
            if (out.size < limit && matches(node, selector)) out.add(node)
        }
        return out
    }

    private fun findScrollableNode(): AccessibilityNodeInfo? {
        var first: AccessibilityNodeInfo? = null
        var bestVertical: AccessibilityNodeInfo? = null
        var bestHeight = -1
        bfs { node ->
            if (!node.isScrollable) return@bfs
            if (first == null) first = node
            val rect = android.graphics.Rect()
            node.getBoundsInScreen(rect)
            // 分类标签栏等横向滚动条高度很小；优先选择纵向列表，避免同步时把“全部”右滑成其他分类
            if (rect.height() > rect.width() && rect.height() > bestHeight) {
                bestVertical = node
                bestHeight = rect.height()
            }
        }
        return bestVertical ?: first
    }

    private fun collectTexts(node: AccessibilityNodeInfo, limit: Int = 60): List<String> {
        val out = ArrayList<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(node)
        var visited = 0
        while (queue.isNotEmpty() && out.size < limit && visited < 200) {
            val n = queue.removeFirst()
            visited++
            val t = n.text?.toString()?.trim().orEmpty()
            val d = n.contentDescription?.toString()?.trim().orEmpty()
            for (x in listOf(t, d)) {
                if (x.isNotEmpty() && n.isVisibleToUser && out.lastOrNull() != x && x !in out) out.add(x)
            }
            val count = minOf(n.childCount, 40)
            for (i in 0 until count) n.getChild(i)?.let { queue.add(it) }
        }
        return out
    }

    private fun AccessibilityNodeInfo.toElement(): UiElement {
        val rect = android.graphics.Rect()
        getBoundsInScreen(rect)
        val rawText = text?.toString().orEmpty().trim()
        val rawDesc = contentDescription?.toString().orEmpty().trim()
        return UiElement(
            // 部分页面（如 BOSS 会话列表）把整行信息放在 contentDescription 里，比 text 更长
            text = if (rawDesc.length > rawText.length) rawDesc else rawText,
            desc = rawDesc,
            resId = viewIdResourceName,
            className = className?.toString(),
            clickable = isClickable,
            left = rect.left,
            top = rect.top,
            right = rect.right,
            bottom = rect.bottom,
            packageName = packageName?.toString(),
            rawText = rawText,
            node = this,
        )
    }
}
