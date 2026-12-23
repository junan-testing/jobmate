package com.jobmate.app.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios

private const val GITEE_PROJECT_URL = "https://gitee.com/lyh53/jobmate"
private const val GITEE_HOME_URL = "https://gitee.com/lyh53"

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenLicense: () -> Unit,
) {
    val colors = Ios.colors
    val context = LocalContext.current
    val versionName = appVersionName(context)
    val versionCode = appVersionCode(context)

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("关于海投助手", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            IosCard {
                Column {
                    IosRow(
                        title = "版本",
                        trailingText = "$versionName ($versionCode)",
                    )
                    IosDivider(inset = 16.dp)
                    IosRow(
                        title = "更新日志",
                        subtitle = "查看各版本新增与修复内容",
                        showChevron = true,
                        onClick = onOpenChangelog,
                    )
                    IosDivider(inset = 16.dp)
                    IosRow(
                        title = "给海投助手点个 star",
                        subtitle = "前往 Gitee 项目页面",
                        showChevron = true,
                        onClick = {
                            if (!context.openUrl(GITEE_PROJECT_URL)) {
                                context.toast("未找到可打开链接的应用")
                            }
                        },
                    )
                    IosDivider(inset = 16.dp)
                    IosRow(
                        title = "开源许可",
                        subtitle = "MIT License",
                        showChevron = true,
                        onClick = onOpenLicense,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionHeader("海投助手 开发者", Modifier.padding(horizontal = 4.dp))
            IosCard {
                Column {
                    IosRow(title = "JunAn")
                    IosDivider(inset = 16.dp)
                    IosRow(
                        title = "Gitee 主页",
                        subtitle = "gitee.com/lyh53",
                        showChevron = true,
                        onClick = {
                            if (!context.openUrl(GITEE_HOME_URL)) {
                                context.toast("未找到可打开链接的应用")
                            }
                        },
                    )
                }
            }

            Text(
                "版本 $versionName · 开发者：JunAn\n所有账号信息、消息与投递记录仅保存在本机 SQLite 数据库中，应用未申请网络权限。",
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 14.dp),
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

private fun appVersionName(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
}.getOrDefault("")

@Suppress("DEPRECATION")
private fun appVersionCode(context: Context): Long = runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
}.getOrDefault(0L)
