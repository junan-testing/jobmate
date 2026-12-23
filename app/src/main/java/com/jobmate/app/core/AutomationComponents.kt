package com.jobmate.app.core

enum class SelectorType(val label: String) {
    TEXT("文本"),
    TEXT_STARTS_WITH("文本开头"),
    TEXT_CONTAINS("文本包含"),
    DESC("描述"),
    RES_ID("资源 ID"),
}

/** 可管理的自动化组件：一个动作对应一组定位选择器，用户可覆盖优先使用的定位。 */
data class AutomationComponentDef(
    val platform: Platform,
    val flow: String,
    val key: String,
    val label: String,
    val description: String,
    val defaultType: SelectorType,
    val defaultValue: String,
)

data class AutomationComponentOverride(
    val platform: Platform,
    val key: String,
    val label: String,
    val type: SelectorType,
    val value: String,
    val flow: String = "自定义流程",
)

object AutomationComponents {
    val definitions: List<AutomationComponentDef> = listOf(
        // BOSS直聘：同步流程（实际顺序：消息页 → 全部 → 上滑读取全部会话）
        AutomationComponentDef(Platform.BOSS, "同步流程", "boss.tab_msgs", "消息标签页", "底部消息/沟通入口", SelectorType.TEXT, "消息"),
        AutomationComponentDef(Platform.BOSS, "同步流程", "boss.all_category", "全部分类", "消息页聊天列表的分类，选择全部", SelectorType.TEXT_STARTS_WITH, "全部"),
        // BOSS直聘：海投流程（与实际执行顺序一致）
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.tab_jobs", "职位标签页", "底部职位/找工作入口", SelectorType.TEXT, "职位"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.search_entry", "搜索入口", "职位页的搜索入口", SelectorType.TEXT_STARTS_WITH, "搜索"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.search_submit", "搜索提交", "搜索页的提交按钮", SelectorType.TEXT, "搜索"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.filter_entry", "筛选入口", "职位列表筛选面板入口", SelectorType.TEXT, "筛选"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.filter_clear", "清除筛选", "清空平台上一次的筛选条件", SelectorType.TEXT, "清除"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.filter_confirm", "确认筛选", "应用筛选条件的确认按钮", SelectorType.RES_ID, "com.hpbr.bosszhipin:id/tv_confirm"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.position_title", "职位标题", "职位列表中用于扫描和点击的职位标题", SelectorType.RES_ID, "com.hpbr.bosszhipin:id/tv_position_name"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.continue_chat", "继续沟通/已沟通判断", "职位详情中已沟通时的继续沟通入口或已沟通标记", SelectorType.TEXT, "继续沟通"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.apply_now", "立即沟通/投递", "职位详情的沟通或投递按钮", SelectorType.RES_ID, "com.hpbr.bosszhipin:id/btn_action"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.dialog_ok", "弹窗确认", "投递或提示弹窗的确认按钮", SelectorType.RES_ID, "com.hpbr.bosszhipin:id/btn_confirm"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.chat_input", "聊天输入框", "聊天页文字输入框", SelectorType.RES_ID, "com.hpbr.bosszhipin:id/editText_with_scrollbar"),
        AutomationComponentDef(Platform.BOSS, "海投流程", "boss.send", "发送按钮", "聊天页发送按钮", SelectorType.TEXT, "发送"),
        // BOSS直聘：账号流程
        AutomationComponentDef(Platform.BOSS, "账号流程", "boss.tab_me", "我的标签页", "底部我的入口", SelectorType.TEXT, "我的"),
        AutomationComponentDef(Platform.BOSS, "账号流程", "boss.settings", "设置入口", "账号页设置入口", SelectorType.TEXT, "设置"),
        AutomationComponentDef(Platform.BOSS, "账号流程", "boss.switch_account", "切换账号入口", "账号切换入口", SelectorType.TEXT, "切换账号"),

        // 智联招聘：同步流程（实际顺序：消息页 → 全部 → 上滑读取全部会话）
        AutomationComponentDef(Platform.ZHAOPIN, "同步流程", "zhaopin.tab_msgs", "消息标签页", "底部消息/沟通入口", SelectorType.TEXT, "消息"),
        AutomationComponentDef(Platform.ZHAOPIN, "同步流程", "zhaopin.all_category", "全部分类", "消息页聊天列表的分类，选择全部", SelectorType.TEXT_STARTS_WITH, "全部"),
        // 智联招聘：海投流程（与实际执行顺序一致）
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.tab_jobs", "首页标签页", "底部首页/职位入口", SelectorType.TEXT, "首页"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.search_entry", "搜索入口", "职位页的搜索入口", SelectorType.TEXT_STARTS_WITH, "搜索"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.search_submit", "搜索提交", "搜索页的提交按钮", SelectorType.TEXT, "搜索"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.filter_entry", "筛选入口", "职位列表筛选面板入口", SelectorType.RES_ID, "com.zhaopin.social:id/tv_filter"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.filter_clear", "清空筛选", "清空平台上一次的筛选条件", SelectorType.TEXT, "清空"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.filter_confirm", "确认筛选", "应用筛选条件的确认按钮", SelectorType.RES_ID, "com.zhaopin.social:id/tv_kongDouble_search_filter_confirm"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.apply_now", "立即投递", "职位详情的立即投递按钮", SelectorType.TEXT, "立即投递"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.dialog_ok", "投递确认", "投递弹窗的确认按钮", SelectorType.TEXT, "确认投递"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.applied_mark", "投递成功标记", "投递成功后出现的文字标记", SelectorType.TEXT_CONTAINS, "投递成功"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.chat_entry", "沟通入口", "投递后的先聊聊/继续沟通入口", SelectorType.TEXT, "先聊聊"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.chat_input", "聊天输入框", "聊天页文字输入框", SelectorType.RES_ID, "com.zhaopin.social:id/editTextMessage"),
        AutomationComponentDef(Platform.ZHAOPIN, "海投流程", "zhaopin.send", "发送按钮", "聊天页发送按钮", SelectorType.RES_ID, "com.zhaopin.social:id/buttonSendMessage"),
        // 智联招聘：账号流程
        AutomationComponentDef(Platform.ZHAOPIN, "账号流程", "zhaopin.tab_me", "我的标签页", "底部我的入口", SelectorType.TEXT, "我的"),
        AutomationComponentDef(Platform.ZHAOPIN, "账号流程", "zhaopin.settings", "设置入口", "账号页设置入口", SelectorType.TEXT, "设置"),
        AutomationComponentDef(Platform.ZHAOPIN, "账号流程", "zhaopin.switch_account", "切换账号入口", "账号切换入口", SelectorType.TEXT, "切换账号"),
    )

    fun def(platform: Platform, key: String): AutomationComponentDef? =
        definitions.firstOrNull { it.platform == platform && it.key == key }
}

/** 全局只读内存索引，由 DataStore 在每次 reload 后刷新，供平台适配器实时读取。 */
object AutomationSelectorRegistry {
    @Volatile
    private var overrides: Map<String, AutomationComponentOverride> = emptyMap()

    fun update(list: List<AutomationComponentOverride>) {
        overrides = list.associateBy { it.platform.id + "|" + it.key }
    }

    fun get(platform: Platform, key: String): AutomationComponentOverride? =
        overrides[platform.id + "|" + key]
}
