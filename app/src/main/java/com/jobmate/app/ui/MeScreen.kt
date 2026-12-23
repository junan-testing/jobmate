package com.jobmate.app.ui

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.LoginState
import com.jobmate.app.core.Platform
import com.jobmate.app.ui.components.AppIcon
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosSwitch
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
    onOpenPrivacy: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenVariables: () -> Unit,
    onOpenBlacklist: () -> Unit,
    onOpenAppliedCompanies: () -> Unit,
) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors

    val enabledAccounts = data.accounts.filter { it.enabled }
    val missingPermissions = listOf(accessibilityOn, notifListenerOn).count { !it }
    val statusLine = when {
        data.accounts.isEmpty() -> "还没有招聘账号"
        missingPermissions > 0 -> "${enabledAccounts.size} 个账号 · 需要开启 $missingPermissions 项权限"
        !data.autoFollowEnabled -> "${enabledAccounts.size} 个账号 · 自动追聊已关闭"
        else -> "${enabledAccounts.size} 个账号 · 自动化已就绪"
    }
    val bossCount = enabledAccounts.count { it.platform == Platform.BOSS }
    val zhaopinCount = enabledAccounts.count { it.platform == Platform.ZHAOPIN }
    val accountSummary = listOfNotNull(
        "BOSS直聘 $bossCount".takeIf { bossCount > 0 },
        "智联招聘 $zhaopinCount".takeIf { zhaopinCount > 0 },
    ).joinToString(" · ").ifBlank { "添加并登录招聘平台账号" }
    val loggedInCount = data.accounts.count { it.enabled && it.loginState == LoginState.LOGGED_IN }

    Column(
        Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().verticalScroll(rememberScrollState()),
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            Text(statusLine, fontSize = 11.sp, color = colors.secondary)
            Spacer(Modifier.height(3.dp))
            Text("设置", fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold, color = colors.text)

            SectionLabel("招聘账号")
            SettingsGroup {
                SettingsRow(
                    iconRes = R.drawable.ic_ix_accounts,
                    title = "招聘账号",
                    subtitle = accountSummary,
                    trailingText = if (loggedInCount > 0) "$loggedInCount 个已登录" else null,
                    onClick = onOpenAccounts,
                )
            }

            SectionLabel("运行权限")
            SettingsGroup {
                SettingsRow(
                    iconRes = R.drawable.ic_ix_auto_operation,
                    title = "自动操作权限",
                    subtitle = "无障碍服务 · 投递与发送消息",
                    trailing = { StatusBadge(accessibilityOn) },
                    onClick = {
                        if (!context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                            context.toast("请在系统设置中开启无障碍服务")
                        }
                    },
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_message_read,
                    title = "消息读取权限",
                    subtitle = "通知使用权 · 读取招聘 App 通知",
                    trailing = { StatusBadge(notifListenerOn) },
                    onClick = {
                        if (!context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) {
                            context.toast("请在系统设置中开启通知使用权")
                        }
                    },
                )
            }

            SectionLabel("自动化")
            SettingsGroup {
                SettingsRow(
                    iconRes = R.drawable.ic_ix_repeat,
                    title = "自动追聊",
                    subtitle = "到点后自动发送追聊",
                    trailing = {
                        IosSwitch(data.autoFollowEnabled) { checked ->
                            scope.launch { app.store.setAutoFollow(checked) }
                        }
                    },
                    showChevron = false,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_rules,
                    title = "追聊规则",
                    subtitle = "延迟、次数、间隔与时段",
                    onClick = onOpenRules,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_component,
                    title = "定位组件",
                    subtitle = "调整招聘 App 的界面定位",
                    onClick = onOpenComponents,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_log,
                    title = "运行日志",
                    subtitle = "查看最近的操作与错误记录",
                    onClick = onOpenLogs,
                )
            }

            SectionLabel("话术与名单")
            SettingsGroup {
                SettingsRow(
                    iconRes = R.drawable.ic_ix_template,
                    title = "话术模板",
                    subtitle = "打招呼、追聊与快捷回复",
                    onClick = onOpenTemplates,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_variable,
                    title = "话术变量",
                    subtitle = "内置变量与自定义变量",
                    onClick = onOpenVariables,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_forbid,
                    title = "屏蔽公司",
                    subtitle = "命中后不再自动投递（${data.companyBlacklist.size} 家）",
                    onClick = onOpenBlacklist,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_building,
                    title = "已投公司",
                    subtitle = "历史投递过的公司，后续不再自动投递（${data.knownCompanies.size} 家）",
                    onClick = onOpenAppliedCompanies,
                )
            }

            SectionLabel("外观")
            SettingsGroup {
                SettingsRow(
                    iconRes = R.drawable.ic_ix_palette,
                    title = "主题与配色",
                    subtitle = "明暗模式、配色与悬浮窗外观",
                    onClick = onOpenAppearance,
                )
            }

            SectionLabel("帮助与关于")
            SettingsGroup {
                SettingsRow(
                    iconRes = R.drawable.ic_ix_guide,
                    title = "使用说明",
                    subtitle = "四步首次引导与功能说明",
                    onClick = onOpenGuide,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_privacy,
                    title = "数据与隐私",
                    subtitle = "本地存储、权限与数据删除",
                    onClick = onOpenPrivacy,
                )
                IosDivider(inset = 54.dp)
                SettingsRow(
                    iconRes = R.drawable.ic_ix_info,
                    title = "关于海投助手",
                    subtitle = "版本、开源许可与开发者",
                    onClick = onOpenAbout,
                )
            }

            Spacer(Modifier.height(104.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = Ios.colors
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = colors.secondary,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 7.dp),
    )
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(Ios.colors.card)
            .border(1.dp, Ios.colors.separator, shape),
        content = content,
    )
}

@Composable
private fun SettingsRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 58.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.size(34.dp).clip(shape).background(colors.bg)
                .border(1.dp, colors.separator, shape),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            AppIcon(res = iconRes, tint = colors.blue, size = 20.dp)
        }
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                fontSize = 11.sp,
                color = colors.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        if (trailingText != null) {
            Spacer(Modifier.size(6.dp))
            Text(trailingText, fontSize = 11.sp, color = colors.secondary, maxLines = 1)
        }
        if (trailing != null) {
            Spacer(Modifier.size(8.dp))
            trailing()
        }
        if (showChevron) {
            Spacer(Modifier.size(4.dp))
            Icon(
                Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.tertiary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun StatusBadge(on: Boolean) {
    val colors = Ios.colors
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier.clip(shape).background(colors.bg).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (on) "已开启" else "未开启",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) colors.green else colors.orange,
        )
    }
}
