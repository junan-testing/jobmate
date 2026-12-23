package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.Formatters
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.LogEntry
import com.jobmate.app.core.fuzzyMatchQuery
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosSearchField
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun LogsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var confirmClear by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedLog by remember { mutableStateOf<LogEntry?>(null) }

    val filteredLogs = data.logs.filter { log ->
        val accountName = data.account(log.accountId)?.nickname.orEmpty()
        fuzzyMatchQuery(
            listOf(log.level, log.message, accountName, Formatters.dateTime(log.ts)).joinToString(" "),
            query,
        )
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(
            title = "运行日志",
            onBack = onBack,
            trailing = {
                TextButton(onClick = { confirmClear = true }, enabled = data.logs.isNotEmpty()) {
                    Text("清空", fontSize = 15.sp, color = if (data.logs.isEmpty()) colors.secondary else colors.red)
                }
            },
        )
        if (data.logs.isNotEmpty()) {
            IosSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索日志内容、级别或账号",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            )
            if (query.isNotBlank()) {
                Text(
                    "找到 ${filteredLogs.size} 条日志",
                    fontSize = 11.sp,
                    color = colors.secondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                )
            }
        }

        when {
            data.logs.isEmpty() -> {
                EmptyState(
                    icon = Icons.Filled.List,
                    title = "暂无日志",
                    message = "海投、追聊、同步与账号检测的操作记录会显示在这里，便于排查选择器或登录问题。",
                )
            }
            filteredLogs.isEmpty() -> {
                EmptyState(
                    icon = Icons.Filled.List,
                    title = "没有匹配的日志",
                    message = "尝试更换关键词，或清空搜索条件查看全部日志。",
                )
            }
            else -> {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filteredLogs, key = { it.id }) { log ->
                        IosCard(Modifier.clickable { selectedLog = log }) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IosPill(log.level, levelColor(log.level, colors.red, colors.orange, colors.blue))
                                    Spacer(Modifier.weight(1f))
                                    Text(Formatters.dateTime(log.ts), fontSize = 11.sp, color = colors.secondary)
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(log.message, fontSize = 14.sp, color = colors.text, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedLog?.let { log ->
        val accountName = data.account(log.accountId)?.nickname
        IosDialog(
            title = "日志详情",
            onDismiss = { selectedLog = null },
            onConfirm = { selectedLog = null },
            confirmText = "关闭",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IosPill(log.level, levelColor(log.level, colors.red, colors.orange, colors.blue))
                    Spacer(Modifier.weight(1f))
                    Text(Formatters.dateTime(log.ts), fontSize = 12.sp, color = colors.secondary)
                }
                if (!accountName.isNullOrBlank()) {
                    Text("账号：$accountName", fontSize = 12.sp, color = colors.secondary)
                }
                Text("日志内容", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
                Text(log.message, fontSize = 14.sp, color = colors.text, lineHeight = 21.sp)
            }
        }
    }

    if (confirmClear) {
        IosDialog(
            title = "清空日志",
            onDismiss = { confirmClear = false },
            onConfirm = {
                scope.launch {
                    app.store.clearLogs()
                    confirmClear = false
                    context.toast("日志已清空")
                }
            },
            confirmText = "清空",
            destructive = true,
        ) {
            Text("将清空本机保存的全部自动化日志。", fontSize = 14.sp, color = colors.secondary)
        }
    }
}

private fun levelColor(level: String, error: androidx.compose.ui.graphics.Color, warn: androidx.compose.ui.graphics.Color, info: androidx.compose.ui.graphics.Color) =
    when (level) {
        "ERROR" -> error
        "WARN" -> warn
        else -> info
    }
