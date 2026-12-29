package com.jobmate.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Db(context: Context) : SQLiteOpenHelper(context.applicationContext, "jobmate.db", null, 14) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE accounts(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              platform TEXT NOT NULL,
              nickname TEXT NOT NULL,
              note TEXT NOT NULL DEFAULT '',
              enabled INTEGER NOT NULL DEFAULT 1,
              device_active INTEGER NOT NULL DEFAULT 0,
              login_state TEXT NOT NULL DEFAULT 'UNKNOWN',
              created_at INTEGER NOT NULL,
              last_seen_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE conversations(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              account_id INTEGER NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
              platform TEXT NOT NULL,
              hr_name TEXT NOT NULL,
              company TEXT NOT NULL DEFAULT '',
              job_title TEXT NOT NULL DEFAULT '',
              salary TEXT NOT NULL DEFAULT '',
              last_message TEXT NOT NULL DEFAULT '',
              last_message_at INTEGER NOT NULL DEFAULT 0,
              unread INTEGER NOT NULL DEFAULT 0,
              reply_state TEXT NOT NULL DEFAULT 'WAITING_REPLY',
              followed_on TEXT,
              follow_count INTEGER NOT NULL DEFAULT 0,
              last_follow_at INTEGER NOT NULL DEFAULT 0,
              last_inbound_at INTEGER NOT NULL DEFAULT 0,
              last_outbound_at INTEGER NOT NULL DEFAULT 0,
              applied_at INTEGER NOT NULL DEFAULT 0,
              archived INTEGER NOT NULL DEFAULT 0,
              followup_excluded INTEGER NOT NULL DEFAULT 0,
              labels TEXT NOT NULL DEFAULT '',
              platform_time_text TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_conv_account ON conversations(account_id, last_message_at DESC)")
        db.execSQL(
            """
            CREATE TABLE messages(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              conversation_id INTEGER NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
              direction TEXT NOT NULL,
              content TEXT NOT NULL,
              timestamp INTEGER NOT NULL,
              source TEXT NOT NULL DEFAULT 'MANUAL'
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_msg_conv ON messages(conversation_id, timestamp)")
        db.execSQL(
            """
            CREATE TABLE applications(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              account_id INTEGER NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
              platform TEXT NOT NULL,
              job_key TEXT NOT NULL,
              company TEXT NOT NULL DEFAULT '',
              job_title TEXT NOT NULL DEFAULT '',
              salary TEXT NOT NULL DEFAULT '',
              city TEXT NOT NULL DEFAULT '',
              status TEXT NOT NULL DEFAULT 'APPLIED',
              applied_at INTEGER NOT NULL,
              greeting_sent INTEGER NOT NULL DEFAULT 1,
              conversation_id INTEGER NOT NULL DEFAULT 0,
              note TEXT NOT NULL DEFAULT '',
              UNIQUE(account_id, job_key)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_app_account ON applications(account_id, applied_at DESC)")
        db.execSQL(
            """
            CREATE TABLE tasks(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              account_id INTEGER NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
              name TEXT NOT NULL,
              keywords TEXT NOT NULL DEFAULT '',
              exclude_keywords TEXT NOT NULL DEFAULT '',
              exclude_companies TEXT NOT NULL DEFAULT '',
              tag_blacklist TEXT NOT NULL DEFAULT '',
              max_total INTEGER NOT NULL DEFAULT 30,
              daily_cap INTEGER NOT NULL DEFAULT 30,
              interval_min_ms INTEGER NOT NULL DEFAULT 8000,
              interval_max_ms INTEGER NOT NULL DEFAULT 20000,
              greeting TEXT NOT NULL DEFAULT '',
              filter_profile_id INTEGER NOT NULL DEFAULT 0,
              status TEXT NOT NULL DEFAULT 'IDLE',
              executed INTEGER NOT NULL DEFAULT 0,
              skipped INTEGER NOT NULL DEFAULT 0,
              failed INTEGER NOT NULL DEFAULT 0,
              last_run_at INTEGER NOT NULL DEFAULT 0,
              created_at INTEGER NOT NULL,
              pinned INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE followup_rules(
              account_id INTEGER PRIMARY KEY REFERENCES accounts(id) ON DELETE CASCADE,
              enabled INTEGER NOT NULL DEFAULT 1,
              delay_hours INTEGER NOT NULL DEFAULT 24,
              max_count INTEGER NOT NULL DEFAULT 3,
              min_interval_days INTEGER NOT NULL DEFAULT 1,
              start_minute INTEGER NOT NULL DEFAULT 540,
              end_minute INTEGER NOT NULL DEFAULT 1260,
              template TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE templates(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              name TEXT NOT NULL,
              scene TEXT NOT NULL,
              content TEXT NOT NULL,
              built_in INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE logs(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              ts INTEGER NOT NULL,
              level TEXT NOT NULL,
              message TEXT NOT NULL,
              account_id INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE TABLE settings(key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        createFilterProfiles(db)
        createKnownCompanies(db)
        createTaskAccountProgress(db)
        createAutomationComponents(db)
    }

    private fun createFilterProfiles(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE filter_profiles(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              name TEXT NOT NULL,
              platform TEXT NOT NULL,
              city TEXT NOT NULL DEFAULT '',
              salary_min_k INTEGER NOT NULL DEFAULT 0,
              salary_max_k INTEGER NOT NULL DEFAULT 0,
              experience TEXT NOT NULL DEFAULT '',
              education TEXT NOT NULL DEFAULT '',
              company_size TEXT NOT NULL DEFAULT '',
              company_nature TEXT NOT NULL DEFAULT '',
              industry TEXT NOT NULL DEFAULT '',
              job_type TEXT NOT NULL DEFAULT '',
              extra TEXT NOT NULL DEFAULT '',
              salary_label TEXT NOT NULL DEFAULT '',
              hot_filter TEXT NOT NULL DEFAULT '',
              financing TEXT NOT NULL DEFAULT '',
              publish_date TEXT NOT NULL DEFAULT '',
              active_status TEXT NOT NULL DEFAULT '',
              extra_tags TEXT NOT NULL DEFAULT '',
              created_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
    }

    private fun createTaskAccountProgress(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS task_account_progress(
              task_id INTEGER NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
              account_id INTEGER NOT NULL,
              executed INTEGER NOT NULL DEFAULT 0,
              skipped INTEGER NOT NULL DEFAULT 0,
              failed INTEGER NOT NULL DEFAULT 0,
              last_run_at INTEGER NOT NULL DEFAULT 0,
              status TEXT NOT NULL DEFAULT 'IDLE',
              updated_at INTEGER NOT NULL DEFAULT 0,
              PRIMARY KEY(task_id, account_id)
            )
            """.trimIndent(),
        )
    }

    private fun createAutomationComponents(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS automation_components(
              platform TEXT NOT NULL,
              key TEXT NOT NULL,
              label TEXT NOT NULL,
              selector_type TEXT NOT NULL,
              selector_value TEXT NOT NULL,
              flow TEXT NOT NULL DEFAULT '自定义流程',
              updated_at INTEGER NOT NULL DEFAULT 0,
              PRIMARY KEY(platform, key)
            )
            """.trimIndent(),
        )
    }

    private fun createKnownCompanies(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS known_companies(
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              account_id INTEGER NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
              platform TEXT NOT NULL DEFAULT '',
              company TEXT NOT NULL,
              source TEXT NOT NULL DEFAULT 'messages',
              created_at INTEGER NOT NULL DEFAULT 0,
              UNIQUE(account_id, company)
            )
            """.trimIndent(),
        )
    }

    private fun ensureConversationSalary(db: SQLiteDatabase) {
        val hasSalary = db.rawQuery("PRAGMA table_info(conversations)", null).use { c ->
            var found = false
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) if (c.getString(nameIdx) == "salary") found = true
            found
        }
        if (!hasSalary) db.execSQL("ALTER TABLE conversations ADD COLUMN salary TEXT NOT NULL DEFAULT ''")
    }

    private fun backfillConversationSalary(db: SQLiteDatabase) {
        runCatching {
            db.execSQL(
                """
                UPDATE conversations SET salary = COALESCE(
                    (SELECT a.salary FROM applications a
                     WHERE a.conversation_id = conversations.id AND a.salary <> ''
                     ORDER BY a.applied_at DESC LIMIT 1), ''
                ) WHERE salary = ''
                """.trimIndent(),
            )
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 7) {
            ensureConversationSalary(db)
            backfillConversationSalary(db)
        }
        if (oldVersion < 8) createAutomationComponents(db)
        if (oldVersion < 9) ensureAutomationComponentFlow(db)
        if (oldVersion < 11) ensureConversationFollowUpExcluded(db)
        if (oldVersion < 12) ensureTaskPinned(db)
        if (oldVersion < 13) ensureTaskTagBlacklist(db)
        if (oldVersion < 14) ensureConversationPlatformTimeText(db)
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN filter_profile_id INTEGER NOT NULL DEFAULT 0")
            createFilterProfiles(db)
            createKnownCompanies(db)
            createTaskAccountProgress(db)
            return
        }
        // v2 → v4：按实际列名补齐（重复执行也安全）
        val columns = db.rawQuery("PRAGMA table_info(filter_profiles)", null).use { c ->
            val out = HashSet<String>()
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) out.add(c.getString(nameIdx))
            out
        }
        val wanted = linkedMapOf(
            "financing" to "TEXT NOT NULL DEFAULT ''",
            "publish_date" to "TEXT NOT NULL DEFAULT ''",
            "salary_label" to "TEXT NOT NULL DEFAULT ''",
            "hot_filter" to "TEXT NOT NULL DEFAULT ''",
            "active_status" to "TEXT NOT NULL DEFAULT ''",
            "extra_tags" to "TEXT NOT NULL DEFAULT ''",
        )
        for ((col, def) in wanted) {
            if (col !in columns) db.execSQL("ALTER TABLE filter_profiles ADD COLUMN $col $def")
        }
        if (oldVersion < 5) createKnownCompanies(db)
        if (oldVersion < 6) createTaskAccountProgress(db)
        if (oldVersion < 10) backfillKnownCompanies(db)
    }

    /** 把历史投递记录中的公司补进“已投递公司名单”，便于统一查看与清空。 */
    private fun backfillKnownCompanies(db: SQLiteDatabase) {
        runCatching {
            db.execSQL(
                """
                INSERT OR IGNORE INTO known_companies(account_id, platform, company, source, created_at)
                SELECT account_id, platform, LOWER(TRIM(company)), 'applied', MAX(applied_at)
                FROM applications
                WHERE TRIM(company) <> ''
                GROUP BY account_id, platform, LOWER(TRIM(company))
                """.trimIndent(),
            )
        }
    }

    private fun ensureAutomationComponentFlow(db: SQLiteDatabase) {
        val hasFlow = db.rawQuery("PRAGMA table_info(automation_components)", null).use { c ->
            var found = false
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == "flow") found = true
            }
            found
        }
        if (!hasFlow) {
            db.execSQL("ALTER TABLE automation_components ADD COLUMN flow TEXT NOT NULL DEFAULT '自定义流程'")
        }
    }

    private fun ensureConversationFollowUpExcluded(db: SQLiteDatabase) {
        val hasColumn = db.rawQuery("PRAGMA table_info(conversations)", null).use { c ->
            var found = false
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == "followup_excluded") found = true
            }
            found
        }
        if (!hasColumn) {
            db.execSQL("ALTER TABLE conversations ADD COLUMN followup_excluded INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun ensureTaskPinned(db: SQLiteDatabase) {
        val hasColumn = db.rawQuery("PRAGMA table_info(tasks)", null).use { c ->
            var found = false
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == "pinned") found = true
            }
            found
        }
        if (!hasColumn) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun ensureTaskTagBlacklist(db: SQLiteDatabase) {
        val hasColumn = db.rawQuery("PRAGMA table_info(tasks)", null).use { c ->
            var found = false
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == "tag_blacklist") found = true
            }
            found
        }
        if (!hasColumn) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN tag_blacklist TEXT NOT NULL DEFAULT ''")
        }
    }

    private fun ensureConversationPlatformTimeText(db: SQLiteDatabase) {
        val hasColumn = db.rawQuery("PRAGMA table_info(conversations)", null).use { c ->
            var found = false
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0 && c.getString(nameIdx) == "platform_time_text") found = true
            }
            found
        }
        if (!hasColumn) {
            db.execSQL("ALTER TABLE conversations ADD COLUMN platform_time_text TEXT NOT NULL DEFAULT ''")
        }
    }
}
