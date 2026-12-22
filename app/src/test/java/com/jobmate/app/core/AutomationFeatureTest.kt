package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomationFeatureTest {
    @Test
    fun detectsZhaopinMetaAsInvalidCompany() {
        assertTrue(looksLikeZhaopinMetaInfo("15薪 · 12月8日发布"))
        assertTrue(looksLikeZhaopinMetaInfo("工作地点：光明区 · 凤凰街道"))
        assertTrue(looksLikeZhaopinMetaInfo("16-24K · 13薪"))
        assertTrue(looksLikeZhaopinMetaInfo("本科 · 5-10年"))
        assertFalse(looksLikeZhaopinMetaInfo("新华三"))
        assertFalse(looksLikeZhaopinMetaInfo("深圳市汇合"))
        assertFalse(looksLikeZhaopinMetaInfo(""))
    }

    @Test
    fun automationDefinitionsHaveUniqueKeysAndOverridesWork() {
        val keys = AutomationComponents.definitions.map { it.platform.id + "|" + it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(AutomationComponents.definitions.all { it.flow.isNotBlank() })
        assertTrue(AutomationComponents.definitions.any { it.flow == "同步流程" })
        assertTrue(AutomationComponents.definitions.any { it.flow == "海投流程" })
        assertNotNull(AutomationComponents.def(Platform.BOSS, "boss.send"))
        val override = AutomationComponentOverride(
            platform = Platform.BOSS,
            key = "boss.send",
            label = "我的发送按钮",
            type = SelectorType.TEXT_CONTAINS,
            value = "发送消息",
        )
        AutomationSelectorRegistry.update(listOf(override))
        assertEquals("我的发送按钮", AutomationSelectorRegistry.get(Platform.BOSS, "boss.send")?.label)
        AutomationSelectorRegistry.update(emptyList())
        assertEquals(null, AutomationSelectorRegistry.get(Platform.BOSS, "boss.send"))
    }
}
