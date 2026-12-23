package com.jobmate.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.core.Direction
import com.jobmate.app.core.FollowUpPolicy
import com.jobmate.app.core.Formatters
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Message
import com.jobmate.app.core.ReplyState
import com.jobmate.app.core.TemplateRenderer
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosAvatar
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(convId: Long, data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    val conv = data.conversations.firstOrNull { it.id == convId }

    if (conv == null) {
        Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
            SubNav("会话", onBack)
            EmptyState(Icons.Filled.Email, "会话不存在", "该会话可能已被删除，请返回消息列表。")
        }
        return
    }

    var messages by remember(convId) { mutableStateOf<List<Message>>(emptyList()) }
    LaunchedEffect(convId, conv.lastMessageAt, conv.followCount) {
        messages = app.store.messages(convId)
    }
    LaunchedEffect(conv.unread) {
        if (conv.unread > 0) app.store.setConversationRead(convId)
    }

    var input by rememberSaveable(convId) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.size - 1)
    }

    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val rule = data.rules[conv.accountId]
    val now = System.currentTimeMillis()
    val badge = FollowUpPolicy.badgeLabel(conv, rule, now)
    val badgeColor = when {
        badge == "已回复" -> colors.green
        badge == "今日已追聊" -> colors.blue
        badge == "待追聊" -> colors.orange
        badge == "已停止" -> colors.red
        else -> colors.secondary
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().imePadding()) {
        // 顶部导航栏
        Box(Modifier.fillMaxWidth().height(50.dp)) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.blue),
            ) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "返回", modifier = Modifier.size(26.dp))
                Text("消息", fontSize = 16.sp)
            }
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 88.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    sanitizeJobText(conv.hrName), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOf(sanitizeJobText(conv.company), sanitizeJobText(conv.jobTitle))
                    .filter { it.isNotBlank() }.joinToString(" · ")
                if (subtitle.isNotEmpty()) {
                    Text(
                        subtitle, fontSize = 11.sp, color = colors.secondary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TextButton(
                onClick = {
                    if (sending) return@TextButton
                    sending = true
                    scope.launch {
                        val err = app.engine.followUpNow(convId)
                        sending = false
                        context.toast(err ?: "已发送追聊")
                    }
                },
                enabled = !sending,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text("追聊", fontSize = 15.sp, color = if (sending) colors.secondary else colors.accentText)
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.separator)

        // 追聊状态条
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IosPill(badge, badgeColor)
            Spacer(Modifier.width(8.dp))
            Text(
                text = buildString {
                    append("已追聊 ${conv.followCount} 次")
                    if (conv.lastFollowAt > 0) append(" · 最近 ${Formatters.dateTime(conv.lastFollowAt)}")
                },
                fontSize = 12.sp,
                color = colors.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    val target = if (conv.replyState == ReplyState.STOPPED) ReplyState.WAITING_REPLY else ReplyState.STOPPED
                    scope.launch {
                        app.store.setReplyState(convId, target)
                        context.toast(if (target == ReplyState.STOPPED) "已停止自动追聊" else "已恢复自动追聊")
                    }
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text(if (conv.replyState == ReplyState.STOPPED) "恢复" else "停止", fontSize = 13.sp, color = colors.accentText)
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.separator)

        // 消息列表
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "暂无消息记录\n对方发来的消息会通过通知自动记录，你发出的消息会显示在这里。",
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 20.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
                    )
                }
            }
            itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                val prev = messages.getOrNull(index - 1)
                val showTime = prev == null || message.timestamp - prev.timestamp > 5 * 60_000L
                MessageBubble(message, showTime, sanitizeJobText(conv.hrName))
            }
        }

        // 快捷回复
        val quickReplies = data.templates.filter { it.scene == TemplateScene.QUICK }
        if (quickReplies.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                quickReplies.forEach { template ->
                    Box(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(colors.card)
                            .clickable {
                                input = TemplateRenderer.render(
                                    template.content, conv.jobTitle, conv.company,
                                    data.account(conv.accountId)?.nickname ?: data.myName,
                                    data.customVars,
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(template.name, fontSize = 13.sp, color = colors.accentText, maxLines = 1)
                    }
                }
            }
        }

        // 输入栏
        HorizontalDivider(thickness = 0.5.dp, color = colors.separator)
        Row(
            Modifier.fillMaxWidth().background(colors.card)
                .then(if (!imeVisible) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            IosField(
                value = input,
                onValueChange = { input = it },
                placeholder = "发送消息…",
                modifier = Modifier.weight(1f),
                singleLine = false,
                minLines = 1,
                maxLines = 4,
            )
            Spacer(Modifier.width(8.dp))
            if (sending) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accentText)
                }
            } else {
                IosIconButton(
                    icon = Icons.Filled.Send,
                    contentDescription = "发送",
                    onClick = {
                        val text = input.trim()
                        when {
                            text.isEmpty() -> context.toast("请输入消息内容")
                            app.engine.state.value.running -> context.toast("有任务正在运行，请稍后再发送")
                            else -> {
                                sending = true
                                scope.launch {
                                    val err = app.engine.sendManual(convId, text)
                                    sending = false
                                    if (err == null) {
                                        input = ""
                                        context.toast("已发送")
                                    } else {
                                        context.toast(err)
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message, showTime: Boolean, hrName: String) {
    val colors = Ios.colors
    val isOut = message.direction == Direction.OUT
    Column(Modifier.fillMaxWidth()) {
        if (showTime) {
            Text(
                text = Formatters.dateTime(message.timestamp),
                fontSize = 11.sp,
                color = colors.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (isOut) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top,
        ) {
            if (!isOut) {
                IosAvatar(hrName.ifBlank { "对方" }, 32.dp)
                Spacer(Modifier.width(8.dp))
            }
            Box(
                Modifier.widthIn(max = 252.dp).clip(RoundedCornerShape(18.dp))
                    .background(if (isOut) colors.accentFill else colors.card)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
                Text(
                    text = message.content,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    color = if (isOut) Color.White else colors.text,
                )
            }
            if (isOut) {
                Spacer(Modifier.width(8.dp))
                Image(
                    painter = painterResource(R.drawable.splash_cat),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp).clip(CircleShape),
                )
            }
        }
    }
}
