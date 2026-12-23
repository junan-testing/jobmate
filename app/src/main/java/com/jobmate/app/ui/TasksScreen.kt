package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.automation.EngineStateHolder
import com.jobmate.app.core.Account
import com.jobmate.app.core.ApplicationRecord
import com.jobmate.app.core.FilterProfile
import com.jobmate.app.core.ApplyStatus
import com.jobmate.app.core.Formatters
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.LoopMath
import com.jobmate.app.core.Platform
import com.jobmate.app.core.DateRangeFilter
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.core.splitFilterTags
import com.jobmate.app.core.Task
import com.jobmate.app.core.TaskStatus
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDateFilterBar
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosProgress
import com.jobmate.app.ui.components.IosSearchField
import com.jobmate.app.ui.components.IosSegmented
import com.jobmate.app.ui.components.LargeTitle
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun TasksScreen(
    data: LoadedData,
    engine: EngineStateHolder.ViewState,
    segment: Int,
    onSegmentChange: (Int) -> Unit,
    platformFilter: Int,
    onPlatformFilterChange: (Int) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    dateFilter: Int,
    onDateFilterChange: (Int) -> Unit,
    onNewTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onOpenChat: (Long) -> Unit,
) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var pendingDelete by remember { mutableStateOf<Task?>(null) }
    var pendingSwitch by remember { mutableStateOf<Task?>(null) }
    var pendingReset by remember { mutableStateOf<Task?>(null) }
    val platformTasks = data.tasks.filter { task ->
        when (platformFilter) {
            1 -> data.account(task.accountId)?.platform == Platform.BOSS
            2 -> data.account(task.accountId)?.platform == Platform.ZHAOPIN
            else -> true
        }
    }
    val filteredTasks = platformTasks.filter { taskMatches(it, data, searchQuery) }
    val platformApplications = data.applications.filter { record ->
        when (platformFilter) {
            1 -> record.platform == Platform.BOSS
            2 -> record.platform == Platform.ZHAOPIN
            else -> true
        }
    }
    val filteredApplications = platformApplications.filter {
        applicationMatches(it, searchQuery) && DateRangeFilter.matches(it.appliedAt, dateFilter)
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LargeTitle("海投", modifier = Modifier.weight(1f))
            if (segment == 0) {
                IosIconButton(Icons.Filled.Add, "新建任务", onClick = onNewTask)
            }
        }
        IosCard(Modifier.padding(horizontal = 16.dp)) {
            Column(
                Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IosSearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = if (segment == 0) "搜索任务" else "搜索投递记录",
                )
                IosSegmented(
                    options = listOf("任务", "投递记录"),
                    selectedIndex = segment,
                    onSelect = { onSegmentChange(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
                PlatformFilterBar(selected = platformFilter, onSelect = onPlatformFilterChange)
                if (segment == 1) {
                    IosDateFilterBar(selected = dateFilter, onSelect = onDateFilterChange)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (segment == 0) {
                "共 ${filteredTasks.size} 个任务"
            } else {
                val dateLabel = DateRangeFilter.labels.getOrElse(dateFilter) { "" }
                "共 ${filteredApplications.size} 条投递记录" + if (dateFilter == DateRangeFilter.ALL) "" else " · $dateLabel"
            },
            fontSize = 12.sp,
            color = colors.secondary,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(6.dp))

        if (segment == 0) {
            if (filteredTasks.isEmpty()) {
                Column {
                    EmptyState(
                        icon = Icons.Filled.List,
                        title = when {
                            data.tasks.isEmpty() -> "还没有海投任务"
                            searchQuery.isNotBlank() -> "未找到匹配的任务"
                            else -> "当前平台下暂无任务"
                        },
                        message = when {
                            data.tasks.isEmpty() -> "创建任务后，应用会在招聘 App 中按关键词浏览职位、一键投递，并同时发送你的快捷打招呼短语。"
                            searchQuery.isNotBlank() -> "换个关键词试试，或清空搜索条件。"
                            else -> "切换到其他平台，或选择「全部平台」查看全部任务。"
                        },
                    )
                    if (data.tasks.isEmpty()) {
                        IosButton(
                            text = "新建任务",
                            onClick = onNewTask,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        val account = data.account(task.accountId)
                        TaskCard(
                            task = task,
                            account = account,
                            filterProfile = data.filterProfile(task.filterProfileId),
                            accountEnabled = account?.enabled == true,
                            canSwitchAccount = !engine.running,
                            onSwitchAccount = {
                                if (engine.running) context.toast("任务运行中，请先暂停再切换账号") else pendingSwitch = task
                            },
                            running = engine.running && engine.taskId == task.id,
                            engineBusy = engine.running,
                            onStart = {
                                if (engine.running) {
                                    context.toast("已有任务在运行")
                                } else {
                                    app.engine.startTask(task.id)
                                    context.toast("已开始：${task.name}")
                                }
                            },
                            onPause = {
                                app.engine.pauseTask(task.id)
                                context.toast("正在暂停…")
                            },
                            onReset = {
                                if (engine.running) {
                                    context.toast("任务运行中，请先暂停后再重置进度")
                                } else {
                                    pendingReset = task
                                }
                            },
                            onEdit = { onEditTask(task.id) },
                            onDelete = { pendingDelete = task },
                            onTogglePin = {
                                val pin = !task.pinned
                                scope.launch {
                                    app.store.setTaskPinned(task.id, pin)
                                    context.toast(if (pin) "已置顶：${task.name}" else "已取消置顶")
                                }
                            },
                        )
                    }
                }
            }
        } else {
            ApplicationsList(data, filteredApplications, searchQuery, dateFilter, onOpenChat)
        }
    }

    pendingSwitch?.let { task ->
        IosDialog(
            title = "切换投递平台",
            onDismiss = { pendingSwitch = null },
            onConfirm = { pendingSwitch = null },
            confirmText = "完成",
        ) {
            Text(
                "选择投递平台与账号。切换到不同平台时会自动移除原平台的筛选方案。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Platform.entries.forEach { platform ->
                    val accountsOfPlatform = data.accounts.filter { it.platform == platform && it.enabled }
                    val tint = platformTint(platform)
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(tint.copy(alpha = 0.10f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(tint))
                            Spacer(Modifier.width(6.dp))
                            Text(platform.label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = tint)
                        }
                        if (accountsOfPlatform.isEmpty()) {
                            Text("未添加启用账号", fontSize = 11.sp, color = colors.secondary)
                        } else {
                            accountsOfPlatform.forEach { acc ->
                                val selected = acc.id == task.accountId
                                Column(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) colors.card else colors.card.copy(alpha = 0.55f))
                                        .clickable {
                                            pendingSwitch = null
                                            if (acc.id != task.accountId) {
                                                val profile = task.filterProfileId.takeIf { it > 0L }?.let { data.filterProfile(it) }
                                                val dropFilter = profile != null && profile.platform != acc.platform
                                                scope.launch {
                                                    app.store.saveTask(
                                                        task.copy(
                                                            accountId = acc.id,
                                                            filterProfileId = if (dropFilter) 0L else task.filterProfileId,
                                                        ),
                                                    )
                                                    context.toast(if (dropFilter) "已切换到${acc.platform.label}，旧平台筛选方案已移除" else "已切换到 ${acc.nickname}")
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            acc.nickname,
                                            fontSize = 14.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = colors.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "当前",
                                                tint = tint,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Text(acc.loginState.label, fontSize = 11.sp, color = colors.secondary)
                                }
                            }
                        }
                    }
                }
            }
            if (data.accounts.none { it.enabled }) {
                Text("没有已启用的账号，请先在「设置 → 管理账号」里添加并启用。", fontSize = 14.sp, color = colors.secondary)
            }
        }
    }

    pendingDelete?.let { task ->
        IosDialog(
            title = "删除海投任务",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                if (engine.running && engine.taskId == task.id) {
                    context.toast("任务正在运行，请先暂停后再删除")
                } else {
                    scope.launch {
                        app.store.deleteTask(task.id)
                        pendingDelete = null
                        context.toast("已删除任务")
                    }
                }
            },
            confirmText = "删除",
            destructive = true,
        ) {
            Text("删除「${task.name}」后，已产生的投递记录与会话仍会保留。", fontSize = 14.sp, color = colors.secondary, lineHeight = 20.sp)
        }
    }

    pendingReset?.let { task ->
        IosDialog(
            title = "重置任务进度",
            onDismiss = { pendingReset = null },
            onConfirm = {
                pendingReset = null
                scope.launch {
                    app.store.resetTaskProgress(task.id)
                    context.toast("任务进度已重置为 0")
                }
            },
            confirmText = "重置",
            destructive = true,
        ) {
            Text(
                "将任务「${task.name}」的已投递、跳过、失败计数清零，状态恢复为未开始。历史投递记录、会话和已投递公司名单不会被删除。",
                fontSize = 14.sp, color = colors.secondary, lineHeight = 20.sp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    task: Task,
    account: Account?,
    filterProfile: FilterProfile?,
    accountEnabled: Boolean,
    canSwitchAccount: Boolean,
    onSwitchAccount: () -> Unit,
    running: Boolean,
    engineBusy: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
) {
    val colors = Ios.colors
    val finished = task.maxTotal > 0 && task.executed >= task.maxTotal
    val statusLabel = when {
        running -> "运行中"
        finished -> "已完成"
        task.executed > 0 -> "未完成"
        else -> "未开始"
    }
    val statusColor = when {
        running -> colors.blue
        finished -> colors.green
        task.executed > 0 -> colors.orange
        else -> colors.secondary
    }
    var configExpanded by rememberSaveable(task.id) { mutableStateOf(false) }
    var actionsExpanded by rememberSaveable(task.id) { mutableStateOf(false) }
    IosCard(Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    task.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (task.pinned) {
                    IosPill("置顶", colors.blue)
                    Spacer(Modifier.width(6.dp))
                }
                IosPill(statusLabel, statusColor)
            }
            Spacer(Modifier.height(8.dp))
            if (account != null) {
                val tint = platformTint(account.platform)
                Row(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(tint.copy(alpha = 0.12f))
                        .clickable(enabled = canSwitchAccount, onClick = onSwitchAccount)
                        .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        "${account.platform.label} · ${account.nickname}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "切换投递平台",
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                Text("账号已删除", fontSize = 13.sp, color = colors.red)
            }
            val keywordList = LoopMath.parseLines(task.keywords)
            val filterChips = taskFilterChips(filterProfile)
            if (keywordList.isNotEmpty() || filterChips.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                val configTitle = when {
                    keywordList.isNotEmpty() && filterChips.isNotEmpty() -> "关键词与筛选"
                    keywordList.isNotEmpty() -> "关键词"
                    else -> "筛选条件"
                }
                val configSummary = listOfNotNull(
                    if (keywordList.isNotEmpty()) "${keywordList.size} 项关键词" else null,
                    if (filterChips.isNotEmpty()) "${filterChips.size} 项筛选" else null,
                ).joinToString(" · ")
                Row(
                    Modifier.fillMaxWidth().height(44.dp).clickable { configExpanded = !configExpanded },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        configTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (configExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (configExpanded) "收起关键词与筛选" else "展开关键词与筛选",
                        tint = colors.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (!configExpanded) {
                    Text(
                        configSummary,
                        fontSize = 11.sp,
                        color = colors.secondary,
                        modifier = Modifier.padding(bottom = 9.dp),
                    )
                } else {
                    if (keywordList.isNotEmpty()) {
                        TaskConfigSideGroup(
                            label = "关键词",
                            count = keywordList.size,
                            chips = keywordList,
                            tint = colors.blue,
                            keywordStyle = true,
                        )
                    }
                    if (keywordList.isNotEmpty() && filterChips.isNotEmpty()) {
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                    }
                    if (filterChips.isNotEmpty()) {
                        TaskConfigSideGroup(
                            label = "筛选条件",
                            count = filterChips.size,
                            chips = filterChips,
                            tint = colors.tertiary,
                            keywordStyle = false,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IosProgress(
                    if (task.maxTotal > 0) task.executed.toFloat() / task.maxTotal else 0f,
                    Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${task.executed}/${task.maxTotal}",
                    fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.text,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                TaskRuleMetricA("每日上限", "${task.dailyCap} 个", colors.blue, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(34.dp).background(colors.separator))
                TaskRuleMetricA(
                    "投递间隔",
                    "${task.intervalMinMs / 1000}–${task.intervalMaxMs / 1000} 秒",
                    colors.green,
                    Modifier.weight(1.25f).padding(horizontal = 10.dp),
                )
                Box(Modifier.width(1.dp).height(34.dp).background(colors.separator))
                TaskRuleMetricA(
                    "跳过 / 失败",
                    "${task.skipped} / ${task.failed}",
                    colors.orange,
                    Modifier.weight(1.05f).padding(start = 10.dp),
                )
            }
            if (task.lastRunAt > 0) {
                Row(
                    Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("上次运行", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.secondary)
                    Spacer(Modifier.width(6.dp))
                    Text(Formatters.dateTime(task.lastRunAt), fontSize = 10.sp, color = colors.tertiary)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (running) {
                    IosButton("暂停", onPause, Modifier.weight(1f), style = IosButtonStyle.Secondary, height = 36.dp)
                } else {
                    IosButton(
                        text = "开始",
                        onClick = onStart,
                        modifier = Modifier.weight(1f),
                        enabled = !engineBusy && accountEnabled,
                        height = 36.dp,
                    )
                }
                IosButton("编辑", onEdit, Modifier.weight(1f), style = IosButtonStyle.Secondary, height = 36.dp)
                IosIconButton(
                    icon = if (actionsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (actionsExpanded) "收起更多操作" else "更多操作",
                    onClick = { actionsExpanded = !actionsExpanded },
                    tint = colors.secondary,
                    size = 36.dp,
                )
            }
            if (actionsExpanded) {
                Spacer(Modifier.height(8.dp))
                val menuShape = RoundedCornerShape(12.dp)
                Column(
                    Modifier.fillMaxWidth().clip(menuShape)
                        .border(1.dp, colors.separator, menuShape),
                ) {
                    Text(
                        "备注：置顶新任务时，原置顶任务会自动取消置顶。",
                        fontSize = 10.sp,
                        color = colors.tertiary,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                    TaskMenuRow(
                        icon = Icons.Filled.Place,
                        label = if (task.pinned) "取消置顶" else "置顶任务",
                        description = "同时仅支持置顶 1 个任务",
                        tint = if (task.pinned) colors.blue else colors.text,
                        onClick = {
                            actionsExpanded = false
                            onTogglePin()
                        },
                    )
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                    TaskMenuRow(
                        icon = Icons.Filled.Refresh,
                        label = "重置进度",
                        description = "仅清零任务计数",
                        onClick = {
                            actionsExpanded = false
                            onReset()
                        },
                    )
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
                    TaskMenuRow(
                        icon = Icons.Filled.Delete,
                        label = "删除任务",
                        description = "删除任务，但保留投递记录",
                        tint = colors.red,
                        onClick = {
                            actionsExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskConfigSideGroup(
    label: String,
    count: Int,
    chips: List<String>,
    tint: Color,
    keywordStyle: Boolean,
) {
    val colors = Ios.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Row(Modifier.width(64.dp)) {
            Box(
                Modifier.width(3.dp).height(34.dp).clip(RoundedCornerShape(1.5.dp))
                    .background(tint),
            )
            Spacer(Modifier.width(5.dp))
            Column {
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text("$count 项", fontSize = 10.sp, color = colors.tertiary, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            chips.forEach { chip ->
                val shape = RoundedCornerShape(7.dp)
                Box(
                    Modifier.clip(shape).background(colors.card)
                        .border(
                            1.dp,
                            if (keywordStyle) colors.blue.copy(alpha = 0.55f) else colors.separator,
                            shape,
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        chip,
                        fontSize = 11.sp,
                        color = if (keywordStyle) colors.blue else colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskMenuRow(
    icon: ImageVector,
    label: String,
    description: String? = null,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    val itemTint = tint ?: colors.text
    Row(
        Modifier.fillMaxWidth().height(44.dp).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = itemTint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = itemTint, maxLines = 1)
        if (description != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                description,
                fontSize = 9.5.sp,
                color = if (itemTint == colors.red) colors.red.copy(alpha = 0.72f) else colors.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TaskRuleMetricA(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = Ios.colors
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(6.dp).clip(CircleShape).background(tint),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            value, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            color = colors.secondary, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ApplicationsList(
    data: LoadedData,
    applications: List<ApplicationRecord>,
    searchQuery: String,
    dateFilter: Int,
    onOpenChat: (Long) -> Unit,
) {
    val colors = Ios.colors
    if (applications.isEmpty()) {
        EmptyState(
            icon = Icons.Filled.List,
            title = when {
                data.applications.isEmpty() -> "还没有投递记录"
                searchQuery.isNotBlank() -> "未找到匹配的投递记录"
                dateFilter != DateRangeFilter.ALL -> "当前日期范围内暂无投递记录"
                else -> "当前平台下暂无投递记录"
            },
            message = when {
                data.applications.isEmpty() -> "成功投递的职位会记录在这里，并显示当前状态（已投递 / 已回复 / 约面试 / 不合适）。"
                searchQuery.isNotBlank() -> "换个关键词试试，或清空搜索条件。"
                dateFilter != DateRangeFilter.ALL -> "试试切换到「不限」或选择其他日期范围。"
                else -> "切换到其他平台，或选择「全部平台」查看全部投递记录。"
            },
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(applications, key = { it.id }) { record ->
            ApplicationCard(record) {
                if (record.conversationId > 0) onOpenChat(record.conversationId)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApplicationCard(record: ApplicationRecord, onClick: () -> Unit) {
    val colors = Ios.colors
    val tint = platformTint(record.platform)
    val statusColor = when (record.status) {
        ApplyStatus.APPLIED -> colors.blue
        ApplyStatus.REPLIED -> colors.green
        ApplyStatus.INTERVIEW -> colors.orange
        ApplyStatus.REJECTED -> colors.red
        ApplyStatus.CLOSED -> colors.secondary
    }
    IosCard(
        modifier = Modifier.padding(horizontal = 16.dp).then(
            if (record.conversationId > 0) Modifier.clickable { onClick() } else Modifier,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(tint.copy(alpha = 0.13f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(tint))
                    Spacer(Modifier.width(5.dp))
                    Text(record.platform.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = tint)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    Formatters.dateTime(record.appliedAt),
                    fontSize = 11.sp, color = colors.secondary, maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                IosPill(record.status.label, statusColor)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        sanitizeJobText(record.jobTitle),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (record.company.isNotBlank()) {
                        Text(
                            sanitizeJobText(record.company),
                            fontSize = 13.sp, color = colors.secondary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    val meta = listOf(
                        sanitizeJobText(record.salary).takeIf { it.isNotBlank() }?.let { "薪资 $it" }.orEmpty(),
                        sanitizeJobText(record.city).takeIf { it.isNotBlank() }?.let { "城市 $it" }.orEmpty(),
                    ).filter { it.isNotBlank() }
                    if (meta.isNotEmpty()) {
                        Text(
                            meta.joinToString(" · "),
                            fontSize = 12.sp, color = colors.secondary, maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
                if (record.conversationId > 0) {
                    Icon(
                        Icons.Filled.KeyboardArrowRight,
                        contentDescription = "查看会话",
                        tint = colors.tertiary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IosPill(
                    if (record.greetingSent) "已发打招呼" else "未发打招呼",
                    if (record.greetingSent) colors.green else colors.orange,
                )
                if (record.note.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(record.note, fontSize = 12.sp, color = colors.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PlatformFilterBar(selected: Int, onSelect: (Int) -> Unit) {
    val colors = Ios.colors
    val options = listOf<Triple<Platform?, String, Color>>(
        Triple(null, "全部平台", colors.blue),
        Triple(Platform.BOSS, "BOSS直聘", Color(0xFF129E96)),
        Triple(Platform.ZHAOPIN, "智联招聘", Color(0xFF2B7BFF)),
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, (platform, label, tint) ->
            val isSelected = index == selected
            Row(
                Modifier.clip(RoundedCornerShape(999.dp))
                    .background(if (isSelected) tint.copy(alpha = 0.14f) else colors.fill)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (platform != null) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    label, fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) tint else colors.secondary,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun fuzzyMatches(haystack: String, query: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val hay = haystack.lowercase().replace(Regex("\\s+"), " ")
    val compact = hay.replace(" ", "")
    return tokens.all { it in hay || it.replace(" ", "") in compact }
}

private fun taskMatches(task: Task, data: LoadedData, query: String): Boolean {
    if (query.isBlank()) return true
    val account = data.account(task.accountId)
    val profile = data.filterProfile(task.filterProfileId)
    val haystack = listOf(
        task.name, task.keywords, task.greeting, task.excludeCompanies, task.excludeKeywords,
        account?.nickname.orEmpty(), account?.platform?.label.orEmpty(),
        profile?.name.orEmpty(), profile?.summary().orEmpty(),
    ).joinToString(" ")
    return fuzzyMatches(haystack, query)
}

private fun applicationMatches(record: ApplicationRecord, query: String): Boolean {
    if (query.isBlank()) return true
    val haystack = listOf(
        record.jobTitle, record.company, record.salary, record.city,
        record.status.label, record.platform.label, record.note,
    ).joinToString(" ")
    return fuzzyMatches(haystack, query)
}

private fun taskFilterChips(p: FilterProfile?): List<String> {
    if (p == null) return emptyList()
    val out = ArrayList<String>()
    fun add(label: String, value: String) {
        if (value.isNotBlank() && value != "不限") out.add(if (label.isBlank()) value else "$label $value")
    }
    add("城市", p.city)
    add("薪资", p.salaryLabel.ifBlank { p.salaryText() })
    add("学历", p.education)
    add("经验", p.experience)
    add("规模", p.companySize)
    add("性质", p.companyNature)
    add("融资", p.financing)
    add("行业", p.industry)
    add("类型", p.jobType)
    add("发布", p.publishDate)
    add("热门", p.hotFilter)
    add("活跃", p.activeStatus)
    splitFilterTags(p.extra).forEach { out.add("福利 $it") }
    splitFilterTags(p.extraTags).forEach { out.add("标签 $it") }
    return out.distinct()
}

private fun platformTint(platform: Platform): Color = when (platform) {
    Platform.BOSS -> Color(0xFF129E96)
    Platform.ZHAOPIN -> Color(0xFF2B7BFF)
}

@Composable
private fun TaskMetric(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    val colors = Ios.colors
    Column(modifier) {
        Text(label, fontSize = 11.sp, color = colors.secondary, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = valueColor, maxLines = 1)
    }
}
