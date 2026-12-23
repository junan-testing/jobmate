package com.jobmate.app.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.LoadedData
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosSwitch
import com.jobmate.app.ui.components.LargeTitle
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun MeScreen(
    data: LoadedData,
    accessibilityOn: Boolean,
    notifListenerOn: Boolean,
    onOpenAccounts: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenComponents: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenVariables: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenAppliedCompanies: () -> Unit,
) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0.0"
    }
    Column(
        Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().verticalScroll(rememberScrollState()),
    ) {
        LargeTitle("设置")
        Column(Modifier.padding(horizontal = 16.dp)) {
            SectionHeader("账号")
            IosCard {
                val visibleAccounts = data.accounts.filter { it.enabled }
                visibleAccounts.forEachIndexed { index, account ->
                    if (index > 0) IosDivider(inset = 50.dp)
                    IosRow(
                        icon = Icons.Filled.Person,
                        title = account.nickname,
                        subtitle = listOf(
                            account.platform.label,
                            account.loginState.label,
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        showChevron = true,
                        onClick = onOpenAccounts,
                    )
                }
                if (visibleAccounts.isNotEmpty()) IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Add,
                    title = "管理账号",
                    subtitle = "添加、切换账号，检测登录状态",
                    showChevron = true,
                    onClick = onOpenAccounts,
                )
            }

            SectionHeader("自动化")
            IosCard {
                IosRow(
                    icon = Icons.Filled.Send,
                    title = "追聊规则",
                    subtitle = "追聊延迟、次数、间隔与时段",
                    showChevron = true,
                    onClick = onOpenRules,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Notifications,
                    title = "自动追聊",
                    subtitle = "到点后在后台自动发送追聊",
                    trailing = {
                        IosSwitch(data.autoFollowEnabled) { checked ->
                            scope.launch { app.store.setAutoFollow(checked) }
                        }
                    },
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Notifications,
                    title = "读取消息权限",
                    subtitle = if (notifListenerOn) "已开启" else "未开启，用于自动收取新消息",
                    showChevron = true,
                    onClick = {
                        if (!context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) {
                            context.toast("请在系统设置中开启通知使用权")
                        }
                    },
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Lock,
                    title = "自动操作权限",
                    subtitle = if (accessibilityOn) "已开启" else "未开启，用于自动投递和发送消息",
                    showChevron = true,
                    onClick = {
                        if (!context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                            context.toast("请在系统设置中开启无障碍服务")
                        }
                    },
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Build,
                    title = "自动化组件",
                    subtitle = "按流程管理自动化组件的定位",
                    showChevron = true,
                    onClick = onOpenComponents,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.List,
                    title = "自动化日志",
                    subtitle = "查看最近的操作与错误记录",
                    showChevron = true,
                    onClick = onOpenLogs,
                )
            }

            SectionHeader("主题")
            IosCard {
                IosRow(
                    icon = Icons.Filled.Settings,
                    title = "主题与配色",
                    subtitle = "明暗模式、配色方案、功能图标与更多颜色",
                    showChevron = true,
                    onClick = onOpenAppearance,
                )
            }

            SectionHeader("内容")
            IosCard {
                IosRow(
                    icon = Icons.Filled.Edit,
                    title = "话术模板",
                    subtitle = "打招呼、追聊、快捷回复",
                    showChevron = true,
                    onClick = onOpenTemplates,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Edit,
                    title = "变量管理",
                    subtitle = "查看内置变量、管理自定义变量",
                    showChevron = true,
                    onClick = onOpenVariables,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.Lock,
                    title = "公司黑名单",
                    subtitle = "命中公司不再自动投递（共 ${data.companyBlacklist.size} 家）",
                    showChevron = true,
                    onClick = onOpenBlacklist,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.List,
                    title = "已投递公司名单",
                    subtitle = "共 ${data.knownCompanies.size} 家公司，后续不再自动投递",
                    showChevron = true,
                    onClick = onOpenAppliedCompanies,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.PlayArrow,
                    title = "使用说明",
                    subtitle = "权限设置、投递与追聊流程",
                    showChevron = true,
                    onClick = onOpenGuide,
                )
            }

            SectionHeader("关于")
            IosCard {
                IosRow(
                    icon = Icons.Filled.Info,
                    title = "海投助手",
                    subtitle = "开发者：JunAn",
                    trailingText = versionName,
                )
                IosDivider(inset = 50.dp)
                IosRow(
                    icon = Icons.Filled.List,
                    title = "更新日志",
                    subtitle = "查看各版本新增与修复内容",
                    showChevron = true,
                    onClick = onOpenChangelog,
                )
                IosDivider(inset = 50.dp)
                Text(
                    "版本 $versionName · 开发者：JunAn\n所有账号信息、消息与投递记录仅保存在本机 SQLite 数据库中，应用未申请网络权限。",
                    fontSize = 13.sp,
                    color = colors.secondary,
                    lineHeight = 19.sp,
                    modifier = Modifier.fillMaxWidth().padding(start = 50.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                )
            }
            Spacer(Modifier.height(104.dp))
        }
    }

}
