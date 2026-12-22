package com.jobmate.app.core

/** 话术模板变量替换：{岗位} {公司} {姓名}。未知变量原样保留。 */
object TemplateRenderer {

    private val varRegex = Regex("\\{([^{}]+)\\}")

    fun render(
        template: String,
        jobTitle: String = "",
        company: String = "",
        name: String = "",
        extraVars: Map<String, String> = emptyMap(),
    ): String {
        val replaced = template.replace(varRegex) { m ->
            val key = m.groupValues[1]
            when (key) {
                "岗位" -> jobTitle
                "公司" -> company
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
    ): String = render(template, job.title, job.company, name, extraVars)

    fun renderForConversation(
        template: String,
        conv: Conversation,
        name: String = "",
        extraVars: Map<String, String> = emptyMap(),
    ): String = render(template, conv.jobTitle, conv.company, name, extraVars)
}
