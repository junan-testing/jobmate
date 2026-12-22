package com.jobmate.app.ui

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios

@Composable
fun GuideScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = Ios.colors

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("使用说明", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionHeader("一、开启权限")
            IosCard {
                Column(Modifier.padding(16.dp)) {
                    GuideText("1. 自动操作权限（系统设置里叫「无障碍」）：让本应用能读取 BOSS直聘 / 智联招聘 的界面并自动点按钮、发消息。")
                    GuideText("2. 读取消息权限（系统设置里叫「通知使用权」）：让本应用把这两个 App 的新消息汇总到「消息」页。")
                    GuideText("3. 通知权限：用于接收任务结果与待追聊提醒。建议同时在系统设置中允许自启动、关闭电池优化，避免定时任务被延迟。")
                }
            }
            Spacer(Modifier.height(10.dp))
            IosButton(
                text = "去开启自动操作权限",
                onClick = { context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                style = IosButtonStyle.Secondary,
                height = 42.dp,
            )
            Spacer(Modifier.height(8.dp))
            IosButton(
                text = "去开启读取消息权限",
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

            SectionHeader("二、添加账号")
            IosCard {
                Column(Modifier.padding(16.dp)) {
                    GuideText("在「设置 → 账号」添加账号并填写与招聘 App 内一致的昵称，然后到手机上登录该账号。登录完成后回到本页点「检测登录」。")
                    GuideText("同一平台可登记多个账号，但招聘 App 同时只登录一个；切换账号请用「设为当前」或在平台 App 内手动切换后点「检测登录」。")
                }
            }

            SectionHeader("三、创建并运行海投")
            IosCard {
                Column(Modifier.padding(16.dp)) {
                    GuideText("在「海投 → 新建任务」中设置关键词、排除项、目标数、每日上限、投递间隔与打招呼话术，保存后点「开始」。")
                    GuideText("应用会按关键词搜索，进入职位详情点击沟通/投递，并在聊天页发送打招呼短语。已投递过的职位（公司 + 职位名）会自动去重。")
                    GuideText("遇到验证码、滑块或平台提示额度时，请暂停任务并在对应 App 中手动处理，处理完成后重新开始。")
                }
            }

            SectionHeader("四、消息与定时追聊")
            IosCard {
                Column(Modifier.padding(16.dp)) {
                    GuideText("新消息通过通知自动记录；也可以在「消息」页右上角点击同步，从消息列表拉取会话与未读状态。")
                    GuideText("追聊规则在「设置 → 追聊规则」中按账号设置。符合条件的会话会显示「待追聊」，当天追聊后标记「今日已追聊」，当天不再重复。")
                    GuideText("应用每 15 分钟检查一次待追聊会话；仅在设备解锁、无障碍服务开启时才会自动执行。也可以在首页点击「立即追聊」手动触发。")
                    GuideText("在会话页可直接输入消息发送、使用快捷回复，或点击右上角「追聊」立即发送追聊话术。")
                }
            }

            SectionHeader("五、关于适配与隐私")
            IosCard {
                Column(Modifier.padding(16.dp)) {
                    GuideText("BOSS直聘 / 智联招聘 没有面向求职者的开放接口，本应用基于无障碍服务操作官方 App。平台改版可能导致部分页面找不到按钮，请在「自动化日志」中查看失败步骤。")
                    GuideText("所有数据保存在本机，应用未申请网络权限；请勿在公共设备上长期保留账号会话。")
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun GuideText(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = Ios.colors.text,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}
