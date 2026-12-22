package com.jobmate.app.automation

import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileNamePickerTest {

    private fun el(text: String, left: Int, top: Int, right: Int, bottom: Int) =
        UiElement(text = text, left = left, top = top, right = right, bottom = bottom, className = "android.widget.TextView")

    @Test
    fun picksBossProfileNameNextToAvatar() {
        val elements = listOf(
            el("刘玉豪", 290, 260, 560, 360),
            el("在线简历", 290, 390, 480, 440),
            el("沟通过", 100, 500, 250, 560),
            el("已开通 VIP", 75, 620, 400, 680),
            el("去续费", 860, 640, 1010, 700),
            el("常用功能", 55, 850, 300, 910),
            el("16型测评", 80, 800, 300, 850),
        )
        assertEquals("刘玉豪", ProfileNamePicker.pick(elements, 1151, 2560))
    }

    @Test
    fun picksZhaopinProfileNameNextToAvatar() {
        val elements = listOf(
            el("职场人", 40, 90, 200, 150),
            el("去招人", 220, 90, 330, 150),
            el("刘玉豪", 250, 300, 520, 400),
            el("刷新简历", 760, 300, 1000, 360),
            el("在线简历", 250, 390, 450, 440),
            el("投递", 100, 640, 170, 690),
            el("智联VIP | 今日21万人使用VIP...", 60, 610, 700, 700),
            el("去升级", 860, 640, 1000, 700),
            el("常用功能", 55, 850, 300, 910),
        )
        assertEquals("刘玉豪", ProfileNamePicker.pick(elements, 1151, 2560))
    }

    @Test
    fun returnsEmptyWhenNoCandidate() {
        val elements = listOf(el("我的", 20, 20, 200, 80), el("VIP", 60, 620, 300, 700))
        assertEquals("", ProfileNamePicker.pick(elements, 1151, 2560))
    }
}
