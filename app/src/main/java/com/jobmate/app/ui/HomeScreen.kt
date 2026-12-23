package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.automation.AutomationEngine
import com.jobmate.app.automation.EngineStateHolder
import com.jobmate.app.core.ApplyStatus
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.core.Formatters
import com.jobmate.app.core.LoadedData
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosProgress
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosStat
import com.jobmate.app.ui.components.LargeTitle
import com.jobmate.app.ui.components.SectionHeader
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

    Column(
        Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        LargeTitle("首页")
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (!accessibilityOn || !notifListenerOn) {
                IosCard {
                    IosRow(
                        icon = Icons.Filled.Warning,
                        iconTint = colors.orange,
                        title = "开启自动化权限",
                        subtitle = buildString {
                            if (!accessibilityOn) append("无障碍（自动投递与发送）未开启")
                            if (!notifListenerOn) {
                                if (isNotEmpty()) append("，")
                                append("通知监听（收取消息）未开启")
                            }
                        },
                        showChevron = true,
                        onClick = onOpenPermissions,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosStat(
                    "今日投递", data.todayApplied.toString(), colors.blue, Modifier.weight(1f),
                    onClick = onOpenTodayApplied,
                )
                IosStat(
                    "今日追聊", data.todayFollowUps.toString(), colors.green, Modifier.weight(1f),
                    onClick = { onOpenMessagesFilter(3) },
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IosStat(
                    "待追聊", data.pendingFollowUpCount.toString(), colors.orange, Modifier.weight(1f),
                    onClick = { onOpenMessagesFilter(2) },
                )
                IosStat(
                    "未读消息", data.unreadTotal.toString(), colors.red, Modifier.weight(1f),
                    onClick = { onOpenMessagesFilter(1) },
                )
            }

            if (engine.running) {
                SectionHeader("正在执行")
                IosCard {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(engine.label, fontSize = 17.sp, color = colors.text)
                            IosPill("运行中", colors.blue)
                        }
                        Spacer(Modifier.height(8.dp))
                        if (runningTask != null && runningTask.maxTotal > 0) {
                            IosProgress(runningTask.executed.toFloat() / runningTask.maxTotal.toFloat())
                            Spacer(Modifier.height(8.dp))
                        }
                        Text(engine.step.ifBlank { "准备中" }, fontSize = 13.sp, color = colors.secondary)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            val runningNow = engine.running
            IosButton(
                text = when {
                    runningNow -> "暂停投递"
                    quickTask != null -> "开始找工作"
                    else -> "新建找工作计划"
                },
                onClick = {
                    when {
                        runningNow -> {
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
                style = if (runningNow) IosButtonStyle.Secondary else IosButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!runningNow && quickTask != null) {
                Text(
                    "默认运行列表第一个任务",
                    fontSize = 11.sp, color = colors.secondary,
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                )
            }
            SectionHeader("消息与追聊")
            IosCard {
                IosRow(
                    icon = Icons.Filled.Send,
                    title = "立即追聊",
                    subtitle = if (data.pendingFollowUpCount > 0) "对 ${data.pendingFollowUpCount} 位已读未回的招聘者再发一条消息" else "现在没有需要追聊的会话",
                    onClick = {
                        if (data.pendingFollowUpCount <= 0) {
                            context.toast("现在没有需要追聊的会话")
                        } else {
                            app.engine.runFollowUps(manual = true)
                            context.toast("追聊已开始，完成后会通知你")
                        }
                    },
                )
                IosDivider(inset = 46.dp)
                IosRow(
                    icon = Icons.Filled.Refresh,
                    title = "同步消息",
                    subtitle = "从招聘 App 拉取最新会话和未读数",
                    onClick = {
                        scope.launch { context.toast(app.engine.syncConversations()) }
                    },
                )
            }

            SectionHeader("最近投递")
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
                IosCard {
                    data.applications.take(5).forEachIndexed { index, record ->
                        if (index > 0) IosDivider()
                        IosRow(
                            title = sanitizeJobText(record.jobTitle),
                            subtitle = listOf(sanitizeJobText(record.company), sanitizeJobText(record.salary))
                                .filter { it.isNotBlank() }.joinToString(" "),
                            trailingText = record.status.label,
                            onClick = {
                                if (record.conversationId > 0) onOpenChat(record.conversationId) else onOpenTasks()
                            },
                        )
                    }
                }
            }

            if (data.accounts.isEmpty()) {
                SectionHeader("账号")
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
