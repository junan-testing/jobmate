package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.Conversation
import com.jobmate.app.core.DateRangeFilter
import com.jobmate.app.core.FollowUpPolicy
import com.jobmate.app.core.FollowUpRule
import com.jobmate.app.core.Formatters
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Platform
import com.jobmate.app.core.ReplyState
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosAvatar
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDateFilterBar
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.PermissionBanner
import com.jobmate.app.ui.components.IosSearchField
import com.jobmate.app.ui.components.IosSegmented
import com.jobmate.app.ui.components.LargeTitle
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun MessagesScreen(
    data: LoadedData,
    accessibilityOn: Boolean,
    filter: Int,
    onFilterChange: (Int) -> Unit,
    platformFilter: Int,
    onPlatformFilterChange: (Int) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    dateFilter: Int,
    onDateFilterChange: (Int) -> Unit,
    onOpenChat: (Long) -> Unit,
    onOpenPermissions: () -> Unit,
) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var syncing by remember { mutableStateOf(false) }
    var advancedFilters by rememberSaveable { mutableStateOf(false) }
    val now = System.currentTimeMillis()
    val todayKey = FollowUpPolicy.dayKey(now)

    val conversations = data.conversations.filter { !it.archived }
    // 平台子筛选：0=全部平台，1=BOSS直聘，2=智联招聘
    val platformConversations = when (platformFilter) {
        1 -> conversations.filter { it.platform == Platform.BOSS }
        2 -> conversations.filter { it.platform == Platform.ZHAOPIN }
        else -> conversations
    }
    val searchedConversations = if (searchQuery.isBlank()) {
        platformConversations
    } else {
        platformConversations.filter { conversationMatches(it, searchQuery, data.account(it.accountId)?.nickname.orEmpty()) }
    }
    // 今日已追聊本身就是当天范围，不叠加日期筛选；待追聊不提供「近30天」选项
    val effectiveDateFilter = when {
        filter == 3 -> DateRangeFilter.ALL
        filter == 2 && dateFilter == DateRangeFilter.LAST_30_DAYS -> DateRangeFilter.ALL
        else -> dateFilter
    }
    val datedConversations = searchedConversations.filter { conv ->
        val activityAt = maxOf(conv.lastMessageAt, conv.lastFollowAt)
        DateRangeFilter.matches(activityAt, effectiveDateFilter, now)
    }
    val filtered = when (filter) {
        1 -> datedConversations.filter { it.unread > 0 }
        2 -> datedConversations.filter { FollowUpPolicy.decide(it, data.rules[it.accountId], now).eligible }
        3 -> datedConversations.filter { it.followedOn == todayKey }
        4 -> datedConversations.filter { it.replyState == ReplyState.REPLIED }
        else -> datedConversations
    }
    val filterLabels = listOf("全部", "未读", "待追聊", "今日已追聊", "已回复")
    val filterCounts = listOf(
        datedConversations.size,
        datedConversations.count { it.unread > 0 },
        datedConversations.count { FollowUpPolicy.decide(it, data.rules[it.accountId], now).eligible },
        datedConversations.count { it.followedOn == todayKey },
        datedConversations.count { it.replyState == ReplyState.REPLIED },
    )

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(end = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            LargeTitle("消息", modifier = Modifier.weight(1f))
            IosIconButton(
                icon = Icons.Filled.Refresh,
                contentDescription = "同步消息",
                enabled = !syncing,
                onClick = {
                    if (!syncing) {
                        syncing = true
                        scope.launch {
                            val result = app.engine.syncConversations()
                            syncing = false
                            context.toast(result)
                        }
                    }
                },
            )
        }
        IosCard(Modifier.padding(horizontal = 16.dp)) {
            Column(
                Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IosSearchField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = "搜索联系人或公司",
                )
                MessageFilterBar(
                    labels = filterLabels,
                    counts = filterCounts,
                    selectedIndex = filter,
                    onSelect = { onFilterChange(it) },
                )
                val platformLabel = listOf("全部平台", "BOSS直聘", "智联招聘").getOrElse(platformFilter) { "全部平台" }
                val summary = buildString {
                    append(platformLabel)
                    if (filter != 3) {
                        append(" · ")
                        append(DateRangeFilter.labels.getOrElse(effectiveDateFilter) { "不限" })
                    }
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(summary, fontSize = 13.sp, color = colors.secondary, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
                            .clickable { advancedFilters = !advancedFilters }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (advancedFilters) "收起筛选" else "筛选",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                        )
                    }
                }
                if (advancedFilters) {
                    PlatformFilterBar(
                        selected = platformFilter,
                        onSelect = { onPlatformFilterChange(it) },
                    )
                    if (filter != 3) {
                        val dateOptions = if (filter == 2) {
                            DateRangeFilter.labels.dropLast(1)
                        } else {
                            DateRangeFilter.labels
                        }
                        IosDateFilterBar(
                            selected = effectiveDateFilter,
                            onSelect = onDateFilterChange,
                            options = dateOptions,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!accessibilityOn) {
            PermissionBanner(
                title = "自动操作权限未开启",
                message = "开启无障碍服务后可同步消息、发送消息和自动追聊",
                onClick = onOpenPermissions,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(6.dp))
        }

        if (filtered.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Email,
                title = when {
                    conversations.isEmpty() -> "还没有会话"
                    searchQuery.isNotBlank() -> "未找到匹配的会话"
                    effectiveDateFilter != DateRangeFilter.ALL -> "当前日期范围内没有会话"
                    else -> "没有符合条件的会话"
                },
                message = if (searchQuery.isNotBlank()) {
                    "换个关键词试试，或清空搜索条件。"
                } else {
                    if (effectiveDateFilter != DateRangeFilter.ALL) {
                        "切换到「不限」或选择其他日期范围查看。"
                    } else {
                        "HR 发来的新消息会通过通知自动汇总到这里；也可以在右上角手动从招聘 App 同步消息。"
                    }
                },
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { conv ->
                    ConversationCard(
                        conv = conv,
                        accountName = data.account(conv.accountId)?.nickname.orEmpty(),
                        rule = data.rules[conv.accountId],
                        now = now,
                        onClick = { onOpenChat(conv.id) },
                    )
                }
            }
        }
    }
}

private fun conversationMatches(conv: Conversation, query: String, accountName: String): Boolean {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return true
    val haystack = listOf(
        conv.hrName, conv.company, conv.jobTitle, conv.salary, conv.lastMessage,
        accountName, conv.platform.label,
    ).joinToString(" ").lowercase().replace(Regex("\\s+"), " ")
    val compact = haystack.replace(" ", "")
    return tokens.all { it in haystack || it.replace(" ", "") in compact }
}

@Composable
private fun PlatformBadge(platform: Platform, accountName: String) {
    val tint = when (platform) {
        Platform.BOSS -> Color(0xFF129E96)
        Platform.ZHAOPIN -> Color(0xFF2B7BFF)
    }
    val label = listOf(platform.label, accountName).filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        Modifier.clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(tint))
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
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
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) tint else colors.secondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MessageFilterBar(
    labels: List<String>,
    counts: List<Int>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = Ios.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Row(
                Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) colors.accentFill else colors.card)
                    .clickable { onSelect(index) }
                    .padding(start = 14.dp, end = 7.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) Color.White else colors.text,
                    maxLines = 1,
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier
                        .height(20.dp)
                        .widthIn(min = 22.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.24f) else colors.fill)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = counts.getOrNull(index)?.toString().orEmpty(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color.White else colors.secondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationCard(
    conv: Conversation,
    accountName: String,
    rule: FollowUpRule?,
    now: Long,
    onClick: () -> Unit,
) {
    val colors = Ios.colors
    val badge = FollowUpPolicy.badgeLabel(conv, rule, now)
    val badgeColor = when {
        badge == "已回复" -> colors.green
        badge == "今日已追聊" -> colors.blue
        badge == "待追聊" -> colors.orange
        badge == "已停止" -> colors.red
        else -> colors.secondary
    }
    val hr = sanitizeJobText(conv.hrName).ifBlank { "未知联系人" }
    val company = sanitizeJobText(conv.company)
    val jobTitle = sanitizeJobText(conv.jobTitle)
    val salary = sanitizeJobText(conv.salary)
    val subtitle = listOf(conv.platform.label, company, jobTitle).filter { it.isNotBlank() }
        .joinToString(" · ").ifBlank { "公司信息未同步" }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = colors.card,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .border(0.5.dp, colors.separator.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IosAvatar(hr, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = hr,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = Formatters.chatTime(conv.lastMessageAt, now),
                        fontSize = 12.sp,
                        color = colors.secondary,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subtitle,
                        fontSize = 13.sp,
                        color = colors.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (salary.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = salary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.orange,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = conv.lastMessage.ifBlank { "暂无消息" },
                        fontSize = 14.sp,
                        color = colors.text.copy(alpha = 0.68f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (conv.unread > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier.height(18.dp).clip(CircleShape).background(colors.red)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (conv.unread > 99) "99+" else conv.unread.toString(),
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IosPill(badge, badgeColor)
                    if (conv.followCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text("已追聊 ${conv.followCount} 次", fontSize = 11.sp, color = colors.secondary)
                    }
                }
            }
        }
    }
}
