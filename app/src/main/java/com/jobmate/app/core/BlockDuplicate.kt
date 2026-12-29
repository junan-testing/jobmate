package com.jobmate.app.core

/**
 * 屏蔽管理单个添加与编辑改名的重复判定、提示文案。
 *
 * 判定口径与现有存储去重保持一致：普通词条忽略首尾空格和大小写；
 * 公司名还忽略连续空白差异与末尾截断省略号，避免界面提示与实际写入结果不一致。
 */
object BlockDuplicate {

    /** 返回名单中与候选条目重复的已有条目；不重复时返回 null。 */
    fun findExisting(
        candidate: String,
        existing: List<String>,
        companyList: Boolean = false,
    ): String? {
        val candidateKey = duplicateKey(candidate, companyList)
        if (candidateKey.isEmpty()) return null
        return existing.firstOrNull { duplicateKey(it, companyList) == candidateKey }
    }

    /**
     * 编辑改名时，返回将被合并到的其他已有条目。
     * 改成自身的大小写、空白或省略号变体不算重复合并。
     */
    fun findRenameDuplicate(
        candidate: String,
        existing: List<String>,
        old: String,
        companyList: Boolean = false,
    ): String? {
        val candidateKey = duplicateKey(candidate, companyList)
        val oldKey = duplicateKey(old, companyList)
        if (candidateKey.isEmpty() || candidateKey == oldKey) return null
        return existing.firstOrNull {
            val key = duplicateKey(it, companyList)
            key != oldKey && key == candidateKey
        }
    }

    fun toast(listName: String, candidate: String, existing: String): String {
        val input = candidate.trim()
        val saved = existing.trim()
        return if (input == saved) {
            "「$saved」已在${listName}中，未重复添加"
        } else {
            "「$input」与${listName}中的「$saved」重复，未重复添加"
        }
    }

    fun log(listName: String, candidate: String, existing: String): String {
        val input = candidate.trim()
        val saved = existing.trim()
        return if (input == saved) {
            "单个添加$listName：过滤已存在「$saved」"
        } else {
            "单个添加$listName：过滤重复「$input」（已有「$saved」）"
        }
    }

    fun mergeToast(existing: String, old: String): String =
        "「${existing.trim()}」已存在，已合并，原「${old.trim()}」已移除"

    fun mergeLog(listName: String, old: String, existing: String): String =
        "编辑$listName：改名重复，已合并「${old.trim()}」到「${existing.trim()}」，原条目已移除"

    /** 单个添加与批量添加共用的重复判定键，确保预览、提示与实际写入一致。 */
    fun duplicateKey(value: String, companyList: Boolean = false): String {
        val normalized = value.trim().lowercase()
        if (!companyList) return normalized
        return normalized
            .replace(Regex("\\s+"), " ")
            .removeSuffix("...")
            .removeSuffix("…")
            .trim()
    }
}
