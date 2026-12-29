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
    ChangelogRelease("2.26.2", "重复添加可保存", listOf(
        "屏蔽公司、岗位屏蔽词、标签黑名单单个添加重复时，可以保存并关闭弹窗，不会新增重复条目。",
        "编辑改名成已有条目时，会合并到已有条目，并提示原条目已移除。",
    )),
    ChangelogRelease("2.26.1", "单个添加重复过滤", listOf(
        "屏蔽公司、岗位屏蔽词、标签黑名单单个添加时，已有条目会自动过滤，不再重复添加。",
        "重复时会提示具体条目，并把过滤记录写进日志。",
    )),
    ChangelogRelease("2.26.0", "屏蔽管理批量添加", listOf(
        "屏蔽公司、岗位屏蔽词、标签黑名单三页右上角 + 新增批量添加：粘贴一段名单，换行、逗号、顿号、分号自动拆分。",
        "已有的名单会自动过滤，添加前可预览将添加和被过滤的条目，过滤明细记入日志。",
        "屏蔽管理三页说明更简洁，示例图保留。",
    )),
    ChangelogRelease("2.25.4", "修复进入闪退", listOf(
        "修复上一版进入 App 闪退的问题，投递、暂停、筛选与继续投递的修复均保留。",
    )),
    ChangelogRelease("2.25.3", "投递更稳、暂停更及时", listOf(
        "投递中遇到页面异常会先自动恢复重试，不再直接终止；实在恢复不了会暂停并提示原因。",
        "点暂停后更快停下，暂停后不会再多发送一条打招呼或追聊。",
        "设置筛选条件时，页面到顶/到底后不再继续无谓滑动。",
        "继续投递时搜索词会确认真正填入搜索框，不再没输入就重回职位页。",
    )),
    ChangelogRelease("2.25.2", "修复同步时间显示", listOf(
        "修复 BOSS 消息同步后部分旧会话时间显示成同步时刻的问题，现在会正确显示平台列表上的时间（如「昨天」「周一」）。",
        "同步时没读到平台时间的会话，保留之前已存的日期，不再被同步时刻覆盖。",
    )),
    ChangelogRelease("2.25.1", "同步日期原样显示、屏蔽页图标", listOf(
        "消息同步把平台列表显示的日期原文（如「昨天」「周一」「12月25日」）一并存下，消息列表原样显示，不再自己改格式。",
        "屏蔽管理三页每行的编辑、删除换成图标按钮，操作方式不变。",
    )),
    ChangelogRelease("2.25.0", "同步带日期、变量可拖拽排序", listOf(
        "消息同步带上数据日期：平台列表显示的昨天、周几、月日等时间会换算成消息日期，列表排序和日期显示更准。",
        "屏蔽管理三页删掉每条词条下方的提示文字，说明和示例图保留。",
        "使用说明的操作演示换成手机框动画：页面切换、点击波纹和步骤说明循环播放。",
        "话术变量可长按左侧图标拖拽调整顺序（仅限同类内），自定义变量可搜索；内置变量去掉右侧展开图标。",
        "追聊模板「二次追聊」改名为「自定义」，追聊内容默认为空，自己填写或点选模板。",
        "追聊设置插入变量分自动化变量与自定义变量两组，横向滑动点选插入光标处；自定义变量可点「更多」搜索全部。",
    )),
    ChangelogRelease("2.24.2", "修复启动闪退", listOf(
        "修复 2.24.0/2.24.1 安装后打开闪退的问题（打包依赖版本不一致），功能与数据不变，覆盖安装即可。",
    )),
    ChangelogRelease("2.24.1", "修复启动闪退", listOf(
        "修复 2.24.0 安装后打开闪退的问题（打包漏带组件），功能与数据不变，覆盖安装即可。",
    )),
    ChangelogRelease("2.24.0", "屏蔽管理拆页", listOf(
        "屏蔽公司、岗位屏蔽词、标签黑名单拆成各自独立页面：「屏蔽管理」进去先选模块，每页顶部可搜索名单。",
        "每页附说明和职位卡片示例示意，标出检查的位置：公司名称、职位名称与详情文字、卡片标签行。名单与屏蔽规则不变。",
    )),
    ChangelogRelease("2.23.0", "职位搜索关键词改单关键词", listOf(
        "「职位搜索关键词」只填一个：去掉多关键词依次搜索，任务只按这一个关键词搜索投递；旧任务填了多个的只搜第一个。不填则浏览平台推荐职位。",
        "话术变量删除 {公司}：预置话术不再报公司全称，已存模板、任务话术和追聊话术里的 {公司} 已自动清理并改通顺；可用变量只剩 {岗位} {姓名}。",
    )),
    ChangelogRelease("2.22.0", "屏蔽管理合并一页", listOf(
        "屏蔽公司、岗位屏蔽词、标签黑名单合并为「设置 → 话术与名单 → 屏蔽管理」一页管理，三个分区统一增删改；名单内容与屏蔽规则不变。",
    )),
    ChangelogRelease("2.21.0", "屏蔽词与标签黑名单全局共用", listOf(
        "「岗位屏蔽词」与「标签黑名单」改为全局共用管理：在「设置 → 话术与名单」统一增删改，所有海投任务与两个平台共用，不再每个任务单独填写；旧任务里已填的值已自动合并迁入。",
        "新建/编辑海投第一步删除「岗位屏蔽词」「标签黑名单」输入框。",
        "筛选多选中「不限」与具体选项互斥：选具体项自动取消「不限」，选「不限」清空具体项。",
        "修正职位标签定位：标签只取卡片标签行的小标签（一行最多 5 个），HR、地点与公司融资/规模信息不再误入标签，标签黑名单查得更准。",
    )),
    ChangelogRelease("2.20.0", "屏蔽词、标签黑名单与暂停提速", listOf(
        "新建/编辑海投第一步新增「岗位屏蔽词」与「标签黑名单」：职位名称、公司、标签或职位详情含屏蔽词时跳过并提示，卡片标签命中黑名单时跳过并提示。",
        "悬浮窗点暂停响应更快：立即显示「正在暂停…」，并在点职位、投递、发送话术前中止，不再多走几步。",
        "修复页面恢复后重复逐屏下拉；浏览职位列表时悬浮窗显示当前屏数，整屏跳过会在日志汇总原因。",
        "筛选条件除薪资与活跃状态外改多选；删除「其他标签」输入框；「职位关键词」改名「职位搜索关键词」。",
    )),
    ChangelogRelease("2.19.0", "数据备份导出/导入", listOf(
        "「我的 → 数据与隐私」新增导出备份与导入备份：账号、任务、会话、投递记录、已投公司、屏蔽公司、话术与设置可打包为一个文件保存，卸载或换机后导入即可恢复（运行日志不备份）。",
        "导入前会校验文件并弹窗确认，导入失败不会破坏现有数据。",
    )),
    ChangelogRelease("2.18.1", "权限横幅跳转修复", listOf(
        "首页提示「消息读取权限未开启」时，点击横幅改为打开系统通知使用权设置，不再误跳无障碍设置。",
    )),
    ChangelogRelease("2.18.0", "任务投递上限合并", listOf(
        "「总投递数」与「每日上限」合并为「任务投递上限」，表示本任务实际投递的简历份数，旧任务取两个旧值的较小值。",
        "重置任务进度后可立即重新投递，不再受账号今日投递记录影响。",
    )),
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
