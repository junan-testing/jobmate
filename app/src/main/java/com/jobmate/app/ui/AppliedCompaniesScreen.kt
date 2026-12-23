package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.LoadedData
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun AppliedCompaniesScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(title = "已投递公司名单", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                "这里汇总历史投递记录与消息同步得到的公司。名单中的公司在后续海投中会自动跳过；清空后可以重新被投递。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            IosCard(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "共 ${data.knownCompanies.size} 家公司",
                            fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text,
                        )
                        Text(
                            "后续海投会自动跳过这些公司",
                            fontSize = 12.sp, color = colors.secondary,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                    IosButton(
                        text = "一键清空",
                        onClick = { showClearConfirm = true },
                        enabled = data.knownCompanies.isNotEmpty(),
                        style = IosButtonStyle.Danger,
                        height = 40.dp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (data.knownCompanies.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.List,
                    title = "暂无已投递公司",
                    message = "投递成功或同步消息后，公司会自动记录在这里。",
                )
            } else {
                IosCard(Modifier.padding(horizontal = 16.dp)) {
                    data.knownCompanies.forEachIndexed { index, item ->
                        if (index > 0) IosDivider(inset = 16.dp)
                        val account = data.account(item.accountId)
                        val sourceLabel = when (item.source) {
                            "applied" -> "投递记录"
                            "messages" -> "消息记录"
                            else -> item.source.ifBlank { "记录" }
                        }
                        val subtitle = listOf(item.platform.label, sourceLabel, account?.nickname.orEmpty())
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        IosRow(
                            title = item.company,
                            subtitle = subtitle,
                            trailing = {
                                Text(
                                    "删除",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.red,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            scope.launch {
                                                app.store.deleteKnownCompany(item.accountId, item.company)
                                                context.toast("已从名单删除：${item.company}")
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showClearConfirm) {
        IosDialog(
            title = "清空已投递公司名单",
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                scope.launch {
                    app.store.clearKnownCompanies()
                    showClearConfirm = false
                    context.toast("已清空已投递公司名单")
                }
            },
            confirmText = "清空",
            destructive = true,
        ) {
            Text(
                "清空后，名单中的公司可以再次被海投命中。历史投递记录、消息与自动化日志不会被删除，已投递过的相同职位仍会按职位去重。",
                fontSize = 14.sp, color = colors.text, lineHeight = 21.sp,
            )
        }
    }
}
