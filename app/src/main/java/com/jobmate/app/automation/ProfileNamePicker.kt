package com.jobmate.app.automation

/**
 * 从"我的"页面控件中挑出昵称：
 * 头像右侧、页面顶部区域、字号最大（控件高度最大）的那段文字。
 * BOSS直聘与智联招聘的"我的"页结构一致（头像在左，昵称在其右上，下面是在线简历等）。
 */
object ProfileNamePicker {

    private val noise = setOf(
        "我的", "求职", "简历", "消息", "职位", "设置", "收藏", "浏览", "隐私", "客服", "帮助", "意见反馈",
        "切换身份", "求职者", "BOSS直聘", "智联招聘", "在线", "简历刷新", "谁看过我", "我的简历", "求职意向",
        "账号与安全", "退出登录", "VIP", "会员", "钱包", "我的钱包", "面试", "邀约", "沟通", "投递", "已投递",
        "置顶", "推荐", "关注", "我的关注", "我的收藏", "求职状态", "薪资", "城市", "工作", "登录", "注册",
        "在线简历", "附件简历", "求职道具", "常用功能", "其他功能", "已开通", "去续费", "16型测评",
        "竞争力分析", "沟通过", "已投简历", "待面试", "AI模拟面试", "职业测评", "我的客服", "直直公益",
        "发现", "刷新简历", "简历代投", "简历优化", "求职管家", "发现更多", "简历诊断", "稍后处理", "去处理",
        "职场人", "去招人", "足迹", "首页", "感兴趣", "求职帮助", "去升级", "领礼包",
    )

    private val badFragments = listOf(
        "VIP", "vip", "开通", "续费", "升级", "权益", "刷新", "同步", "更新", "完善", "认证", "编辑",
        "查看", "更多", "下载", "登录", "注册", "设置", "查询", "立即", "免费", "特权", "活动", "客服",
        "热线", "简历", "投递", "收藏", "面试", "沟通", "活跃", "在线", "期望", "城市", "薪资", "礼包",
    )

    fun pick(elements: List<UiElement>, width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return ""
        val minTop = height * 4 / 100
        val maxTop = height * 35 / 100
        val minCenterX = width * 14 / 100
        val maxCenterX = width * 78 / 100
        val candidates = elements.filter { e ->
            val t = e.text.trim()
            val cx = (e.left + e.right) / 2
            t.isNotEmpty() &&
                t.length in 1..12 &&
                e.top in minTop..maxTop &&
                cx in minCenterX..maxCenterX &&
                t.none { it.isDigit() } &&
                t !in noise &&
                badFragments.none { t.contains(it) } &&
                !t.contains("：") && !t.contains(":")
        }
        return candidates
            .sortedWith(
                compareByDescending<UiElement> { it.bottom - it.top }
                    .thenBy { it.top }
                    .thenBy { it.left },
            )
            .firstOrNull()?.text?.trim().orEmpty()
    }
}
