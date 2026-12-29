package com.jobmate.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class GuidePointData(val title: String, val body: String)

private val guideTitles = listOf("权限准备", "添加招聘账号", "创建并运行海投", "消息同步与追聊")
private val guideTips = listOf(
    "先完成系统授权，自动投递和消息同步才能运行。",
    "添加与招聘 App 一致的账号昵称，并在登录后检测状态。",
    "配置职位搜索关键词、筛选条件和投递上限，保存后即可开始。",
    "在消息页同步会话，符合条件的会话会进入待追聊。",
)

@Composable
fun GuideScreen(
    accessibilityOn: Boolean,
    notifListenerOn: Boolean,
    onBack: () -> Unit,
    onFinish: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val colors = Ios.colors
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var step by rememberSaveable { mutableStateOf(0) }
    var tourActive by rememberSaveable { mutableStateOf(true) }
    val positions = remember { mutableStateListOf(0, 0, 0, 0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationGranted = remember(resumeTick) {
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun goTo(index: Int) {
        val next = index.coerceIn(0, guideTitles.lastIndex)
        step = next
        scope.launch { scrollState.animateScrollTo(positions.getOrElse(next) { 0 }) }
    }

    fun finishGuide() {
        tourActive = false
        scope.launch { scrollState.scrollTo(0) }
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("使用说明", onBack)
        if (tourActive) {
            GuideBubblePrompt(
                step = step,
                total = guideTitles.size,
                tip = guideTips[step],
                onPrev = { if (step > 0) goTo(step - 1) },
                onNext = {
                    if (step < guideTitles.lastIndex) goTo(step + 1)
                    else {
                        finishGuide()
                        onFinish?.invoke()
                    }
                },
            )
        } else {
            GuideDonePrompt(
                onRestart = {
                    tourActive = true
                    step = 0
                    scope.launch { scrollState.scrollTo(0) }
                },
            )
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            GuideStepCard(
                active = step == 0,
                dimmed = tourActive && step != 0,
                onPosition = { positions[0] = it },
            ) {
                GuideStepHeader("01", "权限准备", "首次使用前完成以下系统授权")
                GuidePermissionRow(
                    title = "自动操作权限",
                    desc = "用于执行投递、打招呼和消息发送",
                    granted = accessibilityOn,
                    onClick = {
                        if (!context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                            context.toast("请在系统设置中开启无障碍服务")
                        }
                    },
                )
                GuidePermissionRow(
                    title = "消息读取权限",
                    desc = "用于读取招聘 App 通知并同步消息",
                    granted = notifListenerOn,
                    onClick = {
                        if (!context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) {
                            context.toast("请在系统设置中开启通知使用权")
                        }
                    },
                )
                GuidePermissionRow(
                    title = "系统通知权限",
                    desc = "用于显示任务结果和待追聊提醒",
                    granted = notificationGranted,
                    onClick = { openAppNotificationSettings(context) },
                )
                Text(
                    "从系统设置返回后自动刷新权限状态。",
                    fontSize = 11.sp,
                    color = colors.secondary,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(start = 24.dp, top = 6.dp),
                )
            }

            GuideStepCard(
                active = step == 1,
                dimmed = tourActive && step != 1,
                onPosition = { positions[1] = it },
            ) {
                GuideStepHeader("02", "添加招聘账号", "确保账号与招聘 App 当前登录状态一致")
                GuidePoint(
                    "登记并检测登录",
                    "在「设置 → 招聘账号」添加账号，登录后在账号页点击「检测登录」。",
                )
                Text(
                    "界面操作演示 · 设置 / 账号 / 检测登录",
                    fontSize = 11.sp,
                    color = colors.secondary,
                    modifier = Modifier.padding(start = 29.dp, top = 9.dp),
                )
                GuideDemo(
                    active = tourActive && step == 1,
                    captions = listOf("在设置页点「账号」", "查看已添加的招聘账号", "点「检测登录」确认状态"),
                    modifier = Modifier.padding(start = 29.dp, top = 5.dp),
                    frames = listOf(
                        {
                            MockTitle("← 设置")
                            MockRow("账号", hot = true, trailing = "›")
                            MockRow("运行日志", trailing = "›")
                        },
                        {
                            MockTitle("← 账号")
                            MockRow("刘玉豪 · BOSS直聘")
                            MockRow("刘玉豪 · 智联招聘")
                            MockButton("添加账号")
                        },
                        {
                            MockTitle("← 账号")
                            MockRow("刘玉豪 · BOSS直聘", hot = true, trailing = "已登录")
                            MockButton("检测登录", primary = false)
                        },
                    ),
                )
            }

            GuideStepCard(
                active = step == 2,
                dimmed = tourActive && step != 2,
                onPosition = { positions[2] = it },
            ) {
                GuideStepHeader("03", "创建并运行海投", "按任务配置完成投递与打招呼")
                GuidePoint(
                    "任务设置",
                    "设置职位搜索关键词、筛选方案、投递上限、投递间隔和打招呼话术；屏蔽公司、岗位屏蔽词与标签黑名单在「设置 → 话术与名单 → 屏蔽管理」里分模块管理，每页可搜索并有示例说明，所有任务共用。",
                )
                Text(
                    "界面操作演示 · 海投 / 新建任务 / 开始运行",
                    fontSize = 11.sp,
                    color = colors.secondary,
                    modifier = Modifier.padding(start = 29.dp, top = 9.dp),
                )
                GuideDemo(
                    active = tourActive && step == 2,
                    captions = listOf("在海投页点「新建任务」", "填关键词与筛选条件", "保存后点「开始投递」"),
                    modifier = Modifier.padding(start = 29.dp, top = 5.dp),
                    frames = listOf(
                        {
                            MockTitle("← 海投")
                            MockRow("任务")
                            MockRow("投递记录")
                            MockButton("新建任务")
                        },
                        {
                            MockTitle("← 新建海投任务")
                            MockInput("职位搜索关键词：测试工程师")
                            MockInput("筛选条件：深圳 · 15-25K")
                            MockButton("下一步")
                        },
                        {
                            MockTitle("← 海投")
                            MockRow("后端开发", hot = true, trailing = "运行中")
                            MockRow("投递上限 10 个 · 间隔 15–30 秒")
                            MockButton("开始投递")
                        },
                    ),
                )
            }

            GuideStepCard(
                active = step == 3,
                dimmed = tourActive && step != 3,
                onPosition = { positions[3] = it },
            ) {
                GuideStepHeader("04", "消息同步与追聊", "统一管理会话、未读状态与自动追聊")
                GuidePoint(
                    "同步与追聊",
                    "在消息页同步会话（平台列表显示的时间会一并同步为消息日期）；符合条件的会话进入待追聊，并按规则执行。追聊内容默认为空，在追聊设置里填写或点选模板；话术变量可在「设置 → 话术与名单 → 话术变量」长按左侧图标拖拽排序，自定义变量可搜索。",
                )
                Text(
                    "界面操作演示 · 消息同步 / 待追聊 / 追聊规则",
                    fontSize = 11.sp,
                    color = colors.secondary,
                    modifier = Modifier.padding(start = 29.dp, top = 9.dp),
                )
                GuideDemo(
                    active = tourActive && step == 3,
                    captions = listOf("在消息页点「同步消息」", "切到「待追聊」看会话", "按追聊规则自动发送"),
                    modifier = Modifier.padding(start = 29.dp, top = 5.dp),
                    frames = listOf(
                        {
                            MockTitle("← 消息")
                            MockRow("同步消息", hot = true, trailing = "↻")
                            MockChips(listOf("全部 335", "未读 11"), selected = -1)
                            MockRow("张女士 · 测试工程师")
                        },
                        {
                            MockTitle("← 消息")
                            MockChips(listOf("全部", "未读", "待追聊", "今日已追聊"), selected = 2)
                            MockRow("张女士 · 测试工程师", hot = true, trailing = "待追聊")
                        },
                        {
                            MockTitle("← 追聊规则")
                            MockRow("延迟 24 小时 · 最多 3 次")
                            MockInput("每日时段 09:00–21:00")
                            MockButton("保存规则")
                        },
                    ),
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun GuideBubblePrompt(
    step: Int,
    total: Int,
    tip: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(colors.card)
                .border(1.dp, colors.separator, shape).padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "首次使用引导",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                )
                Text("${step + 1} / $total", fontSize = 12.sp, color = colors.secondary)
            }
            Text(
                tip,
                fontSize = 13.sp,
                color = colors.secondary,
                lineHeight = 19.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).height(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(total) { index ->
                    Box(
                        Modifier.weight(1f).height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (index <= step) colors.accentFill else colors.separator),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IosButton(
                    text = "上一步",
                    onClick = onPrev,
                    modifier = Modifier.weight(1f),
                    enabled = step > 0,
                    style = IosButtonStyle.Secondary,
                    height = 44.dp,
                )
                IosButton(
                    text = if (step == total - 1) "完成引导" else "下一步",
                    onClick = onNext,
                    modifier = Modifier.weight(1f),
                    style = IosButtonStyle.Primary,
                    height = 44.dp,
                )
            }
        }
    }
}

@Composable
private fun GuideDonePrompt(onRestart: () -> Unit) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(shape).background(colors.card).border(1.dp, colors.separator, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("引导已完成", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text("可以重新查看页面引导。", fontSize = 11.5.sp, color = colors.secondary)
        }
        IosButton(
            text = "重新引导",
            onClick = onRestart,
            style = IosButtonStyle.Primary,
            height = 44.dp,
        )
    }
}

@Composable
private fun GuideStepCard(
    active: Boolean,
    dimmed: Boolean,
    onPosition: (Int) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier.fillMaxWidth().padding(bottom = 8.dp)
            .onGloballyPositioned { coords -> onPosition(coords.positionInParent().y.toInt()) }
            .alpha(if (dimmed) 0.32f else 1f),
    ) {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(colors.card)
                .border(1.dp, if (active) colors.accentFill.copy(alpha = 0.32f) else colors.separator, shape)
                .padding(15.dp),
            content = content,
        )
    }
}

@Composable
private fun GuideStepHeader(index: String, title: String, subtitle: String) {
    val colors = Ios.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(index, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.accentText)
        Spacer(Modifier.size(9.dp))
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
    }
    Text(
        subtitle,
        fontSize = 11.sp,
        color = colors.secondary,
        lineHeight = 17.sp,
        modifier = Modifier.padding(start = 24.dp, top = 5.dp, bottom = 8.dp),
    )
}

@Composable
private fun GuidePoint(title: String, body: String) {
    val colors = Ios.colors
    Column(Modifier.padding(start = 24.dp, top = 7.dp)) {
        Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
        Text(body, fontSize = 11.sp, color = colors.secondary, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun GuidePermissionRow(
    title: String,
    desc: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, top = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
            Text(desc, fontSize = 11.sp, color = colors.secondary, lineHeight = 15.sp, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.size(8.dp))
        Box(
            Modifier.height(44.dp).widthIn(min = 84.dp).clip(shape)
                .background(if (granted) colors.green.copy(alpha = 0.12f) else colors.blue.copy(alpha = 0.13f))
                .clickable(enabled = !granted, onClick = onClick).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (granted) "已开启" else "去开启",
                fontSize = 14.sp,
                fontWeight = if (granted) FontWeight.Medium else FontWeight.SemiBold,
                color = if (granted) colors.green else colors.accentText,
            )
        }
    }
}

private fun openAppNotificationSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure { context.toast("请在系统设置中允许通知") }
}

/**
 * 界面操作演示动画（HTML 设计预览式）：手机框示意 + 页面切换滑动 +
 * 点击波纹 + 步骤说明与进度点，循环播放。纯 Compose 动画，无 WebView。
 */
@Composable
private fun GuideDemo(
    active: Boolean,
    captions: List<String>,
    frames: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
) {
    val colors = Ios.colors
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(active) {
        if (active) {
            while (true) {
                delay(2800)
                frame = (frame + 1) % frames.size
            }
        }
    }
    // 点击波纹：每帧内循环扩散两次，位置在高亮行附近（右侧）
    val ripple = rememberInfiniteTransition(label = "guide-ripple")
    val rippleProgress by ripple.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "guide-ripple-progress",
    )
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // 手机框
        Box(
            Modifier.width(230.dp).height(300.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(colors.bg)
                .border(2.dp, colors.separator, RoundedCornerShape(30.dp))
                .padding(10.dp),
        ) {
            Column(Modifier.fillMaxSize()) {
                // 刘海
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(64.dp).height(6.dp)
                        .clip(RoundedCornerShape(999.dp)).background(colors.separator),
                )
                Spacer(Modifier.height(10.dp))
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = frame,
                        transitionSpec = {
                            (slideInHorizontally(tween(420, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(420)))
                                .togetherWith(
                                    slideOutHorizontally(tween(420, easing = FastOutSlowInEasing)) { -it / 3 } + fadeOut(tween(300)),
                                )
                        },
                        label = "guide-demo-page",
                    ) { index ->
                        Column(Modifier.fillMaxSize()) { frames[index]() }
                    }
                    if (active) {
                        // 点击波纹圈
                        val sizeDp = 14 + 30 * rippleProgress
                        Box(
                            Modifier.align(Alignment.TopEnd)
                                .offset { IntOffset((-26).dp.roundToPx(), 52.dp.roundToPx()) }
                                .size(sizeDp.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .border(
                                    2.dp,
                                    colors.accentText.copy(alpha = (1f - rippleProgress) * 0.85f),
                                    androidx.compose.foundation.shape.CircleShape,
                                ),
                        )
                        Box(
                            Modifier.align(Alignment.TopEnd)
                                .offset { IntOffset((-26).dp.roundToPx(), 52.dp.roundToPx()) }
                                .size(14.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(colors.accentText.copy(alpha = 0.35f)),
                        )
                    }
                }
                // 底部 Home 指示条
                Box(
                    Modifier.align(Alignment.CenterHorizontally).width(72.dp).height(4.dp)
                        .clip(RoundedCornerShape(999.dp)).background(colors.separator),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            captions.getOrElse(frame) { "" },
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.text,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            frames.indices.forEach { index ->
                Box(
                    Modifier.height(5.dp)
                        .width(if (index == frame) 16.dp else 5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (index == frame) colors.accentFill else colors.separator),
                )
            }
        }
    }
}

@Composable
private fun MockTitle(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = Ios.colors.text,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
private fun MockRow(text: String, hot: Boolean = false, trailing: String = "") {
    val colors = Ios.colors
    val shape = RoundedCornerShape(7.dp)
    // 高亮行呼吸描边，模拟设计预览里的步骤高亮
    val pulse = rememberInfiniteTransition(label = "guide-hot")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "guide-hot-alpha",
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 5.dp)
            .then(if (hot) Modifier.scale(1f + 0.012f * pulseAlpha) else Modifier)
            .clip(shape).background(if (hot) colors.blue.copy(alpha = 0.08f) else colors.card)
            .border(
                if (hot) 1.5.dp else 1.dp,
                if (hot) colors.blue.copy(alpha = pulseAlpha) else colors.separator,
                shape,
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            fontSize = 11.sp,
            color = if (hot) colors.text else colors.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing.isNotBlank()) {
            Text(trailing, fontSize = 11.sp, color = if (hot) colors.accentText else colors.secondary)
        }
    }
}

@Composable
private fun MockInput(text: String) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(7.dp)
    Text(
        text,
        fontSize = 11.sp,
        color = colors.secondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(shape).background(colors.card)
            .border(1.dp, colors.separator, shape).padding(horizontal = 8.dp, vertical = 7.dp),
    )
}

@Composable
private fun MockButton(text: String, primary: Boolean = true) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier.padding(top = 8.dp).clip(shape)
            .background(if (primary) colors.accentFill else colors.card)
            .border(1.dp, if (primary) colors.accentFill else colors.separator, shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) Color.White else colors.secondary,
        )
    }
}

@Composable
private fun MockChips(labels: List<String>, selected: Int) {
    val colors = Ios.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val on = index == selected
            Text(
                label,
                fontSize = 11.sp,
                color = if (on) Color.White else colors.secondary,
                maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                    .background(if (on) colors.accentFill else colors.card)
                    .border(1.dp, if (on) colors.accentFill else colors.separator, RoundedCornerShape(999.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}
