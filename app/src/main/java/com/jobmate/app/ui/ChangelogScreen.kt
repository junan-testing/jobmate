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
        version = "2.9.6",
        title = "追聊搜索查找与同步数据修复",
        items = listOf(
            "BOSS直聘自动追聊改为直接使用消息页搜索框按 HR 姓名搜索，再对比公司名称确认会话；不再逐页滚动查找，也不会切换消息分类。",
            "同名 HR 必须公司名称匹配才会进入会话，避免点错联系人；没有任何消息记录的会话不再计入待追聊。",
            "BOSS直聘消息同步优先按整行文案解析姓名、公司、职位，避免按纵坐标拼接字段时发生 HR 与公司错配；会话匹配支持被截断的公司名模糊匹配。",
            "海投任务卡规则区改为三列紧凑指标（每日上限 / 投递间隔 / 跳过失败），上次运行单行展示，减少纵向长度。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.5",
        title = "追聊跳过不可见会话",
        items = listOf(
            "自动追聊时若某个会话在消息页「全部」中找不到（可能已超过平台30天可见范围或已不存在），会记录原因并跳过，继续执行后续待追聊会话，不再因前两条失败而整体中断。",
            "BOSS直聘会话查找增加到平台列表底部标记时立即停止滑动，减少无效滚动；发送消息本身连续失败才中止追聊。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.4",
        title = "追聊会话查找修复",
        items = listOf(
            "BOSS直聘自动追聊进入聊天页后不再点击任何分类标签，保持在默认「全部」分类中查找会话，避免误切到新招呼、仅沟通、有交换、有面试等分类。",
            "查找会话改用纵向手势滑动会话列表（不再使用可能命中顶部横向分类栏的滚动动作），从列表顶部向下逐页查找联系人。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.3",
        title = "追聊悬浮窗暂停与退出",
        items = listOf(
            "自动追聊启动时，悬浮窗显示“暂停追聊”和“退出追聊”按钮；点击后会停止当前追聊任务并恢复到空闲状态。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.2",
        title = "追聊流程、已投递公司名单与任务卡优化",
        items = listOf(
            "自动化组件新增“追聊流程”（BOSS直聘/智联招聘），按实际追聊步骤展示；组件编辑改为点击步骤弹出编辑弹窗，修改后页面底部出现保存按钮，退出时提醒保存。",
            "重新设计自动化组件思维导图：不可编辑的系统步骤使用透明文本样式，可编辑组件使用白底描边卡片并标注“编辑”。",
            "BOSS直聘自动追聊/发消息固定只在消息页「全部」分类中查找会话，智联同步处理，不切换其他分类。",
            "设置 → 内容新增「已投递公司名单」，汇总消息记录与投递记录中的公司，支持单项删除与一键清空；名单内公司在后续自动投递时跳过并显示提示信息。",
            "海投任务卡的关键词与筛选条件更紧凑；进度下方规则改为分组列表样式；新增单项任务重置进度为 0 的功能。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.1",
        title = "主题精简与组件流程优化",
        items = listOf(
            "「主题与配色」移除“更多颜色”分组及其入口，仅保留明暗、配色、跟随壁纸、功能图标和气泡透明度。",
            "自动化组件移除新增与删除功能；组件按实际任务执行顺序展示为思维导图，海投流程按第 1 轮、第 2 轮展示多轮流程。",
            "修改组件名称、定位方式或定位内容后，页面底部出现“保存修改”按钮；有未保存修改时返回会弹窗提醒保存。",
            "BOSS直聘自动追聊与发送消息时固定先在聊天列表「全部」分类下查找会话，不再切换其他分类。",
        ),
    ),
    ChangelogRelease(
        version = "2.9.0",
        title = "顺序投递、组件管理与主题配色",
        items = listOf(
            "海投投递顺序优化：投递成功后继续处理当前屏剩余职位，不再每投递一次就滚动到下一屏；只有当前屏职位都处理完才继续上滑。",
            "自动化组件支持新增、编辑、删除自定义组件，并按所属流程展示；同步流程与海投流程按第 1 轮、第 2 轮展示多轮任务流程。",
            "海投任务卡重新排版关键词与筛选条件，增大字号、优化标签样式和分组层次。",
            "命中公司黑名单时给出可见提示：悬浮窗/首页状态显示“已跳过黑名单公司”、弹出 Toast，并写入自动化日志与跳过计数。",
            "设置中原“颜色与外观”更名为“主题与配色”：新增浅色/深色/跟随系统、雾蓝/黛青/暮紫/松石/琥珀/石墨/自定义配色、跟随壁纸开关，以及扁平双色/极简几何/玻璃渐变三种功能图标风格；原气泡与更多颜色设置保留。",
        ),
    ),
    ChangelogRelease(
        version = "2.8.0",
        title = "颜色选择与交互优化",
        items = listOf(
            "移除气泡图标颜色设置，恢复原始图标；气泡设置新增透明度，可实时调整悬浮窗气泡的透明程度。",
            "颜色设置新增 HSV 色度图和亮度滑杆，点击或拖动即可自动生成颜色值，同时保留预设颜色与自定义颜色输入。",
            "悬浮窗未吸附边缘时，点击气泡外的屏幕区域也会自动吸附到屏幕边缘。",
            "海投任务卡的关键词与筛选条件按行对齐，统一胶囊背景并降低对比突兀感；同步精简并统一设置页、权限提示与同步相关文案。",
        ),
    ),
    ChangelogRelease(
        version = "2.7.0",
        title = "设置与颜色外观",
        items = listOf(
            "「我的」页面改名为「设置」，底部导航改用设置图标；相关引导文案同步改为「设置」。",
            "新增「设置 → 颜色与外观」：可设置悬浮窗气泡背景色、图标颜色、主题色、未选中组件底色、输入框底色和文本提示框底色，支持预设颜色、自定义颜色和恢复默认。",
            "颜色设置修改后立即生效；同时调整了搜索框和输入框的背景色来源，非选中组件、主题色和提示框颜色会同步应用。",
        ),
    ),
    ChangelogRelease(
        version = "2.6.1",
        title = "悬浮窗布局与任务卡微调",
        items = listOf(
            "悬浮窗移除气泡上的关闭按钮，贴边吸附时不再出现关闭按钮；面板只在右上角保留“收起”，退出按钮独立放在面板底部，避免与展开/收起误触。",
            "重排悬浮窗：任务列表与消息同步分成独立区域，任务列表行只负责选择，点击主按钮才执行任务；面板顶部增加拖动条，保持半透明磨砂玻璃风格。",
            "海投任务卡中的关键词和筛选条件恢复分行展示，保持紧凑的同时让两类条件更清晰。",
        ),
    ),
    ChangelogRelease(
        version = "2.6.0",
        title = "同步操作、任务卡与悬浮窗优化",
        items = listOf(
            "修正消息同步滑动方向：BOSS直聘、智联招聘保持在「全部」分类内纵向滑动到底部，不再误切到新招呼、有交换、有面试等分类；自动化组件流程按实际步骤重新排序。",
            "优化任务卡片，信息更紧凑；调整全局背景色、控件底色与提示文字颜色，避免灰底看起来像禁用状态。",
            "首页「开始找工作」下方增加提示：默认运行列表第一个任务。",
            "消息同步支持通过悬浮窗暂停或退出；悬浮窗新增可滚动任务列表，可直接选择任务执行；退出按钮移至气泡/面板右上角，面板改为半透明磨砂玻璃风格。",
        ),
    ),
    ChangelogRelease(
        version = "2.5.0",
        title = "组件流程化与悬浮窗升级",
        items = listOf(
            "自动化组件改为按招聘软件卡片切换，并按同步流程、海投流程、账号流程以步骤流程形式展示和管理；支持修改组件名称、定位方式、定位内容及恢复默认。",
            "海投任务状态改为按投递进度显示：未开始、未完成、已完成，运行中仍显示运行中。",
            "悬浮窗暂停或退出后不再返回海投助手；无障碍开启时悬浮窗常驻，空闲时可从悬浮窗开始投递或同步消息，拖动后自动吸附屏幕边缘。",
            "「设置」页面移除个人信息；账号区域只显示已启用的账号。",
            "变量管理中的「姓名」改为显示各招聘平台账号昵称；话术中的 {姓名} 使用当前平台账号昵称。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.21",
        title = "自动化组件管理",
        items = listOf(
            "新增「设置 → 自动化 → 自动化组件」：可查看、修改、恢复 BOSS直聘与智联招聘各自动化动作的组件名称、定位方式和定位内容。",
            "组件定位支持文本、文本开头、文本包含、描述和资源 ID 五种方式；保存后自动化执行时立即使用，未设置时继续使用内置备选定位。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.20",
        title = "智联会话识别与消息同步优化",
        items = listOf(
            "修复智联招聘部分会话把“15薪 · 12月8日发布”“工作地点：…”等职位信息误当公司名的问题，并清理已产生的错误公司、职位信息。",
            "优化消息同步：BOSS直聘、智联招聘只进入消息页的「全部」分类，从顶部上滑到底部读取，不再切换到其他分类；找不到「全部」分类时中止并提示。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.19",
        title = "智联公司信息同步修复",
        items = listOf(
            "修复智联招聘部分已有会话缺少公司或职位时，消息同步后仍显示“公司信息未同步”的问题，并同步更新关联投递记录。",
            "修复同名 HR 在兜底匹配时可能把不同公司的会话串在一起的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.18",
        title = "任务名称与向导优化",
        items = listOf(
            "修复编辑海投时任务名称与任务列表显示不一致的问题，任务名称可在基础设置中直接修改。",
            "精简编辑海投三步向导的说明、字段和校验文案，移除过期提示与重复信息，并统一输入框、选项和账号选择的显示样式。",
            "优化搜索框提示文字：消息页提示联系人/公司，海投页按当前子页面提示任务或投递记录。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.17",
        title = "岗位显示与页面布局优化",
        items = listOf(
            "修复岗位名称、公司名称、薪资等信息包含无法显示字符时，界面出现空白符号或乱码的问题。",
            "消息卡片新增职位薪资范围显示，同时展示公司名称和 HR 名称。",
            "优化消息页与海投页的整体布局：搜索、分类和平台筛选整理为统一控制区域，调整卡片间距与信息层级；任务卡合并展示关键词和筛选条件。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.16",
        title = "搜索与黑名单操作完善",
        items = listOf(
            "公司黑名单新增编辑、删除操作，删除前需要确认。",
            "消息页新增模糊搜索，可按联系人、公司、职位、消息内容、账号昵称和平台查找，并与分类、平台筛选叠加。",
            "任务页和投递记录页新增模糊搜索，可按任务名称、关键词、筛选条件、公司、职位、薪资、城市、状态查找。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.15",
        title = "黑名单、投递记录与平台筛选",
        items = listOf(
            "修复公司黑名单关键词不生效的问题，支持公司名称片段匹配。",
            "优化投递记录卡片，增加平台标识并调整信息层级。",
            "新增任务和投递记录的平台筛选：全部平台、BOSS直聘、智联招聘，筛选状态在切换页面后保持。",
            "优化智联招聘投递流程稳定性。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.14",
        title = "投递后停留在原职位列表",
        items = listOf(
            "修复 BOSS直聘海投每次投递成功后重新搜索关键词的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.13",
        title = "聊天发送按钮精准点击",
        items = listOf(
            "修复 BOSS直聘聊天页发送按钮无文字时无法自动发送的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.12",
        title = "打招呼发送与任务筛选展示",
        items = listOf(
            "修复 BOSS直聘和智联招聘打招呼消息只输入未发送的问题。",
            "移除编辑海投中的“套用已保存的筛选方案”入口。",
            "任务卡新增筛选条件区块，关键词与筛选条件均以标签展示。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.10",
        title = "智联招聘公司信息修复",
        items = listOf(
            "修复智联招聘部分消息中公司名称和职位显示错误的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.9",
        title = "智联招聘会话显示修复",
        items = listOf(
            "修复智联招聘部分会话公司名称为空或公司与职位错位的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.8",
        title = "智联招聘消息同步修复",
        items = listOf(
            "修复智联招聘部分长公司名会话识别异常的问题，并清理异常会话记录。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.7",
        title = "BOSS直聘同步范围修正",
        items = listOf(
            "修复 BOSS直聘消息同步重复读取多个分类、耗时长的问题，现仅同步「全部」分类。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.6",
        title = "智联招聘消息显示修复",
        items = listOf(
            "修复智联招聘部分会话公司名称显示异常的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.5",
        title = "智联招聘历史公司信息修复",
        items = listOf(
            "修复智联招聘历史会话和投递记录中公司名称错误的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.4",
        title = "智联招聘解析修复",
        items = listOf(
            "修复智联招聘职位和消息中公司名称识别错误的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.3",
        title = "智联招聘公司信息修复",
        items = listOf(
            "修复智联招聘消息同步后公司信息为空、产生重复会话的问题。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.2",
        title = "消息页平台筛选与标签",
        items = listOf(
            "优化消息卡片的平台标签，改为品牌色圆角徽标并显示账号昵称。",
            "新增消息平台筛选：全部平台、BOSS直聘、智联招聘。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.1",
        title = "全部招聘操作显示悬浮窗",
        items = listOf(
            "为投递、追聊、发送消息、消息同步、检测登录、切换账号等操作显示悬浮窗提示。",
            "优化提示信息样式，改为纯文字提示。",
        ),
    ),
    ChangelogRelease(
        version = "2.4.0",
        title = "变量、黑名单与同步完善",
        items = listOf(
            "新增变量管理，支持管理内置变量和自定义变量。",
            "新增公司黑名单功能。",
            "优化 BOSS直聘消息同步并记录历史公司信息；任务切换平台时分别保存投递进度。",
            "优化投递记录页与聊天页展示，返回后保持原页面状态。",
            "优化账号选择弹窗样式。",
        ),
    ),
    ChangelogRelease(
        version = "2.3.4",
        title = "同步进度悬浮窗",
        items = listOf(
            "同步消息时显示进度悬浮窗，同步完成后返回海投页面。",
        ),
    ),
    ChangelogRelease(
        version = "2.3.3",
        title = "编辑海投筛选方案优化",
        items = listOf(
            "优化编辑海投时筛选方案的显示逻辑。",
        ),
    ),
    ChangelogRelease(
        version = "2.3.2",
        title = "消息同步与公司记录",
        items = listOf(
            "优化 BOSS直聘消息同步并记录会话公司；未发送草稿不计入会话和待追聊。",
        ),
    ),
    ChangelogRelease(
        version = "2.3.1",
        title = "初始化提示优化",
        items = listOf(
            "优化首次初始化同步时的悬浮窗提示。",
        ),
    ),
    ChangelogRelease(
        version = "2.3.0",
        title = "首次初始化与防重复投递",
        items = listOf(
            "新增首次使用初始化同步，自动建立会话与历史公司记录。",
            "新增历史公司记录与防重复投递，支持公司名称片段匹配。",
            "新增必填项标识与校验提示，覆盖任务、账号、模板和追聊规则。",
        ),
    ),
    ChangelogRelease(
        version = "2.2.1",
        title = "更新日志与首次初始化",
        items = listOf(
            "新增更新日志页面。",
            "修复“设置-关于”说明文字与分栏内容对齐不一致的问题。",
            "优化消息同步与历史公司记录流程。",
            "新增必填项标识。",
        ),
    ),
    ChangelogRelease(
        version = "2.2.0",
        title = "稳定性与交互完善",
        items = listOf(
            "新增任务被打断后的自动恢复能力。",
            "修复打招呼消息发送后未真正送达的问题。",
            "修复未发送草稿被计入消息和待追聊的问题。",
            "新增历史投递公司去重。",
            "优化悬浮窗为贴边动态气泡，支持展开进度与暂停、继续、退出。",
            "优化编辑海投的输入框、筛选条件、话术分类和预览展示。",
        ),
    ),
    ChangelogRelease(
        version = "2.1.1",
        title = "任务卡片与操作优化",
        items = listOf(
            "优化任务卡片的平台切换和统计信息展示。",
            "优化编辑海投的筛选条件分组与步骤名称。",
            "新增打招呼话术“其他”分类。",
            "优化自动化操作速度与投递悬浮窗。",
        ),
    ),
    ChangelogRelease(
        version = "2.1.0",
        title = "海投助手全新形象",
        items = listOf(
            "应用更名为海投助手，并更换桌面图标与启动动画。",
            "新增消息分类数量角标。",
            "修复部分联系人无法从消息页打开会话的问题。",
            "优化首页任务运行时的暂停操作。",
            "优化新建/编辑海投的步骤进度条、筛选选项和话术预览。",
            "优化提示信息，移除表情符号。",
        ),
    ),
    ChangelogRelease(
        version = "2.0.0",
        title = "筛选方案与任务向导",
        items = listOf(
            "新增首次使用引导页。",
            "新增海投任务三步向导与筛选方案保存、自动设置。",
            "修复登录昵称识别、消息同步、搜索入口、筛选选项与职位列表刷新等问题。",
            "优化界面组件样式，并新增冷启动动画。",
            "优化已投职位去重。",
        ),
    ),
    ChangelogRelease(
        version = "1.0.0",
        title = "首个版本",
        items = listOf(
            "多平台账号管理：BOSS直聘、智联招聘，支持多账号登记、登录检测、账号切换、启用停用与昵称备注。",
            "统一消息中心：通知监听、手动同步会话列表、分类筛选、会话内发送消息、快捷回复、停止或恢复自动追聊。",
            "一键海投：关键词与排除词、黑名单过滤、目标数量、每日上限、随机间隔，自动投递并发送打招呼、记录结果与日志。",
            "定时追聊：按账号设置延迟、次数、间隔与每日时段，当天不重复；对方回复自动停止，支持手动追聊。",
            "支持个人姓名、话术模板、自动化日志、权限引导、浅色与深色主题和本地数据存储。",
        ),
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
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding()) {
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
