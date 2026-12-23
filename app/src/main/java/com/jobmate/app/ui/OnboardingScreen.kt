package com.jobmate.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.Account
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.theme.Ios

/**
 * 首次使用引导：1 开权限 → 2 登录账号 → 3 开始找工作。
 * 步骤状态由 AppRoot 保存，去添加账号再回来不会丢失进度。
 */
@Composable
fun OnboardingScreen(
    step: Int,
    onStepChange: (Int) -> Unit,
    accessibilityOn: Boolean,
    notifListenerOn: Boolean,
    accounts: List<Account>,
    onAddAccount: () -> Unit,
    onStartJob: () -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    val colors = Ios.colors
    var notificationGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationGranted = granted
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("欢迎使用海投助手", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.text)
            Spacer(Modifier.weight(1f))
            Text("${step + 1} / 3", fontSize = 13.sp, color = colors.secondary)
        }

        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            when (step) {
                0 -> {
                    Text(
                        "先开两个权限，应用才能帮你自动投递、自动读取招聘方的消息。开完回到这里点「下一步」。",
                        fontSize = 15.sp, color = colors.text, lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                    IosCard(Modifier.padding(top = 10.dp)) {
                        IosRow(
                            icon = Icons.Filled.Lock,
                            title = "自动操作权限",
                            subtitle = if (accessibilityOn) "已开启" else "系统设置里叫「无障碍」，让应用帮你点按钮",
                            showChevron = true,
                            trailing = if (accessibilityOn) {
                                { IosPill("已开启", colors.green) }
                            } else null,
                            onClick = {
                                context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            },
                        )
                        IosDivider(inset = 50.dp)
                        IosRow(
                            icon = Icons.Filled.Notifications,
                            title = "读取消息权限",
                            subtitle = if (notifListenerOn) "已开启" else "系统设置里叫「通知使用权」，让消息汇总到「消息」页",
                            showChevron = true,
                            trailing = if (notifListenerOn) {
                                { IosPill("已开启", colors.green) }
                            } else null,
                            onClick = {
                                context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            },
                        )
                        IosDivider(inset = 50.dp)
                        IosRow(
                            icon = Icons.Filled.Notifications,
                            title = "允许通知",
                            subtitle = if (notificationGranted) "已开启" else "任务完成、需要你处理时会提醒",
                            trailing = if (notificationGranted) {
                                { IosPill("已开启", colors.green) }
                            } else {
                                {
                                    TextButton(onClick = {
                                        if (Build.VERSION.SDK_INT >= 33) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            context.openSystemSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        }
                                    }) { Text("允许", color = colors.accentText, fontSize = 15.sp) }
                                }
                            },
                        )
                    }
                    Text(
                        "回到本页后状态会自动刷新。必须开启「自动操作权限」才能自动投递和发消息。",
                        fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    )
                }
                1 -> {
                    Text(
                        "把你要用来找工作的招聘账号加进来。登录在 BOSS直聘 / 智联招聘 的官方 App 里完成，本应用不保存你的密码。",
                        fontSize = 15.sp, color = colors.text, lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                    if (accounts.isEmpty()) {
                        IosCard(Modifier.padding(top = 10.dp)) {
                            IosRow(
                                icon = Icons.Filled.Person,
                                title = "添加招聘账号",
                                subtitle = "选择平台并登录，昵称会自动识别",
                                showChevron = true,
                                onClick = onAddAccount,
                            )
                        }
                    } else {
                        IosCard(Modifier.padding(top = 10.dp)) {
                            accounts.forEachIndexed { index, account ->
                                if (index > 0) IosDivider(inset = 50.dp)
                                IosRow(
                                    icon = Icons.Filled.Person,
                                    title = account.nickname,
                                    subtitle = account.platform.label + " · " + account.loginState.label,
                                    trailing = { IosPill(account.platform.label, colors.blue) },
                                )
                            }
                            IosDivider(inset = 50.dp)
                            IosRow(
                                icon = Icons.Filled.Person,
                                title = "再加一个账号",
                                showChevron = true,
                                onClick = onAddAccount,
                            )
                        }
                    }
                    Text(
                        "登录完成后，在「设置 → 招聘账号」点「检测登录」即可确认状态。",
                        fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                    )
                }
                else -> {
                    Text(
                        "准备好了。点下面按钮，按 3 步填好想找的职位和条件，就可以开始投递。",
                        fontSize = 15.sp, color = colors.text, lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                    IosCard(Modifier.padding(top = 10.dp)) {
                        IosRow(icon = Icons.Filled.PlayArrow, title = "开始找工作", subtitle = "选择职位 → 设置条件 → 选一句打招呼的话")
                        IosDivider(inset = 50.dp)
                        IosRow(icon = Icons.Filled.Person, title = "账号数量", trailingText = "${accounts.size} 个")
                    }
                }
            }
            Spacer(Modifier.height(36.dp))
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                IosButton("上一步", { onStepChange(step - 1) }, Modifier.weight(1f), style = IosButtonStyle.Secondary)
            }
            when (step) {
                0 -> {
                    TextButton(onClick = onFinish) { Text("先跳过，稍后设置", color = colors.secondary, fontSize = 14.sp) }
                    IosButton("下一步", {
                    if (!accessibilityOn) {
                        context.toast("自动操作权限还没开，可稍后在「设置」里开启")
                    }
                    onStepChange(1)
                }, Modifier.weight(1.2f))
                }
                1 -> IosButton(
                    "下一步",
                    { onStepChange(2) },
                    Modifier.weight(1.4f),
                    enabled = accounts.isNotEmpty(),
                )
                else -> {
                    IosButton(
                        "先看看首页",
                        onFinish,
                        Modifier.weight(1f),
                        style = IosButtonStyle.Secondary,
                    )
                    IosButton(
                        "开始找工作",
                        onStartJob,
                        Modifier.weight(1.2f),
                        enabled = accounts.isNotEmpty(),
                    )
                }
            }
        }
    }
}
