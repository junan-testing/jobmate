package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HrNameSanitizerTest {
    @Test
    fun rejectsSystemAndChatLabelsAsHrNames() {
        listOf(
            "[已读]", "有交换", "您正在与张先生沟通", "有面试", "聊天记录",
            "活动通知", "软件测试", "张三等多位HR对你发起了沟通", "标记不合适的消息",
        ).forEach { sample ->
            assertEquals("", sanitizeHrName(sample))
        }
    }

    @Test
    fun keepsLikelyHrNames() {
        assertEquals("张女士", sanitizeHrName("张女士"))
        assertEquals("李先生", sanitizeHrName("李先生"))
        assertEquals("Aria", sanitizeHrName("Aria"))
        assertEquals("王经理", sanitizeHrName("王经理"))
    }
}
