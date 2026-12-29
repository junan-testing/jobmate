package com.jobmate.app.automation

import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.jobmate.app.JobMateApp
import com.jobmate.app.R
import com.jobmate.app.core.AppThemeConfig
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Task
import com.jobmate.app.core.TaskStatus
import com.jobmate.app.core.ThemeColorSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * 投递任务悬浮窗：
 * - 常态为贴边吸附的 APP Logo 圆形气泡，Logo 带脉冲动效；
 * - 长按（或单击）气泡展开操作面板，显示进度占比与暂停/继续/退出；
 * - 面板可拖动、自动吸边，闲置数秒后自动收回气泡；
 * - 使用无障碍叠加层（TYPE_ACCESSIBILITY_OVERLAY），无需额外悬浮窗权限。
 */
class TaskOverlay(private val service: AutoAccessibilityService) {

    private val app = service.applicationContext as JobMateApp
    private val wm: WindowManager? = service.getSystemService(WindowManager::class.java)
    private val density = service.resources.displayMetrics.density
    private var job: Job? = null

    private var container: FrameLayout? = null
    private var bubble: FrameLayout? = null
    private var panel: LinearLayout? = null
    private var logo: ImageView? = null
    private var glow: View? = null
    private var titleView: TextView? = null
    private var progressText: TextView? = null
    private var stepText: TextView? = null
    private var bar: ProgressBar? = null
    private var mainBtn: TextView? = null
    private var syncBtn: TextView? = null
    private var taskSectionField: View? = null
    private var mainRowField: View? = null
    private var syncRowField: View? = null
    private var exitRowField: View? = null
    private var taskListBox: LinearLayout? = null
    private var latestData: LoadedData? = null
    private var params: WindowManager.LayoutParams? = null
    private var added = false
    private var collapsed = true
    private var syncShowing = false
    private var operationShowing = false
    private var operationStopping = false
    private var operationDismissed = false
    private var exitLabel: TextView? = null

    private var lastTaskId = 0L
    private var selectedTaskId = 0L
    private var dismissedTaskId = 0L
    private var resumePending = false
    private val actionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val handler = Handler(Looper.getMainLooper())
    private var longPressRunnable: Runnable? = null
    private var autoCollapseRunnable: Runnable? = null
    private var logoAnimator: ValueAnimator? = null
    private var glowAnimator: ValueAnimator? = null
    private var snapAnimator: ValueAnimator? = null
    private var syncBarAnimator: ValueAnimator? = null

    private val bubbleSize get() = px(60)
    private val panelWidth get() = px(252)

    private fun px(v: Int): Int = (v * density + 0.5f).toInt()
    private fun screenW(): Int = service.resources.displayMetrics.widthPixels
    private fun screenH(): Int = service.resources.displayMetrics.heightPixels

    fun start() {
        job?.cancel()
        job = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            combine(app.engine.state, app.store.data, SyncProgressBus.state) { state, data, sync ->
                Triple(state, data, sync)
            }.collect { (state, data, sync) -> update(state, data, sync) }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        actionScope.cancel()
        handler.removeCallbacksAndMessages(null)
        syncShowing = false
        stopSyncBarAnimator()
        hide()
    }

    private fun update(state: EngineStateHolder.ViewState, data: LoadedData, sync: SyncProgress) {
        latestData = data
        if (container != null) applyOverlayTheme(data.themeConfig)
        if (sync.running) {
            syncShowing = true
            showSync(sync)
            return
        }
        if (syncShowing) {
            syncShowing = false
            stopSyncBarAnimator()
        }
        val runningTask = state.running && state.taskId > 0L
        // 追聊、手动发送、检测/切换账号等所有会操作招聘 App 的功能都显示悬浮窗
        if (state.running && !runningTask) {
            if (operationDismissed) return
            operationShowing = true
            showOperation(state.label, state.step)
            return
        }
        if (operationShowing) {
            operationShowing = false
            stopSyncBarAnimator()
        }
        operationStopping = false
        operationDismissed = false
        if (runningTask) {
            lastTaskId = state.taskId
            dismissedTaskId = 0L
            val task = data.tasks.firstOrNull { it.id == state.taskId }
            show(running = true, task = task, step = state.step)
            return
        }
        if (lastTaskId > 0L && dismissedTaskId != lastTaskId) {
            val task = data.tasks.firstOrNull { it.id == lastTaskId }
            if (task != null && task.status == TaskStatus.PAUSED) {
                show(running = false, task = task, step = state.step)
                return
            }
        }
        // 无障碍服务开启期间悬浮窗常驻：空闲、完成或退出任务后保留贴边气泡
        showIdle(data)
    }

    private fun show(running: Boolean, task: Task?, step: String) {
        ensureView()
        if (running) resumePending = false
        val root = container ?: return
        val p = params ?: return
        if (!added) {
            runCatching {
                wm?.addView(root, p)
                added = true
            }
            startAnimations()
        }
        titleView?.text = if (running) "海投助手 · 投递中" else "海投助手 · 已暂停"
        val executed = task?.executed ?: 0
        val total = task?.deliveryCap ?: 0
        val pct = if (total > 0) (executed * 100 / total).coerceIn(0, 100) else 0
        progressText?.text = "已投递 $executed/$total（$pct%）"
        bar?.progress = pct
        stepText?.text = if (running) step.ifBlank { "准备中…" } else "点击“继续”可恢复任务"
        if (task != null) selectedTaskId = task.id
        taskSectionField?.visibility = if (running) View.GONE else View.VISIBLE
        mainRowField?.visibility = View.VISIBLE
        syncRowField?.visibility = if (running) View.GONE else View.VISIBLE
        exitRowField?.visibility = if (task != null) View.VISIBLE else View.GONE
        exitLabel?.text = "退出当前任务"
        syncBtn?.text = "同步消息"
        refreshTaskList()
        updateMainActionLabel()
    }

    private fun ensureView() {
        if (container != null) return
        val root = FrameLayout(service)
        container = root
        root.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                snapToEdge(animate = true)
                true
            } else {
                false
            }
        }
        bubble = buildBubble()
        panel = buildPanel()
        root.addView(bubble)
        applyOverlayTheme(latestData?.themeConfig ?: AppThemeConfig())
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenW() - bubbleSize
            y = px(140)
        }
    }

    // ------------------------- 气泡（常态） -------------------------

    private fun buildBubble(): FrameLayout {
        val b = FrameLayout(service)
        b.layoutParams = FrameLayout.LayoutParams(bubbleSize, bubbleSize)
        val g = View(service).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.argb(110, 0, 113, 236))
            }
            alpha = 0.6f
        }
        glow = g
        b.addView(g, FrameLayout.LayoutParams(bubbleSize, bubbleSize, Gravity.CENTER))
        val iv = ImageView(service).apply {
            setImageResource(R.drawable.splash_cat)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.WHITE)
                setStroke(px(2), Color.argb(45, 0, 0, 0))
            }
            clipToOutline = true
            elevation = px(4).toFloat()
        }
        logo = iv
        b.addView(iv, FrameLayout.LayoutParams(px(48), px(48), Gravity.CENTER))
        attachBubbleTouch(b)
        return b
    }

    private fun attachBubbleTouch(view: FrameLayout) {
        val touchSlop = px(5)
        var startX = 0
        var startY = 0
        var downX = 0f
        var downY = 0f
        var dragging = false
        var longPressed = false
        view.setOnTouchListener { _, e ->
            val p = params ?: return@setOnTouchListener false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = p.x
                    startY = p.y
                    downX = e.rawX
                    downY = e.rawY
                    dragging = false
                    longPressed = false
                    cancelLongPress()
                    val r = Runnable {
                        longPressed = true
                        if (collapsed) expand()
                    }
                    longPressRunnable = r
                    handler.postDelayed(r, 420)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && hypot(dx, dy) > touchSlop) {
                        dragging = true
                        cancelLongPress()
                    }
                    if (dragging) {
                        p.x = (startX + dx).toInt().coerceIn(0, (screenW() - bubbleSize).coerceAtLeast(0))
                        p.y = (startY + dy).toInt().coerceIn(0, (screenH() - bubbleSize).coerceAtLeast(0))
                        runCatching { wm?.updateViewLayout(container, p) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    cancelLongPress()
                    if (dragging) {
                        snapToEdge(animate = true)
                    } else if (!longPressed) {
                        expand()
                    }
                    dragging = false
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    cancelLongPress()
                    if (dragging) snapToEdge(animate = true)
                    dragging = false
                    true
                }
                else -> false
            }
        }
    }

    // ------------------------- 操作内容面板 -------------------------

    private fun buildPanel(): LinearLayout {
        val card = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(panelWidth, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(px(14), px(12), px(14), px(12))
            background = GradientDrawable().apply {
                setColor(Color.rgb(250, 252, 255))
                cornerRadius = px(22).toFloat()
                setStroke(px(1), Color.argb(110, 255, 255, 255))
            }
            elevation = px(10).toFloat()
        }
        val headerWrap = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
        }
        val grabber = View(service).apply {
            layoutParams = LinearLayout.LayoutParams(px(34), px(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = px(2)
                bottomMargin = px(6)
            }
            background = GradientDrawable().apply {
                setColor(Color.argb(90, 100, 110, 125))
                cornerRadius = px(2).toFloat()
            }
        }
        headerWrap.addView(grabber)
        val header = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(service).apply {
            text = "海投助手"
            textSize = 15f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.parseColor("#111827"))
        }
        titleView = title
        val collapseBtn = TextView(service).apply {
            text = "收起"
            textSize = 12f
            setTextColor(Color.parseColor("#6B7280"))
            setPadding(px(10), px(4), px(6), px(4))
            setOnClickListener { collapse() }
        }
        header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(collapseBtn)
        headerWrap.addView(header)

        val listLabel = TextView(service).apply {
            text = "选择任务"
            textSize = 11f
            setTextColor(Color.parseColor("#6B7280"))
            setPadding(0, px(8), 0, px(4))
        }
        val scroll = ScrollView(service).apply {
            isVerticalScrollBarEnabled = true
            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
            isFillViewport = false
        }
        val taskBox = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
        }
        taskListBox = taskBox
        scroll.addView(taskBox)
        val taskSection = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            addView(listLabel)
            addView(scroll, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, px(96)))
        }
        taskSectionField = taskSection

        val pt = TextView(service).apply {
            text = "已投递 0/0（0%）"
            textSize = 16f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.parseColor("#111827"))
            setPadding(0, px(8), 0, px(2))
        }
        progressText = pt
        val st = TextView(service).apply {
            text = ""
            textSize = 11f
            setTextColor(Color.parseColor("#6B7280"))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        stepText = st
        val progress = ProgressBar(service, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = ColorStateList.valueOf(Color.parseColor("#0071EC"))
            progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#E5E7EB"))
        }
        bar = progress
        val mainRow = LinearLayout(service).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val main = pillButton("开始投递", "#0071EC", "#FFFFFF") { onMainClick() }
        mainBtn = main
        mainRow.addView(main, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(40)))
        mainRowField = mainRow

        val syncRow = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
        }
        val divider1 = View(service).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, px(1)).apply {
                topMargin = px(10)
                bottomMargin = px(8)
            }
            background = GradientDrawable().apply { setColor(Color.argb(70, 120, 130, 145)) }
        }
        val syncLabel = TextView(service).apply {
            text = "消息同步"
            textSize = 11f
            setTextColor(Color.parseColor("#6B7280"))
            setPadding(0, 0, 0, px(4))
        }
        val sync = pillButton("同步消息", "#EAF1FB", "#1F3A5F") { onSyncClick() }
        syncBtn = sync
        syncRow.addView(divider1)
        syncRow.addView(syncLabel)
        syncRow.addView(sync, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(38)))
        syncRowField = syncRow

        val exitRow = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
        }
        val divider2 = View(service).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, px(1)).apply {
                topMargin = px(8)
                bottomMargin = px(8)
            }
            background = GradientDrawable().apply { setColor(Color.argb(70, 120, 130, 145)) }
        }
        val exitText = TextView(service).apply {
            text = "退出当前任务"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#D92B21"))
            background = GradientDrawable().apply {
                setColor(Color.argb(16, 217, 43, 33))
                cornerRadius = px(12).toFloat()
            }
            setPadding(0, px(9), 0, px(9))
            setOnClickListener { onExitClick() }
        }
        exitRow.addView(divider2)
        exitRow.addView(exitText, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        exitLabel = exitText
        exitRowField = exitRow

        card.addView(headerWrap, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(pt)
        card.addView(st, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(progress, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, px(6)).apply { topMargin = px(8); bottomMargin = px(10) })
        card.addView(taskSection, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(mainRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(syncRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        card.addView(exitRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        attachPanelDrag(headerWrap)
        return card
    }

    private fun attachPanelDrag(handle: View) {
        var startX = 0
        var startY = 0
        var downX = 0f
        var downY = 0f
        handle.setOnTouchListener { _, e ->
            val p = params ?: return@setOnTouchListener false
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = p.x
                    startY = p.y
                    downX = e.rawX
                    downY = e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val rootH = container?.height ?: px(150)
                    p.x = (startX + (e.rawX - downX)).toInt().coerceIn(0, (screenW() - panelWidth).coerceAtLeast(0))
                    p.y = (startY + (e.rawY - downY)).toInt().coerceIn(0, (screenH() - rootH).coerceAtLeast(0))
                    runCatching { wm?.updateViewLayout(container, p) }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    snapToEdge(animate = true)
                    true
                }
                else -> false
            }
        }
    }

    private fun pillButton(text: String, bg: String, fg: String, onClick: () -> Unit): TextView {
        return TextView(service).apply {
            this.text = text
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.parseColor(fg))
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bg))
                cornerRadius = px(12).toFloat()
            }
            setOnClickListener { onClick() }
        }
    }

    // ------------------------- 展开 / 收起 / 吸附 -------------------------

    private fun expand() {
        if (!collapsed) return
        val root = container ?: return
        val pnl = panel ?: return
        collapsed = false
        root.removeAllViews()
        root.addView(pnl)
        root.requestLayout()
        root.post {
            val p = params ?: return@post
            runCatching { wm?.updateViewLayout(root, p) }
            snapToEdge(animate = false)
            scheduleAutoCollapse()
        }
    }

    private fun collapse() {
        if (collapsed) return
        val root = container ?: return
        val b = bubble ?: return
        cancelAutoCollapse()
        collapsed = true
        root.removeAllViews()
        root.addView(b)
        root.requestLayout()
        root.post {
            val p = params ?: return@post
            runCatching { wm?.updateViewLayout(root, p) }
            snapToEdge(animate = false)
        }
    }

    private fun scheduleAutoCollapse() {
        cancelAutoCollapse()
        val r = Runnable { if (!collapsed) collapse() }
        autoCollapseRunnable = r
        handler.postDelayed(r, 7000)
    }

    private fun cancelAutoCollapse() {
        autoCollapseRunnable?.let { handler.removeCallbacks(it) }
        autoCollapseRunnable = null
    }

    private fun cancelLongPress() {
        longPressRunnable?.let { handler.removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun snapToEdge(animate: Boolean) {
        val p = params ?: return
        val root = container ?: return
        val w = if (collapsed) bubbleSize else panelWidth
        val h = root.height.coerceAtLeast(if (collapsed) bubbleSize else px(120))
        val targetX = if (p.x + w / 2 < screenW() / 2) 0 else (screenW() - w).coerceAtLeast(0)
        p.y = p.y.coerceIn(0, (screenH() - h).coerceAtLeast(0))
        snapAnimator?.cancel()
        if (!animate) {
            p.x = targetX
            runCatching { wm?.updateViewLayout(root, p) }
            return
        }
        val anim = ValueAnimator.ofInt(p.x, targetX).apply {
            duration = 180
            addUpdateListener {
                p.x = it.animatedValue as Int
                runCatching { wm?.updateViewLayout(root, p) }
            }
        }
        snapAnimator = anim
        anim.start()
    }

    private fun startAnimations() {
        if (glowAnimator == null) {
            glowAnimator = ValueAnimator.ofFloat(0.62f, 1.28f).apply {
                duration = 1200
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                addUpdateListener { anim ->
                    val v = anim.animatedValue as Float
                    glow?.scaleX = v
                    glow?.scaleY = v
                    glow?.alpha = (1.35f - v).coerceIn(0.15f, 0.85f)
                }
                start()
            }
        }
        if (logoAnimator == null) {
            logoAnimator = ValueAnimator.ofFloat(1f, 1.06f).apply {
                duration = 900
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                addUpdateListener { anim ->
                    val v = anim.animatedValue as Float
                    logo?.scaleX = v
                    logo?.scaleY = v
                }
                start()
            }
        }
    }

    private fun stopAnimations() {
        logoAnimator?.cancel()
        logoAnimator = null
        glowAnimator?.cancel()
        glowAnimator = null
        snapAnimator?.cancel()
        snapAnimator = null
    }

    private fun hide() {
        cancelAutoCollapse()
        cancelLongPress()
        if (added) {
            container?.let { runCatching { wm?.removeView(it) } }
            added = false
        }
        // 下次任务启动时仍以贴边气泡为常态
        val root = container
        val b = bubble
        if (root != null && b != null && !collapsed) {
            root.removeAllViews()
            root.addView(b)
            collapsed = true
            root.requestLayout()
        }
        stopAnimations()
    }

    /** 消息同步（手动同步与首次初始化）期间显示进度悬浮窗，不显示任务按钮。 */
    private fun showSync(sync: SyncProgress) {
        ensureView()
        val root = container ?: return
        val p = params ?: return
        if (!added) {
            runCatching {
                wm?.addView(root, p)
                added = true
            }
            startAnimations()
        }
        cancelAutoCollapse()
        if (collapsed) {
            collapsed = false
            val pnl = panel ?: return
            root.removeAllViews()
            root.addView(pnl)
            root.requestLayout()
        }
        titleView?.text = "海投助手 · ${sync.label}"
        progressText?.text = if (sync.pages > 0) {
            "${sync.platform.ifBlank { "消息同步" }} · 第 ${sync.pages} 页"
        } else {
            sync.detail.ifBlank { "正在同步消息…" }
        }
        stepText?.text = if (sync.conversations > 0 || sync.companies > 0) {
            "已读取 ${sync.conversations} 条会话 · ${sync.companies} 家公司"
        } else {
            sync.detail.ifBlank { "正在上滑读取全部会话…" }
        }
        taskSectionField?.visibility = View.GONE
        mainRowField?.visibility = View.GONE
        syncRowField?.visibility = View.VISIBLE
        exitRowField?.visibility = View.VISIBLE
        exitLabel?.text = "退出同步"
        syncBtn?.text = "暂停同步"
        refreshTaskList()
        startSyncBarAnimation()
        root.post {
            runCatching { wm?.updateViewLayout(root, p) }
            snapToEdge(animate = false)
        }
    }

    /** 其他会操作招聘 App 的操作（追聊、发消息、检测/切换账号）显示悬浮窗提示。 */
    private fun showOperation(label: String, step: String) {
        ensureView()
        val root = container ?: return
        val p = params ?: return
        if (!added) {
            runCatching {
                wm?.addView(root, p)
                added = true
            }
            startAnimations()
        }
        cancelAutoCollapse()
        if (collapsed) {
            collapsed = false
            val pnl = panel ?: return
            root.removeAllViews()
            root.addView(pnl)
            root.requestLayout()
        }
        titleView?.text = "海投助手 · ${label.ifBlank { "操作中" }}"
        progressText?.text = label.ifBlank { "正在操作招聘 App" }
        val followUp = label == "定时追聊"
        stepText?.text = when {
            followUp && operationStopping -> "正在停止追聊…"
            else -> step.ifBlank { "正在操作招聘 App…" }
        }
        taskSectionField?.visibility = View.GONE
        mainRowField?.visibility = if (followUp) View.VISIBLE else View.GONE
        if (followUp) {
            mainBtn?.text = if (operationStopping) "正在停止…" else "暂停追聊"
            mainBtn?.isEnabled = !operationStopping
            mainBtn?.alpha = if (operationStopping) 0.5f else 1f
        }
        syncRowField?.visibility = View.GONE
        exitRowField?.visibility = if (followUp) View.VISIBLE else View.GONE
        exitLabel?.text = "退出追聊"
        refreshTaskList()
        startSyncBarAnimation()
        root.post {
            runCatching { wm?.updateViewLayout(root, p) }
            snapToEdge(animate = false)
        }
    }

    private fun startSyncBarAnimation() {
        if (syncBarAnimator != null) return
        val anim = ValueAnimator.ofFloat(0f, 100f).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                bar?.progress = (it.animatedValue as Float).toInt().coerceIn(0, 100)
            }
            start()
        }
        syncBarAnimator = anim
    }

    private fun stopSyncBarAnimator() {
        syncBarAnimator?.cancel()
        syncBarAnimator = null
        bar?.progress = 0
    }

    private fun applyOverlayTheme(config: AppThemeConfig) {
        val bubbleBg = config.bubbleBackground ?: ThemeColorSlot.BUBBLE_BACKGROUND.defaultColor
        val primary = config.primary ?: ThemeColorSlot.PRIMARY.defaultColor
        val unselected = config.unselected ?: ThemeColorSlot.UNSELECTED.defaultColor
        logo?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(bubbleBg)
            setStroke(px(2), Color.argb(45, 0, 0, 0))
        }
        logo?.clearColorFilter()
        bubble?.alpha = config.bubbleAlpha ?: 1f
        panel?.alpha = config.panelAlpha ?: 1f
        glow?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor((bubbleBg and 0x00FFFFFF) or (110 shl 24))
        }
        mainBtn?.background = GradientDrawable().apply {
            setColor(primary)
            cornerRadius = px(12).toFloat()
        }
        val darkPrimary = (Color.red(primary) * 0.299f + Color.green(primary) * 0.587f +
            Color.blue(primary) * 0.114f) < 0.58f
        mainBtn?.setTextColor(if (darkPrimary) Color.WHITE else Color.parseColor("#111827"))
        syncBtn?.background = GradientDrawable().apply {
            setColor(unselected)
            cornerRadius = px(12).toFloat()
        }
        bar?.progressTintList = ColorStateList.valueOf(primary)
    }

    private fun refreshTaskList() {
        val box = taskListBox ?: return
        val data = latestData ?: return
        box.removeAllViews()
        if (data.tasks.isEmpty()) {
            val empty = TextView(service).apply {
                text = "暂无任务"
                textSize = 12f
                setTextColor(Color.parseColor("#6B7280"))
                setPadding(px(8), px(8), px(8), px(8))
            }
            box.addView(empty)
            return
        }
        val state = app.engine.state.value
        if (data.tasks.none { it.id == selectedTaskId }) {
            selectedTaskId = data.tasks.firstOrNull { it.id == lastTaskId }?.id
                ?: data.tasks.firstOrNull { it.deliveryCap <= 0 || it.executed < it.deliveryCap }?.id
                ?: data.tasks.firstOrNull()?.id
                ?: 0L
        }
        data.tasks.forEach { task ->
            val active = state.running && state.taskId == task.id
            val selected = task.id == selectedTaskId
            val status = when {
                active -> "运行中"
                task.deliveryCap > 0 && task.executed >= task.deliveryCap -> "已完成"
                task.executed > 0 -> "未完成"
                else -> "未开始"
            }
            val row = TextView(service).apply {
                text = "${task.name} · $status  ${task.executed}/${task.deliveryCap}"
                textSize = 12f
                setTextColor(
                    if (active || selected) Color.parseColor("#0062CE") else Color.parseColor("#111827"),
                )
                gravity = Gravity.CENTER_VERTICAL
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(px(8), px(7), px(8), px(7))
                background = GradientDrawable().apply {
                    setColor(
                        if (active || selected) Color.argb(220, 224, 240, 255)
                        else Color.argb(130, 238, 243, 250),
                    )
                    cornerRadius = px(10).toFloat()
                }
                setOnClickListener {
                    val st = app.engine.state.value
                    if (st.running || SyncProgressBus.state.value.running) return@setOnClickListener
                    selectedTaskId = task.id
                    refreshTaskList()
                    updateMainActionLabel()
                }
            }
            box.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = px(5) },
            )
        }
    }

    private fun updateMainActionLabel() {
        if (resumePending) {
            mainBtn?.text = "正在继续…"
            mainBtn?.isEnabled = false
            mainBtn?.alpha = 0.5f
            return
        }
        val state = app.engine.state.value
        if (state.running && state.taskId > 0L) {
            mainBtn?.text = "暂停"
            mainBtn?.isEnabled = true
            mainBtn?.alpha = 1f
            return
        }
        val task = latestData?.tasks?.firstOrNull { it.id == selectedTaskId }
        val finished = task != null && task.deliveryCap > 0 && task.executed >= task.deliveryCap
        val accountEnabled = task != null && latestData?.account(task.accountId)?.enabled == true
        mainBtn?.text = when {
            task == null -> "开始投递"
            finished -> "已完成"
            task.executed > 0 -> "继续投递"
            else -> "开始投递"
        }
        mainBtn?.isEnabled = task != null && !finished && accountEnabled
        mainBtn?.alpha = if (task != null && !finished && accountEnabled) 1f else 0.5f
    }

    private fun showIdle(data: LoadedData?) {
        ensureView()
        val root = container ?: return
        val p = params ?: return
        if (!added) {
            runCatching {
                wm?.addView(root, p)
                added = true
            }
            startAnimations()
        }
        val task = if (lastTaskId > 0L) data?.tasks?.firstOrNull { it.id == lastTaskId } else null
        titleView?.text = "海投助手"
        taskSectionField?.visibility = View.VISIBLE
        mainRowField?.visibility = View.VISIBLE
        syncRowField?.visibility = View.VISIBLE
        exitRowField?.visibility = if (task != null) View.VISIBLE else View.GONE
        exitLabel?.text = "退出当前任务"
        syncBtn?.text = "同步消息"
        if (task != null) {
            val executed = task.executed
            val total = task.deliveryCap
            val pct = if (total > 0) (executed * 100 / total).coerceIn(0, 100) else 0
            val finished = total > 0 && executed >= total
            progressText?.text = "已投递 $executed/$total（$pct%）"
            bar?.progress = pct
            stepText?.text = when {
                finished -> "任务已完成"
                executed > 0 -> "任务未完成，可继续投递"
                else -> "任务未开始，可开始投递"
            }
        } else {
            progressText?.text = "暂无进行中的任务"
            bar?.progress = 0
            stepText?.text = "选择任务后点击开始投递，或先同步消息"
        }
        refreshTaskList()
        updateMainActionLabel()
        if (!collapsed) scheduleAutoCollapse() else cancelAutoCollapse()
        root.post {
            runCatching { wm?.updateViewLayout(root, p) }
            snapToEdge(animate = false)
        }
    }

    private fun onMainClick() {
        // 点击继续后，在引擎真正进入运行态前忽略重复点击，避免第二次点击被当成“暂停”
        if (resumePending) return
        if (SyncProgressBus.state.value.running) {
            app.engine.cancelSync()
            stepText?.text = "正在暂停消息同步…"
            scheduleAutoCollapse()
            return
        }
        val state = app.engine.state.value
        if (state.running && state.taskId > 0L) {
            stepText?.text = "正在暂停…"
            app.engine.pauseTask(state.taskId)
            scheduleAutoCollapse()
            return
        }
        if (state.running && state.taskId <= 0L) {
            if (state.label == "定时追聊") {
                operationStopping = true
                app.engine.stopCurrent()
                mainBtn?.text = "正在停止…"
                mainBtn?.isEnabled = false
                mainBtn?.alpha = 0.5f
                stepText?.text = "正在暂停追聊…"
            }
            return
        }
        val data = app.store.data.value
        val candidate = data.tasks.firstOrNull {
            it.id == selectedTaskId &&
                (it.deliveryCap <= 0 || it.executed < it.deliveryCap) &&
                data.account(it.accountId)?.enabled == true
        } ?: data.tasks.firstOrNull { task ->
            data.account(task.accountId)?.enabled == true && (task.deliveryCap <= 0 || task.executed < task.deliveryCap)
        } ?: data.tasks.firstOrNull { task -> data.account(task.accountId)?.enabled == true }
        if (candidate != null) {
            if (resumePending) return
            resumePending = true
            selectedTaskId = candidate.id
            lastTaskId = candidate.id
            dismissedTaskId = 0L
            mainBtn?.text = "正在继续…"
            mainBtn?.isEnabled = false
            mainBtn?.alpha = 0.5f
            app.engine.startTask(candidate.id)
            handler.postDelayed({
                if (resumePending) {
                    resumePending = false
                    updateMainActionLabel()
                }
            }, 6_500)
        } else {
            stepText?.text = "暂无可用任务，请先在应用内新建任务"
        }
        scheduleAutoCollapse()
    }

    private fun onSyncClick() {
        if (SyncProgressBus.state.value.running) {
            app.engine.cancelSync()
            return
        }
        if (app.engine.state.value.running) {
            stepText?.text = "任务运行中，请先暂停再同步"
            scheduleAutoCollapse()
            return
        }
        actionScope.launch {
            runCatching { app.engine.syncConversations() }
            scheduleAutoCollapse()
        }
    }

    private fun onExitClick() {
        if (SyncProgressBus.state.value.running) {
            app.engine.cancelSync()
            lastTaskId = 0L
            dismissedTaskId = 0L
            collapse()
            showIdle(app.store.data.value)
            return
        }
        val state = app.engine.state.value
        if (state.running && state.taskId <= 0L) {
            if (state.label == "定时追聊") {
                operationStopping = true
                operationDismissed = true
                app.engine.stopCurrent()
            }
            collapse()
            showIdle(app.store.data.value)
            return
        }
        val taskId = lastTaskId
        if (taskId > 0L && app.engine.state.value.running) {
            app.engine.pauseTask(taskId)
        }
        lastTaskId = 0L
        dismissedTaskId = 0L
        collapse()
        showIdle(app.store.data.value)
    }
}
