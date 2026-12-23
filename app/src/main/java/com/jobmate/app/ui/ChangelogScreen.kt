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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
    ChangelogRelease(
        version = "2.12.0",
        title = "首页、设置与招聘账号重构",
        items = listOf(
            "首页改为极简专注布局，突出今日投递和主要操作。",
            "设置页重新分组与命名，招聘账号改为分组卡片和居中编辑弹窗。",
            "首页、设置、招聘账号及底部导航统一使用 IconPark 双色图标。",
            "所有开关按钮的开启颜色统一跟随主题强调色。",
        ),
    ),
    ChangelogRelease(
        version = "2.11.0",
        title = "首次引导与关于页",
        items = listOf(
            "使用说明新增四步自动引导，支持逐项权限设置与操作演示。",
            "新增数据与隐私页面，详细说明本地存储、权限用途与删除方式。",
            "新增关于海投助手页面，提供版本、开源许可与 Gitee 入口。",
        ),
    ),
    ChangelogRelease(
        version = "2.10.4",
        title = "筛选标签拆分",
        items = listOf(
            "筛选标签按中英文逗号自动拆分并显示为独立标签。",
            "任务卡更多菜单中的置顶、重置、删除操作完成后自动收起。",
        ),
    ),
    ChangelogRelease(
        version = "2.10.3",
        title = "任务卡折叠与置顶",
        items = listOf(
            "关键词与筛选合并为一个折叠区，使用箭头图标切换。",
            "新增任务置顶，同一时间仅置顶一个任务。",
            "置顶、重置、删除收纳到更多菜单。",
        ),
    ),
    ChangelogRelease(
        version = "2.10.2",
        title = "界面与悬浮窗优化",
        items = listOf(
            "任务卡关键词与筛选条件支持摘要折叠，展开采用侧栏分组。",
            "任务规则改为极简分隔样式。",
            "悬浮窗设置改为双卡布局，新增面板不透明度与面板预览。",
        ),
    ),
    ChangelogRelease(
        version = "2.10.1",
        title = "自动化组件文案精简",
        items = listOf(
            "移除自动化组件页面多余的说明与步骤数量文字。",
        ),
    ),
    ChangelogRelease(
        version = "2.10.0",
        title = "组件、主题与数据优化",
        items = listOf(
            "优化自动化组件说明、流程分隔与图标样式，修复底部内容遮挡。",
            "配色自定义改为渐变色相面板，悬浮窗新增气泡预览。",
            "清理已投公司名单中的薪资和聊天记录误识别数据。",
            "使用说明改版，任务规则信息层级优化。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.11",
        title = "自动化组件流程与界面优化",
        items = listOf(
            "海投流程按第 1 轮与第 2 轮起两列展示，后续轮次不再重复搜索步骤。",
            "修正账号和追聊流程展示，步骤统一编号。",
            "重新设计自动化组件页面与编辑弹窗，设置入口更换图标。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.10",
        title = "消息日期筛选调整",
        items = listOf(
            "今日追聊不显示日期筛选。",
            "待追聊日期筛选移除近30天选项。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.9",
        title = "快捷跳转与日期筛选",
        items = listOf(
            "首页统计卡片支持点击跳转，投递记录与消息新增日期筛选。",
            "找不到对应 HR/公司的会话自动移出待追聊，并记录日志。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.8",
        title = "投递流程修复",
        items = listOf("修复打招呼后未自动退出聊天页的问题。"),
    ),
    ChangelogRelease(
        version = "2.9.7",
        title = "追聊提示与界面优化",
        items = listOf(
            "自动追聊改用姓名 + 公司搜索匹配。",
            "追聊跳过或核对不通过时给出提示。",
            "修复悬浮窗暂停后继续投递异常暂停的问题。",
            "更新日志精简，任务卡更紧凑。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.0",
        title = "顺序投递与主题配色",
        items = listOf(
            "海投顺序投递、主题配色与自动化组件流程。",
            "已投递公司名单、追聊悬浮窗控制、任务重置。",
        ),
    ),
    ChangelogRelease(
        version = "2.8.0",
        title = "颜色与交互优化",
        items = listOf("气泡透明度、HSV 色盘与悬浮窗吸附优化。"),
    ),
    ChangelogRelease(
        version = "2.7.0",
        title = "设置与颜色外观",
        items = listOf("「我的」改为「设置」，新增颜色与外观设置。"),
    ),
    ChangelogRelease(
        version = "2.6.0",
        title = "同步与悬浮窗优化",
        items = listOf("消息同步与悬浮窗升级，支持暂停、退出和任务列表。"),
    ),
    ChangelogRelease(
        version = "2.5.0",
        title = "自动化组件流程化",
        items = listOf("自动化组件按流程展示，悬浮窗支持常驻与贴边吸附。"),
    ),
    ChangelogRelease(
        version = "2.4.x",
        title = "同步与工具完善",
        items = listOf(
            "完善 BOSS/智联 同步、公司识别与投递流程。",
            "新增黑名单、变量管理与自动化组件管理。",
        ),
    ),
    ChangelogRelease(
        version = "2.3.0",
        title = "首次初始化与防重复投递",
        items = listOf("首次初始化、历史公司防重复投递与同步进度悬浮窗。"),
    ),
    ChangelogRelease(
        version = "2.2.0",
        title = "稳定性与交互完善",
        items = listOf("修复追聊、打招呼发送与会话匹配。"),
    ),
    ChangelogRelease(
        version = "2.1.0",
        title = "海投助手全新形象",
        items = listOf("更名为海投助手，启用新图标与启动动画。"),
    ),
    ChangelogRelease(
        version = "2.0.0",
        title = "筛选方案与任务向导",
        items = listOf("首次引导、三步任务向导与筛选方案。"),
    ),
    ChangelogRelease(
        version = "1.0.0",
        title = "首个版本",
        items = listOf("账号管理、消息中心、海投与自动追聊。"),
    ),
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
