package com.jobmate.app.core

/**
 * 清理提示文字里的表情符号（emoji）与多余空白，避免提示信息中出现表情图标。
 */
private val EMOJI_REGEX = Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\u2600-\\u27BF\\u2B00-\\u2BFF\\uFE0F\\u200D\\u20E3]")

fun cleanTipText(text: String): String =
    text.replace(EMOJI_REGEX, "").replace(Regex(" {2,}"), " ").trim()


/**
 * 清理岗位/公司/薪资等信息的不可显示字符：
 * 控制字符、格式字符、私有区字符、未分配字符以及无法渲染的符号（如 U+FFFC、emoji 等）。
 * 保留中文、英文、数字及常见标点（· / + - （） 等）。
 */
fun sanitizeJobText(text: String): String {
    if (text.isEmpty()) return ""
    val sb = StringBuilder()
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        i += Character.charCount(cp)
        val type = Character.getType(cp)
        val variation = cp in 0xFE00..0xFE0F
        if (cp == 0xFFFC || cp == 0xFFFD || variation) continue
        if (type == Character.CONTROL.toInt() || type == Character.FORMAT.toInt() ||
            type == Character.PRIVATE_USE.toInt() || type == Character.SURROGATE.toInt() ||
            type == Character.UNASSIGNED.toInt() || type == Character.OTHER_SYMBOL.toInt()
        ) continue
        sb.appendCodePoint(cp)
    }
    return sb.toString().replace(Regex("\\s+"), " ").trim()
}
