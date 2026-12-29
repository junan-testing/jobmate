package com.jobmate.app.core

/** 话术模板变量替换：{岗位} {姓名}。未知变量原样保留（自定义变量同名时按自定义变量替换）。 */
object TemplateRenderer {

    private val varRegex = Regex("\\{([^{}]+)\\}")

    fun render(
        template: String,
        jobTitle: String = "",
        name: String = "",
        extraVars: Map<String, String> = emptyMap(),
    ): String {
        val replaced = template.replace(varRegex) { m ->
            val key = m.groupValues[1]
            when (key) {
                "岗位" -> jobTitle
                "姓名" -> name
                else -> extraVars[key] ?: m.value
            }
        }
        return replaced.trim()
    }

    fun renderForJob(
        template: String,
        job: JobCard,
        name: String = "",
        extraVars: Map<String, String> = emptyMap(),
    ): String = render(template, job.title, name, extraVars)

    fun renderForConversation(
        template: String,
        conv: Conversation,
        name: String = "",
        extraVars: Map<String, String> = emptyMap(),
    ): String = render(template, conv.jobTitle, name, extraVars)

    /**
     * v2.23.0 存量清理：话术文本去掉已删除的内置变量 {公司} 并保持句子通顺。
     * 先处理已知句式，其余残留直接删除，最后收拾空格与标点粘连。
     */
    fun stripCompanyVariable(text: String): String {
        if (!text.contains("{公司}")) return text
        var result = text
            .replace("看到{公司}在招", "看到您在招")
            .replace("{公司}在招", "您在招")
            .replace("应聘{公司}的", "应聘")
            .replace("{公司}的", "")
            .replace("{公司}", "")
        result = result
            .replace(Regex(" {2,}"), " ")
            .replace(Regex(" +([，。！？；：、])"), "$1")
            .replace(Regex("([，。！？；：、])\\1+"), "$1")
        return result.trim()
    }
}
