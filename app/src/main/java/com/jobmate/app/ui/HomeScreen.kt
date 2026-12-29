package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import com.jobmate.app.automation.EngineStateHolder
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.AppIcon
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosProgress
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.PermissionBanner
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    data: LoadedData,
    engine: EngineStateHolder.ViewState,
    accessibilityOn: Boolean,
    notifListenerOn: Boolean,
    onOpenChat: (Long) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenTodayApplied: () -> Unit,
    onOpenMessagesFilter: (Int) -> Unit,
    onNewTask: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    val quickTask = data.tasks.firstOrNull()
    val runningTask = data.tasks.firstOrNull { it.id == engine.taskId }
    val running = engine.running
    val permissionTitle = when {
        !accessibilityOn && !notifListenerOn -> "自动化权限未开启"
        !accessibilityOn -> "自动操作权限未开启"
        else -> "消息读取权限未开启"
    }
    val permissionMessage = when {
        !accessibilityOn && !notifListenerOn -> "开启后可自动投递、同步消息和自动追聊"
        !accessibilityOn -> "开启无障碍服务后可自动投递和发送消息"
        else -> "开启通知使用权后可同步新消息"
    }

    Column(
        Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().verticalScroll(rememberScrollState()),
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text("首页", fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Spacer(Modifier.height(14.dp))
            }

            if (!accessibilityOn || !notifListenerOn) {
                PermissionBanner(
                    title = permissionTitle,
                    message = permissionMessage,
                    onClick = onOpenPermissions,
                )
                Spacer(Modifier.height(12.dp))
            }

            if (data.accounts.isEmpty()) {
                IosCard {
                    IosRow(
                        title = "添加招聘平台账号",
                        subtitle = "添加 BOSS直聘 / 智联招聘 账号后可开始投递",
                        showChevron = true,
                        onClick = onOpenAccounts,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            HeroTodayCard(
                applied = data.todayApplied,
                todayFollowUps = data.todayFollowUps,
                pendingFollowUp = data.pendingFollowUpCount,
                unread = data.unreadTotal,
                onOpenTodayApplied = onOpenTodayApplied,
                onOpenMessagesFilter = onOpenMessagesFilter,
            )

            if (running) {
                Spacer(Modifier.height(12.dp))
                RunningTaskCard(
                    label = engine.label,
                    taskName = runningTask?.name,
                    step = engine.step,
                    fraction = if (runningTask != null && runningTask.deliveryCap > 0) {
                        runningTask.executed.toFloat() / runningTask.deliveryCap.toFloat()
                    } else 0f,
                )
            }

            Spacer(Modifier.height(12.dp))
            val ctaShape = RoundedCornerShape(16.dp)
            val ctaBg = if (running) colors.card else colors.accentFill
            val ctaFg = if (running) colors.text else Color.White
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(ctaShape).background(ctaBg)
                    .then(if (running) Modifier.border(1.dp, colors.separator, ctaShape) else Modifier)
                    .clickable {
                        when {
                            running -> {
                                app.engine.pauseTask(engine.taskId)
                                context.toast("正在暂停…")
                            }
                            quickTask == null -> onNewTask()
                            else -> {
                                app.engine.startTask(quickTask.id)
                                context.toast("开始找工作：${quickTask.name}")
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                AppIcon(
                    res = if (running) R.drawable.ic_ix_pause else R.drawable.ic_ix_play,
                    tint = ctaFg,
                    size = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (running) "暂停投递" else if (quickTask == null) "新建海投任务" else "开始找工作",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ctaFg,
                )
            }
            val ctaCaption = when {
                running -> "正在处理：${runningTask?.name ?: engine.label}"
                quickTask != null -> "默认运行：任务列表中第一个任务"
                else -> "还没有海投任务"
            }
            Text(
                ctaCaption,
                fontSize = 12.sp,
                color = colors.secondary,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )

            HomeSectionLabel("快捷操作")
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionCircle(
                    iconRes = R.drawable.ic_ix_followup,
                    label = "立即追聊",
                    badge = data.pendingFollowUpCount,
                    modifier = Modifier.weight(1f),
                ) {
                    if (data.pendingFollowUpCount <= 0) {
                        context.toast("现在没有需要追聊的会话")
                    } else {
                        app.engine.runFollowUps(manual = true)
                        context.toast("追聊已开始，完成后会通知你")
                    }
                }
                QuickActionCircle(
                    iconRes = R.drawable.ic_ix_sync,
                    label = "同步消息",
                    modifier = Modifier.weight(1f),
                ) {
                    scope.launch { context.toast(app.engine.syncConversations()) }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "最近投递",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.secondary,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.heightIn(min = 44.dp).clickable(onClick = onOpenTodayApplied)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("查看全部", fontSize = 13.sp, color = colors.accentText)
                }
            }
            if (data.applications.isEmpty()) {
                IosCard {
                    EmptyState(
                        icon = Icons.Filled.List,
                        title = "还没有投递记录",
                        message = "创建海投任务后，成功投递的职位会显示在这里，并自动进入追聊队列。",
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                val shape = RoundedCornerShape(20.dp)
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(colors.card)
                        .border(1.dp, colors.separator, shape),
                ) {
                    data.applications.take(5).forEachIndexed { index, record ->
                        if (index > 0) IosDivider(inset = 14.dp)
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                if (record.conversationId > 0) onOpenChat(record.conversationId) else onOpenTasks()
                            }.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    sanitizeJobText(record.jobTitle),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    listOf(sanitizeJobText(record.company), sanitizeJobText(record.salary))
                                        .filter { it.isNotBlank() }.joinToString(" "),
                                    fontSize = 12.sp,
                                    color = colors.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                            }
                            Box(
                                Modifier.clip(RoundedCornerShape(999.dp)).background(colors.bg)
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Text(record.status.label, fontSize = 12.sp, color = colors.secondary)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("›", fontSize = 18.sp, color = colors.secondary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun HomeSectionLabel(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Ios.colors.secondary,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 7.dp),
    )
}

@Composable
private fun HeroTodayCard(
    applied: Int,
    todayFollowUps: Int,
    pendingFollowUp: Int,
    unread: Int,
    onOpenTodayApplied: () -> Unit,
    onOpenMessagesFilter: (Int) -> Unit,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(24.dp)
    val lightSurface = colors.bg.luminance() > 0.5f
    val appliedColor = colors.accentText
    val todayFollowColor = if (lightSurface) lerp(colors.green, Color.Black, 0.35f) else colors.green
    val pendingFollowColor = if (lightSurface) lerp(colors.orange, Color.Black, 0.30f) else colors.orange
    val unreadColor = colors.red
    Column(
        Modifier.fillMaxWidth().clip(shape).background(colors.card)
            .border(1.dp, colors.separator, shape),
    ) {
        Column(
            Modifier.fillMaxWidth().clickable(onClick = onOpenTodayApplied)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("今日投递", fontSize = 11.sp, color = colors.secondary)
                Spacer(Modifier.weight(1f))
                Text("›", fontSize = 18.sp, color = colors.secondary)
            }
            Text(
                applied.toString(),
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                color = appliedColor,
                lineHeight = 48.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text("查看今日投递记录", fontSize = 11.sp, color = colors.secondary, modifier = Modifier.padding(top = 6.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            HeroMetric("今日追聊", todayFollowUps, valueColor = todayFollowColor, modifier = Modifier.weight(1f)) { onOpenMessagesFilter(3) }
            HeroMetric("待追聊", pendingFollowUp, valueColor = pendingFollowColor, modifier = Modifier.weight(1f)) { onOpenMessagesFilter(2) }
            HeroMetric("未读消息", unread, valueColor = unreadColor, modifier = Modifier.weight(1f)) { onOpenMessagesFilter(1) }
        }
    }
}

@Composable
private fun HeroMetric(
    label: String,
    value: Int,
    valueColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(label, fontSize = 11.sp, color = colors.secondary, maxLines = 1)
        Text(
            value.toString(),
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun RunningTaskCard(
    label: String,
    taskName: String?,
    step: String,
    fraction: Float,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(colors.card)
            .border(1.dp, colors.blue, shape).padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(colors.blue))
            Spacer(Modifier.width(6.dp))
            Text("正在执行", fontSize = 11.sp, color = colors.secondary)
            Spacer(Modifier.weight(1f))
            Text(if (!taskName.isNullOrBlank()) "海投任务" else label, fontSize = 11.sp, color = colors.secondary)
        }
        if (!taskName.isNullOrBlank()) {
            Text(
                taskName,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (fraction > 0f) {
            Spacer(Modifier.height(10.dp))
            IosProgress(fraction)
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(step.ifBlank { "准备中" }, fontSize = 11.sp, color = colors.secondary, modifier = Modifier.weight(1f))
            if (fraction > 0f) {
                Text(
                    "${(fraction * 100).toInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
            }
        }
    }
}

@Composable
private fun QuickActionCircle(
    iconRes: Int,
    label: String,
    badge: Int = 0,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.heightIn(min = 56.dp).clip(shape).background(colors.card)
            .border(1.dp, colors.separator, shape).clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(res = iconRes, tint = colors.accentText, size = 20.dp)
        }
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, color = colors.text, modifier = Modifier.weight(1f))
        if (badge > 0) {
            Box(
                Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentFill)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    if (badge > 99) "99+" else badge.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
    }
}
