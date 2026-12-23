package com.jobmate.app.ui

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios

private data class GuidePointData(val title: String, val body: String)

@Composable
fun GuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = Ios.colors

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("使用说明", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "按以下顺序完成权限与账号配置，即可开始自动投递、消息同步和追聊。",
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            )

            GuideSection(
                index = "01",
                title = "权限准备",
                subtitle = "首次使用前完成以下系统授权",
                points = listOf(
                    GuidePointData(
                        "自动操作权限",
                        "用于读取 BOSS直聘、智联招聘 的界面结构，并执行职位投递、打招呼和消息发送。请在系统「无障碍」中启用海投助手，并保持服务持续运行。",
                    ),
                    GuidePointData(
                        "消息读取权限",
                        "用于监听招聘 App 的通知，将新消息同步到应用内的消息页。请在系统「通知使用权」中启用海投助手。",
                    ),
                    GuidePointData(
                        "系统通知权限",
                        "用于展示任务结果和待追聊提醒。建议同时在系统设置中允许后台运行，避免定时检查被系统延迟。",
                    ),
                ),
            )
            Spacer(Modifier.height(8.dp))
            IosButton(
                text = "开启自动操作权限",
                onClick = { context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                style = IosButtonStyle.Secondary,
                height = 42.dp,
            )
            Spacer(Modifier.height(8.dp))
            IosButton(
                text = "开启消息读取权限",
                onClick = { context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                style = IosButtonStyle.Secondary,
                height = 42.dp,
            )
            if (Build.VERSION.SDK_INT >= 33) {
                Spacer(Modifier.height(8.dp))
                IosButton(
                    text = "打开应用通知设置",
                    onClick = {
                        runCatching {
                            val intent = android.content.Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        }.onFailure { context.toast("请在系统设置中允许通知") }
                    },
                    style = IosButtonStyle.Secondary,
                    height = 42.dp,
                )
            }

            GuideSection(
                index = "02",
                title = "添加招聘账号",
                subtitle = "确保应用中的账号与招聘 App 当前登录状态一致",
                points = listOf(
                    GuidePointData(
                        "登记账号",
                        "进入「设置 → 账号」添加 BOSS直聘或智联招聘账号，填写与招聘 App 内一致的昵称。",
                    ),
                    GuidePointData(
                        "登录检测",
                        "在对应招聘 App 完成登录后，回到应用点击「检测登录」。同一平台可登记多个账号，但设备同时只登录一个。",
                    ),
                    GuidePointData(
                        "切换账号",
                        "优先使用应用内的「设为当前」切换账号；若在招聘 App 内手动切换，请返回应用重新检测登录状态。",
                    ),
                ),
            )

            GuideSection(
                index = "03",
                title = "创建并运行海投",
                subtitle = "按任务配置顺序完成投递与打招呼",
                points = listOf(
                    GuidePointData(
                        "创建任务",
                        "在「海投 → 新建任务」设置关键词、筛选方案、目标数量、每日上限、投递间隔和打招呼话术，保存后点击「开始」。",
                    ),
                    GuidePointData(
                        "执行顺序",
                        "任务按关键词搜索并应用筛选，随后扫描当前屏职位。逐个进入职位详情、投递并发送打招呼，再返回职位列表继续处理；当前屏剩余职位处理完后上滑进入下一屏，不重复搜索。",
                    ),
                    GuidePointData(
                        "异常处理",
                        "遇到验证码、滑块、登录失效或平台额度提示时，请暂停任务并在对应招聘 App 内手动处理，完成后再重新开始。",
                    ),
                ),
            )

            GuideSection(
                index = "04",
                title = "消息同步与追聊",
                subtitle = "统一管理会话、未读状态与自动追聊",
                points = listOf(
                    GuidePointData(
                        "同步消息",
                        "新消息通过通知自动收集；也可以在「消息」页右上角手动同步，读取会话、未读状态和公司信息。",
                    ),
                    GuidePointData(
                        "追聊规则",
                        "在「设置 → 追聊规则」中按账号配置追聊延迟、次数、间隔和每日时段。符合条件且未收到回复的会话会进入「待追聊」。",
                    ),
                    GuidePointData(
                        "自动追聊",
                        "应用在设备解锁、无障碍服务开启时按规则检查并执行自动追聊；也可以在首页点击「立即追聊」手动触发。找不到对应 HR/公司的会话会移出待追聊并记录日志。",
                    ),
                    GuidePointData(
                        "会话操作",
                        "在会话页可以手动发送消息、使用快捷回复或点击右上角「追聊」。对方回复后会自动停止追聊。",
                    ),
                ),
            )

            GuideSection(
                index = "05",
                title = "数据与隐私",
                subtitle = "了解数据存储方式和适配说明",
                points = listOf(
                    GuidePointData(
                        "本地存储",
                        "账号、会话、消息、投递记录与配置均保存在本机 SQLite 数据库中。",
                    ),
                    GuidePointData(
                        "网络权限",
                        "应用未申请网络权限，请在可信设备上使用，并妥善保管系统解锁方式。",
                    ),
                    GuidePointData(
                        "适配说明",
                        "应用通过无障碍服务操作官方 App。平台页面改版可能导致定位失效，可在「自动化组件」调整定位，或在「自动化日志」查看失败原因。",
                    ),
                ),
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun GuideSection(
    index: String,
    title: String,
    subtitle: String,
    points: List<GuidePointData>,
) {
    val colors = Ios.colors
    Column(Modifier.padding(top = 18.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(colors.blue.copy(alpha = 0.12f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(index, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.blue)
            }
            Spacer(Modifier.size(8.dp))
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
        }
        Text(
            subtitle,
            fontSize = 12.sp,
            color = colors.secondary,
            lineHeight = 18.sp,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp),
        )
        IosCard {
            Column(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                points.forEachIndexed { index, point ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Box(
                            Modifier.size(20.dp).clip(CircleShape).background(colors.blue.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "${index + 1}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.blue,
                            )
                        }
                        Spacer(Modifier.size(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                point.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text,
                            )
                            Text(
                                point.body,
                                fontSize = 12.5.sp,
                                color = colors.secondary,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
