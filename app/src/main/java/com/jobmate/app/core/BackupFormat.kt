package com.jobmate.app.core

/**
 * 数据备份文件格式（纯逻辑，可单元测试，不依赖 Android/org.json）。
 *
 * 结构：
 * {
 *   "format": "jobmate-backup",
 *   "formatVersion": 1,
 *   "appVersion": "2.19.0",
 *   "exportedAt": 1735689600000,
 *   "tables": { "accounts": [ {"id":1, "platform":"BOSS", ...}, ... ], ... }
 * }
 *
 * 每行是「列名 -> 值」，值只允许整数、浮点、文本、布尔或 null，
 * 与 SQLite 列的原始类型对应，导入时原样写回并保留原始 id 以维持表间关联。
 * logs（运行日志）不在备份范围内：量大且无恢复价值，导入时也不清空现有日志。
 */
object BackupFormat {
    const val FORMAT = "jobmate-backup"
    const val FORMAT_VERSION = 1

    /** 参与备份的表，按外键依赖顺序排列（导入插入顺序；删除时逆序）。 */
    val TABLES = listOf(
        "accounts",
        "filter_profiles",
        "templates",
        "settings",
        "automation_components",
        "conversations",
        "tasks",
        "followup_rules",
        "messages",
        "applications",
        "known_companies",
        "task_account_progress",
    )

    class BackupException(message: String) : Exception(message)

    data class BackupData(
        val appVersion: String,
        val exportedAt: Long,
        /** 表名 -> 行列表；缺失的表按空表处理（导入时清空该表）。 */
        val tables: Map<String, List<Map<String, Any?>>>,
    ) {
        fun rowCount(table: String): Int = tables[table]?.size ?: 0
        val totalRows: Int get() = tables.values.sumOf { it.size }
    }

    fun encode(appVersion: String, exportedAt: Long, tables: Map<String, List<Map<String, Any?>>>): String {
        val root = linkedMapOf<String, Any?>(
            "format" to FORMAT,
            "formatVersion" to FORMAT_VERSION.toLong(),
            "appVersion" to appVersion,
            "exportedAt" to exportedAt,
            "tables" to TABLES.associateWith { tables[it] ?: emptyList() },
        )
        return JsonWriter.write(root)
    }

    /** 解析并校验备份文本；任何不合规都抛 [BackupException]，调用方不得据此改动现有数据。 */
    fun decode(text: String): BackupData {
        val root = try {
            JsonParser(text).parse()
        } catch (e: BackupException) {
            throw e
        } catch (e: Exception) {
            throw BackupException("备份文件不是有效的 JSON，无法导入")
        }
        val obj = root as? Map<*, *> ?: throw BackupException("备份文件格式不正确，无法导入")
        if (obj["format"] != FORMAT) throw BackupException("这不是海投助手的备份文件，无法导入")
        val version = (obj["formatVersion"] as? Number)?.toLong()
            ?: throw BackupException("备份文件缺少格式版本，无法导入")
        if (version != FORMAT_VERSION.toLong()) {
            throw BackupException("备份格式版本 $version 不受当前版本支持，请升级应用后再导入")
        }
        val tablesObj = obj["tables"] as? Map<*, *>
            ?: throw BackupException("备份文件缺少数据表，无法导入")
        val tables = LinkedHashMap<String, List<Map<String, Any?>>>()
        for (table in TABLES) {
            val raw = tablesObj[table] ?: continue
            val rows = raw as? List<*> ?: throw BackupException("备份中「$table」数据格式不正确，无法导入")
            tables[table] = rows.map { row ->
                val rowObj = row as? Map<*, *>
                    ?: throw BackupException("备份中「$table」数据格式不正确，无法导入")
                val out = LinkedHashMap<String, Any?>()
                for ((k, v) in rowObj) {
                    val key = k as? String
                        ?: throw BackupException("备份中「$table」数据格式不正确，无法导入")
                    when (v) {
                        null, is String, is Boolean, is Long, is Double -> out[key] = v
                        else -> throw BackupException("备份中「$table」含不支持的数据类型，无法导入")
                    }
                }
                out
            }
        }
        return BackupData(
            appVersion = obj["appVersion"] as? String ?: "",
            exportedAt = (obj["exportedAt"] as? Number)?.toLong() ?: 0L,
            tables = tables,
        )
    }
}

/** 最小 JSON 写出器：只支持 Map/List/String/Number/Boolean/null。 */
private object JsonWriter {
    fun write(value: Any?): String = StringBuilder().also { append(it, value) }.toString()

    private fun append(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is String -> appendString(sb, value)
            is Boolean -> sb.append(value.toString())
            is Long, is Int -> sb.append(value.toString())
            is Double -> {
                require(value.isFinite()) { "备份数据含非有限数值" }
                sb.append(value.toString())
            }
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    appendString(sb, k.toString())
                    sb.append(':')
                    append(sb, v)
                }
                sb.append('}')
            }
            is List<*> -> {
                sb.append('[')
                value.forEachIndexed { i, v ->
                    if (i > 0) sb.append(',')
                    append(sb, v)
                }
                sb.append(']')
            }
            else -> throw IllegalArgumentException("不支持写入备份的类型：${value.javaClass}")
        }
    }

    private fun appendString(sb: StringBuilder, s: String) {
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
    }
}

/** 最小 JSON 解析器：整数解析为 Long，带小数/指数的解析为 Double。 */
private class JsonParser(private val text: String) {
    private var pos = 0

    fun parse(): Any? {
        val v = value()
        skipWs()
        if (pos != text.length) fail()
        return v
    }

    private fun fail(): Nothing = throw BackupFormat.BackupException("备份文件不是有效的 JSON，无法导入")

    private fun skipWs() {
        while (pos < text.length && text[pos] in " \t\n\r") pos++
    }

    private fun peek(): Char {
        skipWs()
        if (pos >= text.length) fail()
        return text[pos]
    }

    private fun value(): Any? = when (peek()) {
        '{' -> obj()
        '[' -> arr()
        '"' -> string()
        't' -> literal("true", true)
        'f' -> literal("false", false)
        'n' -> literal("null", null)
        else -> number()
    }

    private fun literal(word: String, result: Any?): Any? {
        if (!text.startsWith(word, pos)) fail()
        pos += word.length
        return result
    }

    private fun obj(): Map<String, Any?> {
        pos++ // {
        val out = LinkedHashMap<String, Any?>()
        if (peek() == '}') {
            pos++
            return out
        }
        while (true) {
            if (peek() != '"') fail()
            val key = string()
            if (peek() != ':') fail()
            pos++
            out[key] = value()
            when (peek()) {
                ',' -> pos++
                '}' -> {
                    pos++
                    return out
                }
                else -> fail()
            }
        }
    }

    private fun arr(): List<Any?> {
        pos++ // [
        val out = ArrayList<Any?>()
        if (peek() == ']') {
            pos++
            return out
        }
        while (true) {
            out.add(value())
            when (peek()) {
                ',' -> pos++
                ']' -> {
                    pos++
                    return out
                }
                else -> fail()
            }
        }
    }

    private fun string(): String {
        pos++ // opening quote
        val sb = StringBuilder()
        while (true) {
            if (pos >= text.length) fail()
            val c = text[pos++]
            when (c) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (pos >= text.length) fail()
                    when (val e = text[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            if (pos + 4 > text.length) fail()
                            val hex = text.substring(pos, pos + 4)
                            val code = hex.toIntOrNull(16) ?: fail()
                            sb.append(code.toChar())
                            pos += 4
                        }
                        else -> fail()
                    }
                }
                else -> sb.append(c)
            }
        }
    }

    private fun number(): Any {
        val start = pos
        if (pos < text.length && text[pos] == '-') pos++
        var isDouble = false
        while (pos < text.length) {
            val c = text[pos]
            when {
                c.isDigit() -> pos++
                c == '.' || c == 'e' || c == 'E' || c == '+' || c == '-' -> {
                    if (c == '.' || c == 'e' || c == 'E') isDouble = true
                    pos++
                }
                else -> break
            }
        }
        if (start == pos) fail()
        val raw = text.substring(start, pos)
        return if (isDouble) {
            raw.toDoubleOrNull() ?: fail()
        } else {
            raw.toLongOrNull() ?: raw.toDoubleOrNull() ?: fail()
        }
    }
}
