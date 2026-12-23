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
import com.jobmate.app.ui.components.IconPark
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosProgress
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val dateLabel = remember { SimpleDateFormat("M月d日 · EEE", Locale.CHINA).format(Date()) }
    val permissionText = when {
        !accessibilityOn && !notifListenerOn -> "自动操作与消息读取权限未开启"
        !accessibilityOn -> "自动操作权限未开启"
        else -> "消息读取权限未开启"
    }

    Column(
        Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().verticalScroll(rememberScrollState()),
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(16.dp))
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text(dateLabel, fontSize = 11.sp, color = colors.secondary)
                Spacer(Modifier.height(3.dp))
                Text("首页", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = colors.text)
                Spacer(Modifier.height(14.dp))
            }

            if (!accessibilityOn || !notifListenerOn) {
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(colors.card)
                        .border(1.dp, colors.separator, shape).clickable(onClick = onOpenPermissions),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(3.dp).height(44.dp).background(colors.orange))
                    Text(
                        "$permissionText，自动投递和消息同步暂不可用",
                        fontSize = 11.5.sp,
                        color = colors.secondary,
                        lineHeight = 16.sp,
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                    Text(
                        "去开启",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.blue,
                        modifier = Modifier.padding(end = 12.dp),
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
                    fraction = if (runningTask != null && runningTask.maxTotal > 0) {
                        runningTask.executed.toFloat() / runningTask.maxTotal.toFloat()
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
                IconPark(
                    res = if (running) R.drawable.ic_ip_pause_one else R.drawable.ic_ip_play,
                    tint = ctaFg,
                    size = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (running) "暂停投递" else "开始找工作",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ctaFg,
                )
            }
            val ctaCaption = when {
                running -> "正在处理：${runningTask?.name ?: engine.label}"
                quickTask != null -> "默认运行：${quickTask.name}"
                else -> "还没有海投任务"
            }
            Text(
                ctaCaption,
                fontSize = 11.sp,
                color = colors.tertiary,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )

            HomeSectionLabel("快捷操作")
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                QuickActionCircle(
                    iconRes = R.drawable.ic_ip_message_one,
                    label = "立即追聊",
                    badge = data.pendingFollowUpCount,
                ) {
                    if (data.pendingFollowUpCount <= 0) {
                        context.toast("现在没有需要追聊的会话")
                    } else {
                        app.engine.runFollowUps(manual = true)
                        context.toast("追聊已开始，完成后会通知你")
                    }
                }
                QuickActionCircle(
                    iconRes = R.drawable.ic_ip_refresh_one,
                    label = "同步消息",
                ) {
                    scope.launch { context.toast(app.engine.syncConversations()) }
                }
            }

            HomeSectionLabel("最近投递")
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
                                    fontSize = 11.sp,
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
                                Text(record.status.label, fontSize = 10.sp, color = colors.secondary)
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("›", fontSize = 18.sp, color = colors.tertiary)
                        }
                    }
                }
            }

            if (data.accounts.isEmpty()) {
                HomeSectionLabel("账号")
                IosCard {
                    IosRow(
                        title = "添加招聘平台账号",
                        subtitle = "添加 BOSS直聘 / 智联招聘 账号后可开始投递",
                        showChevron = true,
                        onClick = onOpenAccounts,
                    )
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
        fontSize = 12.sp,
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
                Text("›", fontSize = 18.sp, color = colors.tertiary)
            }
            Text(
                applied.toString(),
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
                lineHeight = 48.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text("查看今日投递记录", fontSize = 11.sp, color = colors.tertiary, modifier = Modifier.padding(top = 6.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.separator))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
            HeroMetric("今日追聊", todayFollowUps, Modifier.weight(1f)) { onOpenMessagesFilter(3) }
            HeroMetric("待追聊", pendingFollowUp, Modifier.weight(1f)) { onOpenMessagesFilter(2) }
            HeroMetric("未读消息", unread, Modifier.weight(1f)) { onOpenMessagesFilter(1) }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = Ios.colors
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(label, fontSize = 10.sp, color = colors.secondary, maxLines = 1)
        Text(
            value.toString(),
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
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
            Text("正在执行", fontSize = 10.sp, color = colors.secondary)
            Spacer(Modifier.weight(1f))
            Text(if (!taskName.isNullOrBlank()) "海投任务" else label, fontSize = 10.sp, color = colors.tertiary)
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
            Text(step.ifBlank { "准备中" }, fontSize = 10.5.sp, color = colors.secondary, modifier = Modifier.weight(1f))
            if (fraction > 0f) {
                Text(
                    "${(fraction * 100).toInt()}%",
                    fontSize = 10.5.sp,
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
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    Column(
        Modifier.width(72.dp).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(colors.card)
                    .border(1.dp, colors.separator, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconPark(res = iconRes, tint = colors.blue, size = 22.dp)
            }
            if (badge > 0) {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(colors.blue)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                ) {
                    Text(
                        if (badge > 99) "99+" else badge.toString(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 11.sp, color = colors.secondary)
    }
}
