package com.jobmate.app.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios

private data class ChangelogRelease(
    val version: String,
    val title: String,
    val items: List<String>,
)

private val CHANGELOG = listOf(
    ChangelogRelease("2.17.1", "界面文案精简", listOf(
        "精简设置、使用说明与主题页面中的冗余说明文字。",
    )),
    ChangelogRelease("2.17.0", "追聊设置页重构", listOf(
        "重构追聊设置页面，明确触发规则与话术模板选择。",
        "新增规则摘要、发送预览和未保存修改提醒。",
    )),
    ChangelogRelease("2.16.1", "追聊时间选择优化", listOf(
        "优化追聊设置的时间选择方式。",
    )),
    ChangelogRelease("2.16.0", "规则卡片与筛选体验优化", listOf(
        "追聊规则改为卡片式布局。",
        "首页统计指标使用不同颜色区分。",
        "优化消息页筛选折叠图标与筛选栏样式。",
    )),
    ChangelogRelease("2.15.3", "权限提示与使用说明优化", listOf(
        "优化自动操作权限提示的醒目程度与消息页展示位置。",
        "重新设计使用说明页引导卡和操作按钮。",
    )),
    ChangelogRelease("2.15.2", "权限提示样式优化", listOf(
        "优化自动操作权限提示样式与呼吸动效。",
    )),
    ChangelogRelease("2.15.1", "话术模板标题层级优化", listOf(
        "优化话术模板分组标题层级。",
    )),
    ChangelogRelease("2.15.0", "全局界面规范与体验优化", listOf(
        "统一全局字号、对比度与触控区域，提升可读性和可操作性。",
        "优化首页、消息、海投任务、主题与配色等页面布局和操作层级。",
        "统一页面名称、弹窗与危险操作样式。",
    )),
    ChangelogRelease("2.14.1", "首页文案优化", listOf(
        "优化首页标题区域与默认任务说明。",
    )),
    ChangelogRelease("2.14.0", "权限提示与说明页优化", listOf(
        "优化消息页权限提示与使用说明页面样式。",
        "修复会话名称和公司名称误识别的问题。",
        "优化消息同步，清理已不存在的会话。",
    )),
    ChangelogRelease("2.13.0", "日志与图标优化", listOf(
        "新增运行日志模糊搜索。",
        "优化应用图标，统一替换为 Iconsax。",
    )),
    ChangelogRelease("2.12.0", "首页与设置重构", listOf(
        "优化首页布局，突出今日投递与主要操作。",
        "优化设置页分组，新增招聘账号分组卡片与居中编辑弹窗。",
        "优化应用图标与开关样式。",
    )),
    ChangelogRelease("2.11.0", "首次引导与说明页", listOf(
        "新增四步首次引导，支持权限跳转与操作演示。",
        "新增数据与隐私、关于和开源许可页面。",
        "优化首次启动流程与权限入口。",
    )),
    ChangelogRelease("2.10.4", "筛选标签修复", listOf(
        "修复筛选标签未按中英文逗号拆分的问题。",
        "优化任务卡菜单操作后的收起行为。",
    )),
    ChangelogRelease("2.10.3", "任务卡折叠与置顶", listOf(
        "优化关键词与筛选折叠展示。",
        "新增任务置顶，同一时间仅支持一个任务。",
        "优化任务卡更多菜单。",
    )),
    ChangelogRelease("2.10.2", "界面与悬浮窗优化", listOf(
        "优化任务卡筛选折叠与规则展示。",
        "优化悬浮窗设置布局与不透明度设置。",
    )),
    ChangelogRelease("2.10.1", "组件文案优化", listOf(
        "优化自动化组件页面说明文案。",
    )),
    ChangelogRelease("2.10.0", "组件与数据优化", listOf(
        "优化自动化组件与使用说明界面。",
        "优化主题配色与悬浮窗预览。",
        "修复已投公司名单中的误识别数据。",
    )),
    ChangelogRelease("2.9.11", "组件流程优化", listOf(
        "优化自动化组件页面与编辑流程。",
        "优化海投流程步骤展示。",
    )),
    ChangelogRelease("2.9.10", "消息筛选调整", listOf(
        "优化消息日期筛选选项。",
    )),
    ChangelogRelease("2.9.9", "快捷跳转与筛选", listOf(
        "新增首页快捷跳转与日期筛选。",
        "优化待追聊列表清理与日志记录。",
    )),
    ChangelogRelease("2.9.8", "投递流程修复", listOf(
        "修复打招呼后未退出聊天页的问题。",
    )),
    ChangelogRelease("2.9.7", "追聊与悬浮窗优化", listOf(
        "优化自动追聊匹配与提示。",
        "修复悬浮窗暂停后继续投递异常的问题。",
    )),
    ChangelogRelease("2.9.0", "顺序投递与主题配色", listOf(
        "新增顺序投递、主题配色与自动化组件流程。",
        "新增已投公司名单、任务重置与悬浮窗控制。",
    )),
    ChangelogRelease("2.8.0", "颜色与交互优化", listOf(
        "优化气泡透明度与悬浮窗吸附。",
        "优化颜色选择与外观设置。",
    )),
    ChangelogRelease("2.7.0", "设置与颜色外观", listOf(
        "优化设置页，新增颜色与外观设置。",
    )),
    ChangelogRelease("2.6.0", "同步与悬浮窗优化", listOf(
        "优化消息同步与悬浮窗操作。",
    )),
    ChangelogRelease("2.5.0", "自动化组件与悬浮窗", listOf(
        "优化自动化组件流程与悬浮窗常驻。",
    )),
    ChangelogRelease("2.4.x", "同步与工具完善", listOf(
        "新增公司黑名单、变量管理与自动化组件管理。",
        "优化 BOSS直聘与智联招聘同步和投递流程。",
    )),
    ChangelogRelease("2.3.0", "首次初始化", listOf(
        "新增首次初始化与防重复投递。",
        "优化同步进度悬浮窗。",
    )),
    ChangelogRelease("2.2.0", "稳定性修复", listOf(
        "修复追聊与打招呼发送异常。",
    )),
    ChangelogRelease("2.1.0", "应用形象更新", listOf(
        "优化应用名称、图标与启动动画。",
    )),
    ChangelogRelease("2.0.0", "任务向导与筛选方案", listOf(
        "新增首次引导、任务向导与筛选方案。",
    )),
    ChangelogRelease("1.0.0", "首个版本", listOf(
        "新增账号管理、消息中心、海投与自动追聊。",
    )),
)

@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    val colors = Ios.colors
    val context = LocalContext.current
    val currentVersion = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty()
    }
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(title = "更新日志", onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "版本记录",
                fontSize = 13.sp,
                color = colors.secondary,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp),
            )
            CHANGELOG.forEach { release ->
                val isCurrent = release.version == currentVersion
                IosCard(Modifier.padding(bottom = 12.dp)) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "v${release.version}",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.text,
                            )
                            if (isCurrent) {
                                Spacer(Modifier.width(8.dp))
                                IosPill("当前版本", colors.blue)
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                release.title,
                                fontSize = 13.sp,
                                color = colors.secondary,
                                maxLines = 1,
                            )
                        }
                        release.items.forEach { item ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape)
                                        .background(if (isCurrent) colors.blue else colors.tertiary),
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    item,
                                    fontSize = 13.sp,
                                    color = colors.text.copy(alpha = 0.88f),
                                    lineHeight = 20.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
