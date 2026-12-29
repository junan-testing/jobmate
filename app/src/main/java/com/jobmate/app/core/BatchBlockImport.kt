package com.jobmate.app.core

/**
 * 屏蔽管理批量添加的纯逻辑：把粘贴的一段名单拆成单条，
 * 与已有名单及名单内部重复（不区分大小写）的条目过滤出来单独报告。
 */
object BatchBlockImport {

    data class Result(
        /** 将添加的条目（保持粘贴顺序） */
        val fresh: List<String>,
        /** 被过滤的重复条目（与已有名单重复或名单内重复，每条只报一次） */
        val duplicates: List<String>,
    )

    private val separators = Regex("[\\n\\r,，、;；]+")

    fun parse(input: String, existing: List<String>, companyList: Boolean = false): Result {
        val existingKeys = existing.map { BlockDuplicate.duplicateKey(it, companyList) }.toSet()
        val seen = mutableSetOf<String>()
        val fresh = mutableListOf<String>()
        val duplicates = mutableListOf<String>()
        val duplicateKeys = mutableSetOf<String>()
        for (part in input.split(separators)) {
            val item = part.trim()
            if (item.isEmpty()) continue
            val key = BlockDuplicate.duplicateKey(item, companyList)
            if (key in existingKeys || key in seen) {
                if (duplicateKeys.add(key)) duplicates += item
            } else {
                seen += key
                fresh += item
            }
        }
        return Result(fresh, duplicates)
    }
}
