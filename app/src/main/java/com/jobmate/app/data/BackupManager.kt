package com.jobmate.app.data

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.jobmate.app.core.BackupFormat

/**
 * 备份的数据库读写：导出读全部业务表，导入在单个事务内覆盖。
 * logs（运行日志）不导出、导入时也不清空，理由见 BackupFormat 说明。
 */
internal object BackupManager {

    fun exportJson(db: SQLiteDatabase, appVersion: String, exportedAt: Long): String {
        val tables = BackupFormat.TABLES.associateWith { table -> readTable(db, table) }
        return BackupFormat.encode(appVersion, exportedAt, tables)
    }

    private fun readTable(db: SQLiteDatabase, table: String): List<Map<String, Any?>> {
        val rows = ArrayList<Map<String, Any?>>()
        db.rawQuery("SELECT * FROM $table", null).use { c ->
            val names = c.columnNames
            while (c.moveToNext()) {
                val row = LinkedHashMap<String, Any?>()
                for (i in names.indices) {
                    row[names[i]] = when (c.getType(i)) {
                        Cursor.FIELD_TYPE_NULL -> null
                        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                        Cursor.FIELD_TYPE_BLOB -> c.getBlob(i).decodeToString()
                        else -> c.getString(i)
                    }
                }
                rows.add(row)
            }
        }
        return rows
    }

    /**
     * 事务内覆盖导入：逆外键顺序清空、按外键顺序插入并保留原始 id。
     * 任一步失败抛异常并回滚，现有数据不受影响。
     * 备份中未知列忽略（兼容旧版本备份），缺失表按空表清空。
     */
    fun importData(db: SQLiteDatabase, data: BackupFormat.BackupData) {
        db.beginTransaction()
        try {
            for (table in BackupFormat.TABLES.asReversed()) {
                db.delete(table, null, null)
            }
            for (table in BackupFormat.TABLES) {
                val columns = tableColumns(db, table)
                for (row in data.tables[table].orEmpty()) {
                    val values = ContentValues()
                    for ((key, value) in row) {
                        if (key !in columns) continue
                        when (value) {
                            null -> values.putNull(key)
                            is Long -> values.put(key, value)
                            is Double -> values.put(key, value)
                            is Boolean -> values.put(key, if (value) 1L else 0L)
                            is String -> values.put(key, value)
                            else -> throw BackupFormat.BackupException(
                                "备份中「$table」含不支持的数据类型，无法导入",
                            )
                        }
                    }
                    if (values.size() == 0) continue
                    val id = db.insertOrThrow(table, null, values)
                    check(id >= 0) { "导入「$table」失败" }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val out = HashSet<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) out.add(c.getString(nameIdx))
        }
        return out
    }
}
