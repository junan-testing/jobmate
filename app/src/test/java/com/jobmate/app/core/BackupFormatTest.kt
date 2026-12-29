package com.jobmate.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupFormatTest {

    private fun sampleTables(): Map<String, List<Map<String, Any?>>> = mapOf(
        "accounts" to listOf(
            mapOf(
                "id" to 1L, "platform" to "BOSS", "nickname" to "张三",
                "enabled" to 1L, "created_at" to 1735689600000L,
            ),
        ),
        "conversations" to listOf(
            mapOf(
                "id" to 7L, "account_id" to 1L, "hr_name" to "李\"四\"",
                "company" to "某某科技\n有限公司", "followed_on" to null,
                "last_message" to "您好，\\简历已收到\t谢谢",
            ),
        ),
        "settings" to listOf(
            mapOf("key" to "company_blacklist", "value" to "外包,培训"),
        ),
    )

    @Test
    fun roundTripPreservesTypesAndContent() {
        val json = BackupFormat.encode("2.19.0", 1735689600000L, sampleTables())
        val data = BackupFormat.decode(json)
        assertEquals("2.19.0", data.appVersion)
        assertEquals(1735689600000L, data.exportedAt)
        assertEquals(1, data.rowCount("accounts"))
        assertEquals(1L, data.tables["accounts"]!![0]["id"])
        assertEquals("张三", data.tables["accounts"]!![0]["nickname"])
        assertEquals("李\"四\"", data.tables["conversations"]!![0]["hr_name"])
        assertEquals("某某科技\n有限公司", data.tables["conversations"]!![0]["company"])
        assertNull(data.tables["conversations"]!![0]["followed_on"])
        assertEquals("您好，\\简历已收到\t谢谢", data.tables["conversations"]!![0]["last_message"])
        // 未导出的表在编码时补空数组，解码后为空
        assertEquals(0, data.rowCount("tasks"))
        assertTrue(BackupFormat.TABLES.all { it in data.tables })
    }

    @Test
    fun roundTripPreservesDoubleAndNegative() {
        val tables = mapOf(
            "settings" to listOf(mapOf("key" to "ratio", "value" to -1.5, "n" to -42L)),
        )
        val data = BackupFormat.decode(BackupFormat.encode("2.19.0", 0L, tables))
        assertEquals(-1.5, data.tables["settings"]!![0]["value"])
        assertEquals(-42L, data.tables["settings"]!![0]["n"])
    }

    @Test
    fun rejectsNonBackupJson() {
        expectBackupError("""{"format":"other","formatVersion":1,"tables":{}}""")
        expectBackupError("""{"hello":"world"}""")
        expectBackupError("""[1,2,3]""")
    }

    @Test
    fun rejectsUnsupportedFormatVersion() {
        expectBackupError(
            """{"format":"jobmate-backup","formatVersion":2,"tables":{}}""",
        )
        expectBackupError("""{"format":"jobmate-backup","tables":{}}""")
    }

    @Test
    fun rejectsMalformedJson() {
        expectBackupError("")
        expectBackupError("not json")
        expectBackupError("""{"format":"jobmate-backup","formatVersion":1,"tables":{""")
        expectBackupError("""{"format":"jobmate-backup","formatVersion":1}""")
    }

    @Test
    fun rejectsNonScalarCellValues() {
        expectBackupError(
            """{"format":"jobmate-backup","formatVersion":1,"tables":{"accounts":[{"id":{"x":1}}]}}""",
        )
        expectBackupError(
            """{"format":"jobmate-backup","formatVersion":1,"tables":{"accounts":"oops"}}""",
        )
    }

    @Test
    fun missingTablesDecodeAsEmpty() {
        val data = BackupFormat.decode(
            """{"format":"jobmate-backup","formatVersion":1,"appVersion":"2.19.0","exportedAt":5,"tables":{"accounts":[]}}""",
        )
        assertEquals(0, data.totalRows)
        assertEquals(5L, data.exportedAt)
    }

    private fun expectBackupError(json: String) {
        try {
            BackupFormat.decode(json)
            fail("应拒绝非法备份：$json")
        } catch (e: BackupFormat.BackupException) {
            assertTrue(e.message!!.isNotBlank())
        }
    }
}
