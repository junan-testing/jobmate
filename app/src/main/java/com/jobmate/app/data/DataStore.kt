package com.jobmate.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.jobmate.app.core.Account
import com.jobmate.app.core.ApplicationRecord
import com.jobmate.app.core.ApplyStatus
import com.jobmate.app.core.AutomationComponentOverride
import com.jobmate.app.core.AutomationSelectorRegistry
import com.jobmate.app.core.AppThemeConfig
import com.jobmate.app.core.AppThemeMode
import com.jobmate.app.core.AppIconStyle
import com.jobmate.app.core.Conversation
import com.jobmate.app.core.Direction
import com.jobmate.app.core.FollowUpPolicy
import com.jobmate.app.core.FollowUpRule
import com.jobmate.app.core.FilterProfile
import com.jobmate.app.core.JobCard
import com.jobmate.app.core.JobFilter
import com.jobmate.app.core.KnownCompany
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.LogEntry
import com.jobmate.app.core.LoginState
import com.jobmate.app.core.LoopMath
import com.jobmate.app.core.Message
import com.jobmate.app.core.Platform
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.core.sanitizeCompanyName
import com.jobmate.app.core.sanitizeHrName
import com.jobmate.app.core.companyMatchesKeyword
import com.jobmate.app.core.looksLikeZhaopinMetaInfo
import com.jobmate.app.core.isDraftPreview
import com.jobmate.app.core.ReplyState
import com.jobmate.app.core.ScannedConversation
import com.jobmate.app.core.SyncMergePolicy
import com.jobmate.app.core.SelectorType
import com.jobmate.app.core.Task
import com.jobmate.app.core.TaskStatus
import com.jobmate.app.core.Template
import com.jobmate.app.core.TemplateRenderer
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.core.VariableOrder
import com.jobmate.app.core.ThemeColorSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DataStore(context: Context) {

    private val helper = Db(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _data = MutableStateFlow(LoadedData())
    val data: StateFlow<LoadedData> = _data.asStateFlow()

    init {
        scope.launch {
            seedDefaults()
            cleanupInvalidCompanyData()
            reload()
        }
    }

    // ---------------------------------------------------------------------
    // 读取快照
    // ---------------------------------------------------------------------

    suspend fun reload() = withContext(Dispatchers.IO) {
        migrateGlobalBlockLists()
        migrateStripCompanyVariable()
        migrateRenameFollowUpTemplate()
        val db = helper.readableDatabase
        val now = System.currentTimeMillis()
        val accounts = db.rawQuery("SELECT * FROM accounts ORDER BY platform, id", null).use { c ->
            buildList { while (c.moveToNext()) add(readAccount(c)) }
        }
        val conversations = db.rawQuery("SELECT * FROM conversations ORDER BY last_message_at DESC, id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(readConversation(c)) }
        }
        val tasks = db.rawQuery("SELECT * FROM tasks ORDER BY pinned DESC, id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(readTask(c)) }
        }
        val applications = db.rawQuery("SELECT * FROM applications ORDER BY applied_at DESC, id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(readApplication(c)) }
        }
        val templates = db.rawQuery("SELECT * FROM templates ORDER BY scene, id", null).use { c ->
            buildList { while (c.moveToNext()) add(readTemplate(c)) }
        }
        val rules = db.rawQuery("SELECT * FROM followup_rules", null).use { c ->
            buildMap { while (c.moveToNext()) { val r = readRule(c); put(r.accountId, r) } }
        }
        val filterProfiles = db.rawQuery("SELECT * FROM filter_profiles ORDER BY id DESC", null).use { c ->
            buildList { while (c.moveToNext()) add(readFilterProfile(c)) }
        }
        val logs = db.rawQuery("SELECT * FROM logs ORDER BY id DESC LIMIT 200", null).use { c ->
            buildList { while (c.moveToNext()) add(readLog(c)) }
        }
        val todayStart = LoopMath.todayStart(now)
        val appliedByAccount = db.rawQuery(
            "SELECT account_id, COUNT(*) FROM applications WHERE applied_at >= ? GROUP BY account_id",
            arrayOf(todayStart.toString()),
        ).use { c ->
            buildMap { while (c.moveToNext()) put(c.getLong(0), c.getInt(1)) }
        }
        val todayKey = FollowUpPolicy.dayKey(now)
        val todayFollowUps = conversations.count { it.followedOn == todayKey }
        val unread = conversations.sumOf { it.unread }
        val pending = FollowUpPolicy.pendingCount(conversations, rules, now)
        val autoFollow = getSetting(db, KEY_AUTO_FOLLOW, "1") != "0"
        val myName = getSetting(db, KEY_MY_NAME, "")
        val onboardingDone = getSetting(db, KEY_ONBOARDING, "") == "1"
        val initSyncDone = getSetting(db, KEY_INIT_SYNC, "") == "1"
        val customVars = LinkedHashMap<String, String>()
        db.rawQuery("SELECT key, value FROM settings WHERE key LIKE 'var:%'", null).use { c ->
            while (c.moveToNext()) {
                val key = c.getString(0).removePrefix("var:").trim()
                if (key.isNotEmpty()) customVars[key] = c.getString(1).orEmpty()
            }
        }
        val builtinVarOrder = getSetting(db, KEY_BUILTIN_VAR_ORDER, "")
            .split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val customVarOrder = getSetting(db, KEY_CUSTOM_VAR_ORDER, "")
            .split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        val orderedCustomVars = VariableOrder.applyOrder(customVars.entries.toList(), customVarOrder) { it.key }
            .associate { it.key to it.value }
        val companyBlacklist = getSetting(db, KEY_COMPANY_BLACKLIST, "")
            .split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val jobBlockWords = readGlobalTerms(db, KEY_JOB_BLOCK_WORDS)
        val tagBlacklist = readGlobalTerms(db, KEY_TAG_BLACKLIST)
        val knownCompanies = db.rawQuery(
            "SELECT account_id, platform, company, source, created_at FROM known_companies ORDER BY created_at DESC",
            null,
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val companyName = sanitizeCompanyName(c.getString(2).orEmpty())
                    if (companyName.isNotEmpty()) {
                        add(
                            KnownCompany(
                                accountId = c.getLong(0),
                                platform = Platform.fromId(c.getString(1)),
                                company = companyName,
                                source = c.getString(3).orEmpty(),
                                createdAt = c.getLong(4),
                            ),
                        )
                    }
                }
            }
        }
        val automationComponents = db.rawQuery(
            "SELECT * FROM automation_components ORDER BY platform, key", null,
        ).use { c -> buildList { while (c.moveToNext()) add(readAutomationComponent(c)) } }
        val themeConfig = AppThemeConfig(
            bubbleBackground = parseThemeColor(getSetting(db, ThemeColorSlot.BUBBLE_BACKGROUND.key, "")),
            bubbleAlpha = getSetting(db, "theme_bubble_alpha", "").toFloatOrNull()?.coerceIn(0.15f, 1f),
            panelAlpha = getSetting(db, "theme_panel_alpha", "").toFloatOrNull()?.coerceIn(0.2f, 1f),
            primary = parseThemeColor(getSetting(db, ThemeColorSlot.PRIMARY.key, "")),
            unselected = parseThemeColor(getSetting(db, ThemeColorSlot.UNSELECTED.key, "")),
            inputBackground = parseThemeColor(getSetting(db, ThemeColorSlot.INPUT_BACKGROUND.key, "")),
            hintBackground = parseThemeColor(getSetting(db, ThemeColorSlot.HINT_BACKGROUND.key, "")),
            themeMode = getSetting(db, "theme_mode", "").ifBlank { null },
            followWallpaper = getSetting(db, "theme_follow_wallpaper", "0") == "1",
            iconStyle = getSetting(db, "theme_icon_style", "").ifBlank { null },
        )

        _data.value = LoadedData(
            accounts = accounts,
            conversations = conversations,
            tasks = tasks,
            applications = applications,
            templates = templates,
            filterProfiles = filterProfiles,
            rules = rules,
            logs = logs,
            todayApplied = appliedByAccount.values.sum(),
            todayFollowUps = todayFollowUps,
            todayAppliedByAccount = appliedByAccount,
            unreadTotal = unread,
            pendingFollowUpCount = pending,
            autoFollowEnabled = autoFollow,
            myName = myName,
            onboardingDone = onboardingDone,
            initSyncDone = initSyncDone,
            customVars = orderedCustomVars,
            builtinVarOrder = builtinVarOrder,
            companyBlacklist = companyBlacklist,
            jobBlockWords = jobBlockWords,
            tagBlacklist = tagBlacklist,
            knownCompanies = knownCompanies,
            automationComponents = automationComponents,
            themeConfig = themeConfig,
        )
        AutomationSelectorRegistry.update(automationComponents)
    }

    // ---------------------------------------------------------------------
    // 种子数据
    // ---------------------------------------------------------------------

    private suspend fun seedDefaults() = withContext(Dispatchers.IO) {
        val db = helper.writableDatabase
        if (getSetting(db, KEY_SEEDED, "") == "1") {
            resetStaleTasks(db)
            return@withContext
        }
        val count = db.rawQuery("SELECT COUNT(*) FROM templates", null).use { it.moveToFirst(); it.getInt(0) }
        db.beginTransaction()
        try {
            if (count == 0) {
                insertTemplate(db, "默认打招呼", TemplateScene.GREETING, "您好，我对贵公司的{岗位}岗位很感兴趣，我有相关的工作经验，期待和您进一步沟通，谢谢！")
                insertTemplate(db, "简短打招呼", TemplateScene.GREETING, "您好，看到{岗位}职位，我的经历比较匹配，方便聊聊吗？")
                insertTemplate(db, "默认追聊", TemplateScene.FOLLOW_UP, DEFAULT_FOLLOW_UP_TEMPLATE)
                insertTemplate(db, "自定义", TemplateScene.FOLLOW_UP, "您好，打扰一下，想确认{岗位}是否还在招聘，期待您的回复。")
                insertTemplate(db, "感谢", TemplateScene.QUICK, "好的，谢谢您！")
                insertTemplate(db, "换联系方式", TemplateScene.QUICK, "方便的话可以电话沟通，我的手机号是：")
                insertTemplate(db, "已发简历", TemplateScene.QUICK, "简历已发送，请您查收，谢谢。")
                db.insertWithOnConflict(
                    "settings", null,
                    ContentValues().apply { put("key", KEY_AUTO_FOLLOW); put("value", "1") },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
            }
            db.insertWithOnConflict(
                "settings", null,
                ContentValues().apply { put("key", KEY_SEEDED); put("value", "1") },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        resetStaleTasks(db)
    }

    /** 应用被杀进程中残留的「运行中」任务，启动时统一改为已暂停。 */
    private fun resetStaleTasks(db: SQLiteDatabase) {
        db.execSQL("UPDATE tasks SET status='PAUSED' WHERE status='RUNNING'")
    }

    private fun insertTemplate(db: SQLiteDatabase, name: String, scene: TemplateScene, content: String) {
        db.insertOrThrow(
            "templates", null,
            ContentValues().apply {
                put("name", name); put("scene", scene.name); put("content", content); put("built_in", 1)
            },
        )
    }

    // ---------------------------------------------------------------------
    // 账号
    // ---------------------------------------------------------------------

    suspend fun addAccount(platform: Platform, nickname: String, note: String): Long {
        val id = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val now = System.currentTimeMillis()
            val newId = db.insertOrThrow(
                "accounts", null,
                ContentValues().apply {
                    put("platform", platform.id)
                    put("nickname", nickname.trim().ifEmpty { platform.label })
                    put("note", note.trim())
                    put("enabled", 1)
                    put("device_active", 0)
                    put("login_state", LoginState.UNKNOWN.name)
                    put("created_at", now)
                },
            )
            val hasActive = db.rawQuery(
                "SELECT COUNT(*) FROM accounts WHERE platform=? AND device_active=1", arrayOf(platform.id),
            ).use { it.moveToFirst(); it.getInt(0) > 0 }
            if (!hasActive) {
                db.update("accounts", ContentValues().apply { put("device_active", 1) }, "id=?", arrayOf(newId.toString()))
            }
            db.insertWithOnConflict(
                "followup_rules", null,
                ContentValues().apply { put("account_id", newId); put("template", "") },
                SQLiteDatabase.CONFLICT_IGNORE,
            )
            logSync(db, "INFO", "添加账号：${platform.label} · ${nickname.trim()}", newId)
            newId
        }
        reload()
        return id
    }

    suspend fun updateAccount(id: Long, nickname: String, note: String) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update(
                "accounts",
                ContentValues().apply { put("nickname", nickname.trim()); put("note", note.trim()) },
                "id=?", arrayOf(id.toString()),
            )
        }
        reload()
    }

    suspend fun setAccountEnabled(id: Long, enabled: Boolean) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update(
                "accounts", ContentValues().apply { put("enabled", if (enabled) 1 else 0) },
                "id=?", arrayOf(id.toString()),
            )
        }
        reload()
    }

    suspend fun deleteAccount(id: Long) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val platform = db.rawQuery("SELECT platform FROM accounts WHERE id=?", arrayOf(id.toString())).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: return@withContext
            db.beginTransaction()
            try {
                db.delete("accounts", "id=?", arrayOf(id.toString()))
                val stillActive = db.rawQuery(
                    "SELECT COUNT(*) FROM accounts WHERE platform=? AND device_active=1", arrayOf(platform),
                ).use { it.moveToFirst(); it.getInt(0) > 0 }
                if (!stillActive) {
                    val next = db.rawQuery(
                        "SELECT id FROM accounts WHERE platform=? ORDER BY id DESC LIMIT 1", arrayOf(platform),
                    ).use { c -> if (c.moveToFirst()) c.getLong(0) else 0L }
                    if (next > 0) {
                        db.update("accounts", ContentValues().apply { put("device_active", 1) }, "id=?", arrayOf(next.toString()))
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        reload()
    }

    suspend fun setDeviceActive(accountId: Long) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val platform = db.rawQuery("SELECT platform FROM accounts WHERE id=?", arrayOf(accountId.toString())).use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: return@withContext
            db.beginTransaction()
            try {
                db.execSQL("UPDATE accounts SET device_active=0 WHERE platform=?", arrayOf(platform))
                db.execSQL("UPDATE accounts SET device_active=1 WHERE id=?", arrayOf(accountId))
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        reload()
    }

    suspend fun setLoginState(id: Long, state: LoginState, nickname: String? = null) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val values = ContentValues().apply {
                put("login_state", state.name)
                put("last_seen_at", System.currentTimeMillis())
                if (!nickname.isNullOrBlank()) put("nickname", nickname.trim())
            }
            db.update("accounts", values, "id=?", arrayOf(id.toString()))
        }
        reload()
    }

    // ---------------------------------------------------------------------
    // 会话与消息
    // ---------------------------------------------------------------------

    /**
     * 收到平台通知 → 写入或更新会话。返回是否发生变更。
     */
    suspend fun recordInbound(platform: Platform, sender: String, content: String, ts: Long): Boolean {
        val changed = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val name = sender.trim()
            val body = content.trim()
            if (name.isEmpty() || body.isEmpty()) return@withContext false

            db.beginTransaction()
            try {
                var convId = 0L
                db.rawQuery(
                    """
                    SELECT c.id FROM conversations c JOIN accounts a ON a.id = c.account_id
                    WHERE c.platform=? AND c.hr_name=? AND a.enabled=1
                    ORDER BY a.device_active DESC, c.last_message_at DESC LIMIT 1
                    """.trimIndent(),
                    arrayOf(platform.id, name),
                ).use { c -> if (c.moveToFirst()) convId = c.getLong(0) }

                if (convId <= 0L) {
                    var accountId = 0L
                    db.rawQuery(
                        "SELECT id FROM accounts WHERE platform=? AND enabled=1 ORDER BY device_active DESC, id DESC LIMIT 1",
                        arrayOf(platform.id),
                    ).use { c -> if (c.moveToFirst()) accountId = c.getLong(0) }
                    if (accountId <= 0L) {
                        db.setTransactionSuccessful()
                        return@withContext false
                    }
                    val newId = db.insertOrThrow(
                        "conversations", null,
                        ContentValues().apply {
                            put("account_id", accountId)
                            put("platform", platform.id)
                            put("hr_name", name)
                            put("last_message", body)
                            put("last_message_at", ts)
                            put("unread", 1)
                            put("reply_state", ReplyState.REPLIED.name)
                            put("last_inbound_at", ts)
                            put("labels", "通知同步")
                        },
                    )
                    insertMessageIfNew(db, newId, Direction.IN, body, ts, "NOTIFICATION")
                    db.setTransactionSuccessful()
                    return@withContext true
                }

                val last = lastMessageRow(db, convId)
                if (last != null && last.direction == Direction.IN.name && last.content == body && ts - last.ts in -5_000..10_000) {
                    db.setTransactionSuccessful()
                    return@withContext false
                }
                db.execSQL(
                    "UPDATE conversations SET last_message=?, last_message_at=?, last_inbound_at=?, unread=unread+1, reply_state=?, platform_time_text='' WHERE id=?",
                    arrayOf<Any>(body, ts, ts, ReplyState.REPLIED.name, convId),
                )
                insertMessageIfNew(db, convId, Direction.IN, body, ts, "NOTIFICATION")
                db.execSQL(
                    "UPDATE applications SET status=? WHERE conversation_id=? AND status=?",
                    arrayOf<Any>(ApplyStatus.REPLIED.name, convId, ApplyStatus.APPLIED.name),
                )
                db.setTransactionSuccessful()
                true
            } finally {
                db.endTransaction()
            }
        }
        if (changed) reload()
        return changed
    }

    /**
     * 会话列表同步（从平台消息页扫描）。previewIsOurs=true 表示预览以「你：/我：」开头。
     */
    suspend fun upsertScannedConversation(
        accountId: Long,
        platform: Platform,
        hrName: String,
        company: String,
        jobTitle: String,
        preview: String,
        ts: Long,
        unread: Boolean,
        previewIsOurs: Boolean,
        salary: String = "",
        /** ts 是否来自平台列表显示的时间（true 时可校正已有会话的日期；false 为同步时刻，不覆盖已有日期）。 */
        tsIsPlatformTime: Boolean = false,
        /** 平台列表显示的日期原文，同步时原样保存、列表原样显示；空表示本次没读到。 */
        platformTimeText: String = "",
    ): Boolean {
        val changed = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val name = sanitizeHrName(hrName)
            val body = preview.trim()
            if (name.isEmpty()) return@withContext false
            // 我方未发送的草稿（如 BOSS 列表里的 [草稿] 开头文案）不写入会话，也不触发已读/待追聊状态
            if (isDraftPreview(body)) return@withContext false
            val cleanCompany = sanitizeCompanyName(company)
            val cleanJob = jobTitle.trim()
            val cleanSalary = sanitizeJobText(salary).trim()
            var convId = findConversationId(db, accountId, name, cleanCompany)
            db.beginTransaction()
            try {
                var companyFixed = false
                // 智联旧版本曾把标签行误当公司名：同步消息现在能拿到正确的“公司 | 职位”，
                // 按 HR+职位匹配旧会话并纠正其公司名，同时修正关联的投递记录。
                if (convId <= 0L && platform == Platform.ZHAOPIN && cleanCompany.isNotEmpty()) {
                    if (cleanJob.isNotEmpty()) {
                        db.rawQuery(
                            "SELECT id FROM conversations WHERE account_id=? AND platform=? AND hr_name=? AND job_title=? ORDER BY last_message_at DESC LIMIT 1",
                            arrayOf(accountId.toString(), platform.id, name, cleanJob),
                        ).use { c -> if (c.moveToFirst()) convId = c.getLong(0) }
                    }
                    if (convId <= 0L) {
                        // 仅在同名 HR 只存在一条会话时才按 HR 兜底，避免把不同公司的同名 HR 会话串在一起
                        db.rawQuery(
                            "SELECT id FROM conversations WHERE account_id=? AND platform=? AND hr_name=? ORDER BY last_message_at DESC LIMIT 2",
                            arrayOf(accountId.toString(), platform.id, name),
                        ).use { c ->
                            val ids = ArrayList<Long>()
                            while (c.moveToNext()) ids.add(c.getLong(0))
                            if (ids.size == 1) convId = ids[0]
                        }
                    }
                    if (convId > 0L) {
                        db.execSQL(
                            "UPDATE conversations SET company=?, job_title=CASE WHEN ?='' THEN job_title ELSE ? END WHERE id=?",
                            arrayOf<Any>(cleanCompany, cleanJob, cleanJob, convId),
                        )
                        db.execSQL(
                            "UPDATE applications SET company=? WHERE conversation_id=? AND company<>?",
                            arrayOf<Any>(cleanCompany, convId, cleanCompany),
                        )
                        companyFixed = true
                    }
                }
                // 已有会话的公司/职位为空时，用本次同步解析出的正确值回填；投递记录的公司同步修正
                if (convId > 0L && platform == Platform.ZHAOPIN && (cleanCompany.isNotEmpty() || cleanJob.isNotEmpty())) {
                    val current = db.rawQuery(
                        "SELECT company, job_title FROM conversations WHERE id=?", arrayOf(convId.toString()),
                    ).use { c -> if (c.moveToFirst()) c.getString(0).orEmpty() to c.getString(1).orEmpty() else "" to "" }
                    val needCompany = current.first.isBlank() && cleanCompany.isNotEmpty()
                    val needJob = current.second.isBlank() && cleanJob.isNotEmpty()
                    if (needCompany || needJob) {
                        db.execSQL(
                            "UPDATE conversations SET company=CASE WHEN ?='' THEN company ELSE ? END, job_title=CASE WHEN ?='' THEN job_title ELSE ? END WHERE id=?",
                            arrayOf<Any>(cleanCompany, cleanCompany, cleanJob, cleanJob, convId),
                        )
                        if (needCompany) {
                            db.execSQL(
                                "UPDATE applications SET company=? WHERE conversation_id=? AND company<>?",
                                arrayOf<Any>(cleanCompany, convId, cleanCompany),
                            )
                        }
                        companyFixed = true
                    }
                }
                if (convId > 0L && cleanSalary.isNotEmpty()) {
                    val updated = db.update(
                        "conversations",
                        ContentValues().apply { put("salary", cleanSalary) },
                        "id=? AND salary<>?",
                        arrayOf(convId.toString(), cleanSalary),
                    )
                    if (updated > 0) companyFixed = true
                }
                if (convId <= 0L) {
                    val newId = db.insertOrThrow(
                        "conversations", null,
                        ContentValues().apply {
                            put("account_id", accountId)
                            put("platform", platform.id)
                            put("hr_name", name)
                            put("company", cleanCompany)
                            put("job_title", cleanJob)
                            put("salary", cleanSalary)
                            put("last_message", body)
                            put("last_message_at", ts)
                            put("unread", if (unread) 1 else 0)
                            put("reply_state", if (previewIsOurs || body.isEmpty()) ReplyState.WAITING_REPLY.name else ReplyState.REPLIED.name)
                            put("last_inbound_at", if (!previewIsOurs && body.isNotEmpty()) ts else 0)
                            put("last_outbound_at", if (previewIsOurs) ts else 0)
                            put("platform_time_text", platformTimeText.trim())
                            put("labels", "列表同步")
                        },
                    )
                    if (body.isNotEmpty()) {
                        insertMessageIfNew(db, newId, if (previewIsOurs) Direction.OUT else Direction.IN, body, ts, "SYNC")
                    }
                    db.setTransactionSuccessful()
                    return@withContext true
                }

                val row = db.rawQuery(
                    "SELECT last_message, unread, last_message_at, platform_time_text FROM conversations WHERE id=?", arrayOf(convId.toString()),
                ).use { c ->
                    if (c.moveToFirst()) {
                        arrayOf<Any?>(c.getString(0), c.getInt(1), c.getLong(2), c.getString(3).orEmpty())
                    } else {
                        arrayOf<Any?>("", 0, 0L, "")
                    }
                }
                val newUnread = if (unread) 1 else 0
                val sameMessage = row[0] == body
                // 同一条消息但平台日期与本地记录不一致时，以平台日期校正（旧版存的是同步时刻）
                val dateFix = sameMessage && tsIsPlatformTime && ts > 0 && ts != row[2]
                // 平台日期原文变化时原样更新（显示什么拿什么）；本次没读到原文则保留已有原文
                val cleanTimeText = platformTimeText.trim()
                val textFix = sameMessage && cleanTimeText.isNotEmpty() && cleanTimeText != row[3]
                if (sameMessage && row[1] == newUnread && !dateFix && !textFix) {
                    db.setTransactionSuccessful()
                    return@withContext companyFixed
                }
                if (sameMessage) {
                    val values = ContentValues().apply { put("unread", newUnread) }
                    if (dateFix) {
                        values.put("last_message_at", ts)
                        values.put(if (previewIsOurs) "last_outbound_at" else "last_inbound_at", ts)
                    }
                    if (textFix) values.put("platform_time_text", cleanTimeText)
                    db.update("conversations", values, "id=?", arrayOf(convId.toString()))
                } else {
                    // 预览变化但本次没读到平台时间时，保留已有日期/原文，不用同步时刻覆盖（BUG-032）；
                    // 读到平台时间（或已有日期为空）时按原行为更新。
                    val decision = SyncMergePolicy.decide(
                        existingTs = row[2] as Long,
                        existingTimeText = row[3] as String,
                        incomingTs = ts,
                        incomingTimeText = cleanTimeText,
                        tsIsPlatformTime = tsIsPlatformTime,
                    )
                    if (previewIsOurs) {
                        if (decision.useIncomingTs) {
                            db.execSQL(
                                "UPDATE conversations SET last_message=?, last_message_at=?, last_outbound_at=?, unread=?, reply_state=?, platform_time_text=? WHERE id=?",
                                arrayOf<Any>(body, decision.lastMessageAt, decision.lastMessageAt, newUnread, ReplyState.WAITING_REPLY.name, decision.platformTimeText, convId),
                            )
                        } else {
                            db.execSQL(
                                "UPDATE conversations SET last_message=?, unread=?, reply_state=?, platform_time_text=? WHERE id=?",
                                arrayOf<Any>(body, newUnread, ReplyState.WAITING_REPLY.name, decision.platformTimeText, convId),
                            )
                        }
                        insertMessageIfNew(db, convId, Direction.OUT, body, ts, "SYNC")
                    } else {
                        if (decision.useIncomingTs) {
                            db.execSQL(
                                "UPDATE conversations SET last_message=?, last_message_at=?, last_inbound_at=?, unread=?, reply_state=?, platform_time_text=? WHERE id=?",
                                arrayOf<Any>(body, decision.lastMessageAt, decision.lastMessageAt, newUnread, ReplyState.REPLIED.name, decision.platformTimeText, convId),
                            )
                        } else {
                            db.execSQL(
                                "UPDATE conversations SET last_message=?, unread=?, reply_state=?, platform_time_text=? WHERE id=?",
                                arrayOf<Any>(body, newUnread, ReplyState.REPLIED.name, decision.platformTimeText, convId),
                            )
                        }
                        insertMessageIfNew(db, convId, Direction.IN, body, ts, "SYNC")
                        db.execSQL(
                            "UPDATE applications SET status=? WHERE conversation_id=? AND status=?",
                            arrayOf<Any>(ApplyStatus.REPLIED.name, convId, ApplyStatus.APPLIED.name),
                        )
                    }
                }
                db.setTransactionSuccessful()
                true
            } finally {
                db.endTransaction()
            }
        }
        if (changed) reload()
        return changed
    }

    /** 清理旧版同步异常产生的脏会话（如 HR 名只是 [、【、· 等符号的行）。 */
    suspend fun removeMalformedConversations(accountId: Long, platform: Platform) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete(
                "conversations",
                "account_id=? AND platform=? AND (TRIM(hr_name)='' OR TRIM(hr_name) IN ('[','【','·','•') OR hr_name LIKE '[%' OR hr_name LIKE '【%')",
                arrayOf(accountId.toString(), platform.id),
            )
        }
        reload()
    }

    /**
     * 一轮消息同步完成后，删除该账号平台下已不在本次同步结果中的旧会话。
     * 需要保留旧会话时（例如同步失败或扫描为空）由调用方跳过本方法。
     */
    suspend fun pruneStaleConversations(
        accountId: Long,
        platform: Platform,
        scanned: List<ScannedConversation>,
    ): Int {
        val expected = scanned.mapNotNull { item ->
            val name = sanitizeHrName(item.hrName)
            if (name.isEmpty()) null else {
                Triple(name, sanitizeCompanyName(item.company), item.jobTitle.trim())
            }
        }
        if (expected.isEmpty()) return 0
        val removed = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val staleIds = ArrayList<Long>()
            db.rawQuery(
                "SELECT id, hr_name, company, job_title FROM conversations WHERE account_id=? AND platform=?",
                arrayOf(accountId.toString(), platform.id),
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val name = sanitizeHrName(c.getString(1).orEmpty())
                    val company = c.getString(2).orEmpty().trim()
                    val job = c.getString(3).orEmpty().trim()
                    val keep = expected.any { (expectedName, expectedCompany, expectedJob) ->
                        expectedName == name && (
                            expectedCompany.isBlank() || company.isBlank() ||
                                companyEquals(company, expectedCompany) ||
                                (expectedJob.isNotBlank() && expectedJob == job)
                        )
                    }
                    if (!keep) staleIds.add(id)
                }
            }
            if (staleIds.isNotEmpty()) {
                db.beginTransaction()
                try {
                    for (id in staleIds) {
                        db.execSQL("UPDATE applications SET conversation_id=0 WHERE conversation_id=?", arrayOf<Any>(id))
                        db.delete("conversations", "id=?", arrayOf(id.toString()))
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
            staleIds.size
        }
        if (removed > 0) reload()
        return removed
    }

    /** 清理智联会话里被误写成“15薪 · 12月8日发布 / 工作地点：…”等职位元信息的公司、职位字段。 */
    suspend fun sanitizeZhaopinConversations(accountId: Long) {
        val targets = _data.value.conversations.filter {
            it.accountId == accountId && it.platform == Platform.ZHAOPIN &&
                (looksLikeZhaopinMetaInfo(it.company) || looksLikeZhaopinMetaInfo(it.jobTitle))
        }
        if (targets.isEmpty()) return
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                for (conv in targets) {
                    val badCompany = looksLikeZhaopinMetaInfo(conv.company)
                    val badJob = looksLikeZhaopinMetaInfo(conv.jobTitle)
                    db.update(
                        "conversations",
                        ContentValues().apply {
                            if (badCompany) put("company", "")
                            if (badJob) put("job_title", "")
                        },
                        "id=?",
                        arrayOf(conv.id.toString()),
                    )
                    if (badCompany) {
                        db.execSQL(
                            "UPDATE applications SET company='' WHERE conversation_id=? AND company=?",
                            arrayOf<Any>(conv.id, conv.company),
                        )
                    }
                    if (badJob) {
                        db.execSQL(
                            "UPDATE applications SET job_title='' WHERE conversation_id=? AND job_title=?",
                            arrayOf<Any>(conv.id, conv.jobTitle),
                        )
                    }
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        reload()
    }

    suspend fun saveAutomationComponent(
        platform: Platform,
        key: String,
        label: String,
        type: SelectorType,
        value: String,
        flow: String = "自定义流程",
    ) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "automation_components", null,
                ContentValues().apply {
                    put("platform", platform.id)
                    put("key", key)
                    put("label", label.trim())
                    put("selector_type", type.name)
                    put("selector_value", value.trim())
                    put("flow", flow.ifBlank { "自定义流程" })
                    put("updated_at", System.currentTimeMillis())
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun addCustomAutomationComponent(
        platform: Platform,
        flow: String,
        label: String,
        type: SelectorType,
        value: String,
    ): String {
        val key = "custom.${System.currentTimeMillis()}"
        saveAutomationComponent(platform, key, label, type, value, flow)
        return key
    }

    suspend fun resetAutomationComponent(platform: Platform, key: String) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete(
                "automation_components",
                "platform=? AND key=?",
                arrayOf(platform.id, key),
            )
        }
        reload()
    }

    suspend fun setThemeColor(slot: ThemeColorSlot, color: Int?) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            if (color == null) {
                db.delete("settings", "key=?", arrayOf(slot.key))
            } else {
                db.insertWithOnConflict(
                    "settings", null,
                    ContentValues().apply {
                        put("key", slot.key)
                        put("value", String.format("#%08X", color))
                    },
                    SQLiteDatabase.CONFLICT_REPLACE,
                )
            }
        }
        reload()
    }

    suspend fun setBubbleAlpha(alpha: Float) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply {
                    put("key", "theme_bubble_alpha")
                    put("value", alpha.coerceIn(0.15f, 1f).toString())
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setPanelAlpha(alpha: Float) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply {
                    put("key", "theme_panel_alpha")
                    put("value", alpha.coerceIn(0.2f, 1f).toString())
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply {
                    put("key", "theme_mode")
                    put("value", mode.key)
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setFollowWallpaper(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply {
                    put("key", "theme_follow_wallpaper")
                    put("value", if (enabled) "1" else "0")
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setIconStyle(style: AppIconStyle) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply {
                    put("key", "theme_icon_style")
                    put("value", style.key)
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setConversationRead(id: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update("conversations", ContentValues().apply { put("unread", 0) }, "id=?", arrayOf(id.toString()))
        }
        reload()
    }

    suspend fun setReplyState(id: Long, state: ReplyState) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update(
                "conversations",
                ContentValues().apply {
                    put("reply_state", state.name)
                    if (state == ReplyState.WAITING_REPLY) put("followup_excluded", 0)
                },
                "id=?",
                arrayOf(id.toString()),
            )
        }
        reload()
    }

    /** 平台中确认找不到对应 HR/公司时，从「待追聊」列表移除（保留消息与投递记录）。 */
    suspend fun removeFromFollowUp(convId: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update(
                "conversations",
                ContentValues().apply { put("followup_excluded", 1) },
                "id=?",
                arrayOf(convId.toString()),
            )
        }
        reload()
    }

    suspend fun setArchived(id: Long, archived: Boolean) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update("conversations", ContentValues().apply { put("archived", if (archived) 1 else 0) }, "id=?", arrayOf(id.toString()))
        }
        reload()
    }

    /** 手动发送成功后：记录消息、更新最后发消息时间、恢复为「待追聊」。 */
    suspend fun markOutbound(convId: Long, content: String, ts: Long, source: String = "MANUAL") {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                db.execSQL(
                    "UPDATE conversations SET last_message=?, last_message_at=?, last_outbound_at=?, unread=0, reply_state=?, followup_excluded=0, platform_time_text='' WHERE id=?",
                    arrayOf<Any>(content, ts, ts, ReplyState.WAITING_REPLY.name, convId),
                )
                insertMessageIfNew(db, convId, Direction.OUT, content, ts, source)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        reload()
    }

    /** 追聊发送成功后：计数 +1、记录当天日期（当天不再追聊）。 */
    suspend fun markFollowed(convId: Long, content: String, ts: Long, source: String = "FOLLOW_UP") {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                db.execSQL(
                    """
                    UPDATE conversations
                    SET follow_count = follow_count + 1, last_follow_at = ?, followed_on = ?,
                        last_outbound_at = ?, last_message = ?, last_message_at = ?, unread = 0, platform_time_text = '', 
                        reply_state = CASE WHEN reply_state = 'STOPPED' THEN reply_state ELSE 'WAITING_REPLY' END,
                        followup_excluded = 0
                    WHERE id = ?
                    """.trimIndent(),
                    arrayOf<Any>(ts, FollowUpPolicy.dayKey(ts), ts, content, ts, convId),
                )
                insertMessageIfNew(db, convId, Direction.OUT, content, ts, source)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        reload()
    }

    /**
     * 海投成功：创建/更新会话并写入投递记录与消息。
     */
    /**
     * 智联消息列表不提供公司字段：把早期同步产生的“公司为空”会话按 HR 名称合并回已有公司/职位的会话，
     * 避免重复会话与错误的公司展示。
     */
    suspend fun mergeConversationsWithMissingCompany() {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            data class Dup(val id: Long, val accountId: Long, val platform: String, val hrName: String)
            val dups = ArrayList<Dup>()
            db.rawQuery(
                "SELECT id, account_id, platform, hr_name FROM conversations WHERE company=''",
                null,
            ).use { c ->
                while (c.moveToNext()) dups.add(Dup(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3)))
            }
            if (dups.isEmpty()) return@withContext
            db.beginTransaction()
            try {
                for (d in dups) {
                    var targetId = 0L
                    var targetLastAt = 0L
                    db.rawQuery(
                        "SELECT id, last_message_at FROM conversations WHERE account_id=? AND platform=? AND hr_name=? AND company!='' AND id<>? ORDER BY last_message_at DESC LIMIT 1",
                        arrayOf(d.accountId.toString(), d.platform, d.hrName, d.id.toString()),
                    ).use { c ->
                        if (c.moveToFirst()) {
                            targetId = c.getLong(0)
                            targetLastAt = c.getLong(1)
                        }
                    }
                    if (targetId <= 0L) continue
                    var lastMsg = ""; var lastAt = 0L; var unread = 0; var reply = "WAITING_REPLY"
                    var followCount = 0; var lastFollow = 0L; var lastIn = 0L; var lastOut = 0L
                    var appliedAt = 0L; var followedOn: String? = null
                    db.rawQuery(
                        "SELECT last_message, last_message_at, unread, reply_state, followed_on, follow_count, last_follow_at, last_inbound_at, last_outbound_at, applied_at FROM conversations WHERE id=?",
                        arrayOf(d.id.toString()),
                    ).use { c ->
                        if (c.moveToFirst()) {
                            lastMsg = c.getString(0); lastAt = c.getLong(1); unread = c.getInt(2)
                            reply = c.getString(3); followedOn = c.getString(4); followCount = c.getInt(5)
                            lastFollow = c.getLong(6); lastIn = c.getLong(7); lastOut = c.getLong(8); appliedAt = c.getLong(9)
                        }
                    }
                    db.execSQL(
                        "UPDATE conversations SET unread=unread+?, follow_count=MAX(follow_count,?), last_follow_at=MAX(last_follow_at,?), last_inbound_at=MAX(last_inbound_at,?), last_outbound_at=MAX(last_outbound_at,?), applied_at=MAX(applied_at,?), followed_on=COALESCE(followed_on,?) WHERE id=?",
                        arrayOf<Any?>(unread, followCount, lastFollow, lastIn, lastOut, appliedAt, followedOn, targetId),
                    )
                    if (lastAt >= targetLastAt) {
                        db.execSQL(
                            "UPDATE conversations SET last_message=?, last_message_at=?, reply_state=? WHERE id=?",
                            arrayOf<Any>(lastMsg, lastAt, reply, targetId),
                        )
                    }
                    db.execSQL("UPDATE messages SET conversation_id=? WHERE conversation_id=?", arrayOf<Any>(targetId, d.id))
                    db.execSQL("UPDATE applications SET conversation_id=? WHERE conversation_id=?", arrayOf<Any>(targetId, d.id))
                    db.delete("conversations", "id=?", arrayOf(d.id.toString()))
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
        reload()
    }

    suspend fun recordApplied(account: Account, job: JobCard, hrName: String, greeting: String, ts: Long, greetingSent: Boolean = true): Long {
        val convId = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.beginTransaction()
            try {
                val name = hrName.trim().ifEmpty { job.company.ifEmpty { "招聘者" } }
                val cleanCompany = sanitizeCompanyName(job.company)
                val cleanTitle = job.title
                val cleanSalary = sanitizeJobText(job.salary)
                var convId = findConversationId(db, account.id, name, cleanCompany)
                if (convId <= 0L) {
                    convId = db.insertOrThrow(
                        "conversations", null,
                        ContentValues().apply {
                            put("account_id", account.id)
                            put("platform", account.platform.id)
                            put("hr_name", name)
                            put("company", cleanCompany)
                            put("job_title", cleanTitle)
                            put("salary", cleanSalary)
                            put("last_message", greeting)
                            put("last_message_at", ts)
                            put("reply_state", ReplyState.WAITING_REPLY.name)
                            put("last_outbound_at", ts)
                            put("applied_at", ts)
                        },
                    )
                } else {
                    db.execSQL(
                        """
                        UPDATE conversations
                        SET last_message=?, last_message_at=?, last_outbound_at=?, unread=0, reply_state=?, platform_time_text='', 
                            applied_at = CASE WHEN applied_at = 0 THEN ? ELSE applied_at END,
                            company = CASE WHEN ? = '' THEN company ELSE ? END,
                            job_title = CASE WHEN ? = '' THEN job_title ELSE ? END,
                            salary = CASE WHEN ? = '' THEN salary ELSE ? END
                        WHERE id=?
                        """.trimIndent(),
                        arrayOf<Any>(
                            greeting, ts, ts, ReplyState.WAITING_REPLY.name, ts,
                            cleanCompany, cleanCompany, cleanTitle, cleanTitle, cleanSalary, cleanSalary, convId,
                        ),
                    )
                }
                if (greeting.isNotBlank()) insertMessageIfNew(db, convId, Direction.OUT, greeting, ts, "AUTO")
                db.insertWithOnConflict(
                    "applications", null,
                    ContentValues().apply {
                        put("account_id", account.id)
                        put("platform", account.platform.id)
                        put("job_key", job.key)
                        put("company", cleanCompany)
                        put("job_title", cleanTitle)
                        put("salary", cleanSalary)
                        put("city", job.city)
                        put("status", ApplyStatus.APPLIED.name)
                        put("applied_at", ts)
                        put("greeting_sent", if (greetingSent) 1 else 0)
                        put("conversation_id", convId)
                    },
                    SQLiteDatabase.CONFLICT_IGNORE,
                )
                if (cleanCompany.isNotBlank()) {
                    val normalizedCompany = normalizeCompany(cleanCompany)
                    if (normalizedCompany.isNotEmpty()) {
                        db.insertWithOnConflict(
                            "known_companies", null,
                            ContentValues().apply {
                                put("account_id", account.id)
                                put("platform", account.platform.id)
                                put("company", normalizedCompany)
                                put("source", "applied")
                                put("created_at", ts)
                            },
                            SQLiteDatabase.CONFLICT_IGNORE,
                        )
                    }
                }
                db.setTransactionSuccessful()
                convId
            } finally {
                db.endTransaction()
            }
        }
        reload()
        return convId
    }

    suspend fun messages(convId: Long): List<Message> = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM messages WHERE conversation_id=? ORDER BY timestamp ASC, id ASC",
            arrayOf(convId.toString()),
        ).use { c -> buildList { while (c.moveToNext()) add(readMessage(c)) } }
    }

    suspend fun hasApplication(accountId: Long, jobKey: String): Boolean = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery(
            "SELECT 1 FROM applications WHERE account_id=? AND job_key=? LIMIT 1",
            arrayOf(accountId.toString(), jobKey),
        ).use { it.moveToFirst() }
    }

    /** 该账号历史上是否已投递过这家公司（用于避免同一公司重复投递）。 */
    suspend fun hasAppliedCompany(accountId: Long, company: String): Boolean = withContext(Dispatchers.IO) {
        if (company.isBlank()) return@withContext false
        val rows = ArrayList<String>()
        helper.readableDatabase.rawQuery(
            "SELECT company FROM applications WHERE account_id=?",
            arrayOf(accountId.toString()),
        ).use { c -> while (c.moveToNext()) rows.add(c.getString(0)) }
        rows.any { companyEquals(it, company) }
    }

    // ---------------------------------------------------------------------
    // 任务
    // ---------------------------------------------------------------------

    suspend fun saveTask(task: Task): Long {
        val id = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val values = ContentValues().apply {
                put("account_id", task.accountId)
                put("name", task.name.trim())
                put("keywords", task.keywords)
                put("exclude_keywords", task.excludeKeywords)
                put("exclude_companies", task.excludeCompanies)
                put("tag_blacklist", task.tagBlacklist)
                // 任务投递上限同时写入旧两列：读时取较小值合并，写入相同值保证合并结果稳定，
                // 且旧版本回退读取时数值不漂移；daily_cap 列暂保留，不做删列迁移。
                put("max_total", task.deliveryCap.coerceAtLeast(1))
                put("daily_cap", task.deliveryCap.coerceAtLeast(1))
                put("interval_min_ms", task.intervalMinMs.coerceAtLeast(1000))
                put("interval_max_ms", task.intervalMaxMs.coerceAtLeast(task.intervalMinMs.coerceAtLeast(1000)))
                put("greeting", task.greeting)
                put("filter_profile_id", task.filterProfileId)
            }
            if (task.id == 0L) {
                values.put("status", TaskStatus.IDLE.name)
                values.put("created_at", System.currentTimeMillis())
                db.insertOrThrow("tasks", null, values)
            } else {
                // 不同投递账号/平台各自保留独立进度：切换时保存旧账号进度并恢复新账号进度
                val oldAccount = db.rawQuery(
                    "SELECT account_id FROM tasks WHERE id=?",
                    arrayOf(task.id.toString()),
                ).use { c -> if (c.moveToFirst()) c.getLong(0) else -1L }
                if (oldAccount > 0L && oldAccount != task.accountId) {
                    var oldExec = 0; var oldSkip = 0; var oldFail = 0; var oldLast = 0L; var oldStatus = TaskStatus.IDLE.name
                    db.rawQuery(
                        "SELECT executed, skipped, failed, last_run_at, status FROM tasks WHERE id=?",
                        arrayOf(task.id.toString()),
                    ).use { c ->
                        if (c.moveToFirst()) {
                            oldExec = c.getInt(0); oldSkip = c.getInt(1); oldFail = c.getInt(2)
                            oldLast = c.getLong(3); oldStatus = c.getString(4)
                        }
                    }
                    db.insertWithOnConflict(
                        "task_account_progress", null,
                        ContentValues().apply {
                            put("task_id", task.id)
                            put("account_id", oldAccount)
                            put("executed", oldExec); put("skipped", oldSkip); put("failed", oldFail)
                            put("last_run_at", oldLast); put("status", oldStatus)
                            put("updated_at", System.currentTimeMillis())
                        },
                        SQLiteDatabase.CONFLICT_REPLACE,
                    )
                    val hasNew = db.rawQuery(
                        "SELECT executed, skipped, failed, last_run_at, status FROM task_account_progress WHERE task_id=? AND account_id=?",
                        arrayOf(task.id.toString(), task.accountId.toString()),
                    ).use { c ->
                        if (c.moveToFirst()) {
                            values.put("executed", c.getInt(0))
                            values.put("skipped", c.getInt(1))
                            values.put("failed", c.getInt(2))
                            values.put("last_run_at", c.getLong(3))
                            val st = runCatching { TaskStatus.valueOf(c.getString(4)) }.getOrDefault(TaskStatus.IDLE)
                            values.put("status", (if (st == TaskStatus.RUNNING) TaskStatus.PAUSED else st).name)
                            true
                        } else false
                    }
                    if (!hasNew) {
                        values.put("executed", 0)
                        values.put("skipped", 0)
                        values.put("failed", 0)
                        values.put("last_run_at", 0)
                        values.put("status", TaskStatus.IDLE.name)
                    }
                }
                db.update("tasks", values, "id=?", arrayOf(task.id.toString()))
                task.id
            }
        }
        reload()
        return id
    }

    suspend fun deleteTask(id: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("tasks", "id=?", arrayOf(id.toString()))
        }
        reload()
    }

    /** 置顶任务；同一时间只保留一个置顶任务，置顶新任务时自动取消旧置顶。 */
    suspend fun setTaskPinned(taskId: Long, pinned: Boolean) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val exists = db.rawQuery("SELECT 1 FROM tasks WHERE id=?", arrayOf(taskId.toString())).use { it.moveToFirst() }
            if (exists) {
                db.beginTransaction()
                try {
                    if (pinned) {
                        db.execSQL(
                            "UPDATE tasks SET pinned = CASE WHEN id = ? THEN 1 ELSE 0 END",
                            arrayOf<Any>(taskId),
                        )
                    } else {
                        db.execSQL("UPDATE tasks SET pinned = 0 WHERE id = ?", arrayOf<Any>(taskId))
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
        reload()
    }

    suspend fun getTask(id: Long): Task? = withContext(Dispatchers.IO) {
        helper.readableDatabase.rawQuery("SELECT * FROM tasks WHERE id=?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) readTask(c) else null
        }
    }

    suspend fun setTaskStatus(id: Long, status: TaskStatus) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.update(
                "tasks", ContentValues().apply { put("status", status.name) },
                "id=?", arrayOf(id.toString()),
            )
        }
        reload()
    }

    /** 重置任务进度为 0（不删除投递记录、会话与已投递公司名单）。 */
    suspend fun resetTaskProgress(id: Long) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.update(
                "tasks",
                ContentValues().apply {
                    put("executed", 0)
                    put("skipped", 0)
                    put("failed", 0)
                    put("last_run_at", 0)
                    put("status", TaskStatus.IDLE.name)
                },
                "id=?",
                arrayOf(id.toString()),
            )
            // 同步清零多账号各自保存的进度，避免切换账号后旧进度恢复
            db.delete("task_account_progress", "task_id=?", arrayOf(id.toString()))
        }
        reload()
    }

    suspend fun updateTaskProgress(
        id: Long,
        addExecuted: Int = 0,
        addSkipped: Int = 0,
        addFailed: Int = 0,
        status: TaskStatus? = null,
        lastRunAt: Long? = null,
    ) {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            db.execSQL(
                "UPDATE tasks SET executed=executed+?, skipped=skipped+?, failed=failed+? WHERE id=?",
                arrayOf<Any>(addExecuted, addSkipped, addFailed, id),
            )
            if (status != null) db.execSQL("UPDATE tasks SET status=? WHERE id=?", arrayOf<Any>(status.name, id))
            if (lastRunAt != null) db.execSQL("UPDATE tasks SET last_run_at=? WHERE id=?", arrayOf<Any>(lastRunAt, id))
        }
        reload()
    }

    // ---------------------------------------------------------------------
    // 筛选方案
    // ---------------------------------------------------------------------

    suspend fun saveFilterProfile(profile: FilterProfile): Long {
        val id = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val values = ContentValues().apply {
                put("name", profile.name.trim().ifEmpty { "筛选方案" })
                put("platform", profile.platform.id)
                put("city", profile.city.trim())
                put("salary_min_k", profile.salaryMinK.coerceAtLeast(0))
                put("salary_max_k", profile.salaryMaxK.coerceAtLeast(0))
                put("experience", profile.experience.trim())
                put("education", profile.education.trim())
                put("company_size", profile.companySize.trim())
                put("company_nature", profile.companyNature.trim())
                put("industry", profile.industry.trim())
                put("job_type", profile.jobType.trim())
                put("extra", profile.extra.trim())
                put("salary_label", profile.salaryLabel.trim())
                put("publish_date", profile.publishDate.trim())
                put("hot_filter", profile.hotFilter.trim())
                put("financing", profile.financing.trim())
                put("active_status", profile.activeStatus.trim())
                put("extra_tags", profile.extraTags.trim())
            }
            if (profile.id == 0L) {
                values.put("created_at", System.currentTimeMillis())
                db.insertOrThrow("filter_profiles", null, values)
            } else {
                db.update("filter_profiles", values, "id=?", arrayOf(profile.id.toString()))
                profile.id
            }
        }
        reload()
        return id
    }

    suspend fun deleteFilterProfile(id: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("filter_profiles", "id=?", arrayOf(id.toString()))
        }
        reload()
    }

    // ---------------------------------------------------------------------
    // 模板、追聊规则、设置、日志
    // ---------------------------------------------------------------------

    suspend fun saveTemplate(template: Template): Long {
        val id = withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val values = ContentValues().apply {
                put("name", template.name.trim())
                put("scene", template.scene.name)
                put("content", template.content)
            }
            if (template.id == 0L) {
                values.put("built_in", 0)
                db.insertOrThrow("templates", null, values)
            } else {
                db.update("templates", values, "id=?", arrayOf(template.id.toString()))
                template.id
            }
        }
        reload()
        return id
    }

    suspend fun deleteTemplate(id: Long) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("templates", "id=?", arrayOf(id.toString()))
        }
        reload()
    }

    suspend fun saveRule(rule: FollowUpRule) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "followup_rules", null,
                ContentValues().apply {
                    put("account_id", rule.accountId)
                    put("enabled", if (rule.enabled) 1 else 0)
                    put("delay_hours", rule.delayHours.coerceAtLeast(0))
                    put("max_count", rule.maxCount.coerceAtLeast(0))
                    put("min_interval_days", rule.minIntervalDays.coerceAtLeast(0))
                    put("start_minute", rule.startMinute.coerceIn(0, 24 * 60))
                    put("end_minute", rule.endMinute.coerceIn(0, 24 * 60))
                    put("template", rule.template)
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setAutoFollow(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply { put("key", KEY_AUTO_FOLLOW); put("value", if (enabled) "1" else "0") },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun autoFollowEnabled(): Boolean = withContext(Dispatchers.IO) {
        getSetting(helper.readableDatabase, KEY_AUTO_FOLLOW, "1") != "0"
    }

    suspend fun setOnboardingDone() {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply { put("key", KEY_ONBOARDING); put("value", "1") },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun setInitialSyncDone() {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply { put("key", KEY_INIT_SYNC); put("value", "1") },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    private fun normalizeCompany(company: String): String =
        company.trim().lowercase().replace(Regex("\\s+"), " ")
            .removeSuffix("...").removeSuffix("…").trim()

    private fun companyEquals(stored: String, target: String): Boolean {
        val a = normalizeCompany(stored).replace(" ", "")
        val b = normalizeCompany(target).replace(" ", "")
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        // BOSS 会话列表里的公司名经常被截断为“广州星火无限游戏科...”，按前缀兜底匹配
        if (minOf(a.length, b.length) < 4) return false
        return a.startsWith(b) || b.startsWith(a)
    }

    /** 记录从消息列表读到的公司（用于以后避免重复投递）；返回新增条数。 */
    suspend fun recordKnownCompanies(
        accountId: Long,
        platform: Platform,
        companies: Collection<String>,
        source: String = "messages",
    ): Int {
        val normalized = companies.map { normalizeCompany(sanitizeCompanyName(it)) }
            .filter { it.isNotEmpty() }.distinct()
        if (normalized.isEmpty()) return 0
        return withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            var inserted = 0
            db.beginTransaction()
            try {
                val now = System.currentTimeMillis()
                for (c in normalized) {
                    val id = db.insertWithOnConflict(
                        "known_companies", null,
                        ContentValues().apply {
                            put("account_id", accountId)
                            put("platform", platform.id)
                            put("company", c)
                            put("source", source)
                            put("created_at", now)
                        },
                        SQLiteDatabase.CONFLICT_IGNORE,
                    )
                    if (id > 0) inserted++
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            inserted
        }
    }

    /** 清理历史脏数据：薪资范围、聊天预览等被误识别成公司名，仅在已投公司名单和公司字段中移除。 */
    suspend fun cleanupInvalidCompanyData() {
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val badKnownIds = ArrayList<Long>()
            db.rawQuery("SELECT id, company FROM known_companies", null).use { c ->
                while (c.moveToNext()) {
                    if (sanitizeCompanyName(c.getString(1).orEmpty()).isEmpty()) badKnownIds.add(c.getLong(0))
                }
            }
            badKnownIds.forEach { id ->
                db.delete("known_companies", "id=?", arrayOf(id.toString()))
            }
            val badConversationIds = ArrayList<Long>()
            db.rawQuery("SELECT id, company FROM conversations WHERE TRIM(company)<>''", null).use { c ->
                while (c.moveToNext()) {
                    if (sanitizeCompanyName(c.getString(1).orEmpty()).isEmpty()) badConversationIds.add(c.getLong(0))
                }
            }
            badConversationIds.forEach { id ->
                db.update(
                    "conversations",
                    ContentValues().apply { put("company", "") },
                    "id=?",
                    arrayOf(id.toString()),
                )
            }
            val badHrIds = ArrayList<Long>()
            db.rawQuery("SELECT id, hr_name FROM conversations", null).use { c ->
                while (c.moveToNext()) {
                    if (sanitizeHrName(c.getString(1).orEmpty()).isEmpty()) badHrIds.add(c.getLong(0))
                }
            }
            badHrIds.forEach { id ->
                db.execSQL("UPDATE applications SET conversation_id=0 WHERE conversation_id=?", arrayOf<Any>(id))
                db.delete("conversations", "id=?", arrayOf(id.toString()))
            }
            val badApplicationIds = ArrayList<Long>()
            db.rawQuery("SELECT id, company FROM applications WHERE TRIM(company)<>''", null).use { c ->
                while (c.moveToNext()) {
                    if (sanitizeCompanyName(c.getString(1).orEmpty()).isEmpty()) badApplicationIds.add(c.getLong(0))
                }
            }
            badApplicationIds.forEach { id ->
                db.update(
                    "applications",
                    ContentValues().apply { put("company", "") },
                    "id=?",
                    arrayOf(id.toString()),
                )
            }
        }
        reload()
    }

    suspend fun hasKnownCompany(accountId: Long, company: String): Boolean = withContext(Dispatchers.IO) {
        if (company.isBlank()) return@withContext false
        val rows = ArrayList<String>()
        helper.readableDatabase.rawQuery(
            "SELECT company FROM known_companies WHERE account_id=?",
            arrayOf(accountId.toString()),
        ).use { c -> while (c.moveToNext()) rows.add(c.getString(0)) }
        rows.any { companyEquals(it, company) }
    }

    /** 一键清空已投递公司名单（不删除投递记录和消息）。 */
    suspend fun clearKnownCompanies(): Int {
        val deleted = withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("known_companies", null, null)
        }
        reload()
        return deleted
    }

    /** 从已投递公司名单中删除单个公司（不删除历史投递记录与消息）；匹配同一账号下的规范化公司名。 */
    suspend fun deleteKnownCompany(accountId: Long, company: String) {
        val target = company.trim()
        if (target.isEmpty()) return
        withContext(Dispatchers.IO) {
            val db = helper.writableDatabase
            val rows = ArrayList<String>()
            db.rawQuery(
                "SELECT company FROM known_companies WHERE account_id=?",
                arrayOf(accountId.toString()),
            ).use { c -> while (c.moveToNext()) rows.add(c.getString(0)) }
            rows.filter { companyEquals(it, target) }.forEach { stored ->
                db.delete(
                    "known_companies",
                    "account_id=? AND company=?",
                    arrayOf(accountId.toString(), stored),
                )
            }
        }
        reload()
    }

    suspend fun setCustomVar(name: String, value: String) {
        val key = name.trim().removePrefix("{").removeSuffix("}").trim()
        if (key.isEmpty()) return
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply { put("key", "var:$key"); put("value", value.trim()) },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun deleteCustomVar(name: String) {
        val key = name.trim().removePrefix("{").removeSuffix("}").trim()
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("settings", "key=?", arrayOf("var:$key"))
        }
        reload()
    }

    /** 保存内置变量显示顺序（同类内拖拽后调用），存 settings，备份自动包含。 */
    suspend fun saveBuiltinVarOrder(order: List<String>) {
        withContext(Dispatchers.IO) {
            putSetting(helper.writableDatabase, KEY_BUILTIN_VAR_ORDER, order.joinToString("\n"))
        }
        reload()
    }

    /** 保存自定义变量显示顺序（同类内拖拽后调用），存 settings，备份自动包含。 */
    suspend fun saveCustomVarOrder(order: List<String>) {
        withContext(Dispatchers.IO) {
            putSetting(helper.writableDatabase, KEY_CUSTOM_VAR_ORDER, order.joinToString("\n"))
        }
        reload()
    }

    suspend fun addBlacklistCompany(company: String) {
        val name = company.trim()
        if (name.isEmpty()) return
        val current = _data.value.companyBlacklist
        val next = (current + name).filter { it.isNotBlank() }.distinctBy { normalizeCompany(it) }
        saveBlacklist(next)
    }

    suspend fun renameBlacklistCompany(oldName: String, newName: String) {
        val target = newName.trim()
        if (target.isEmpty()) return
        val oldKey = normalizeCompany(oldName)
        val withoutOld = _data.value.companyBlacklist.filterNot { normalizeCompany(it) == oldKey }
        val next = withoutOld.toMutableList()
        if (next.none { normalizeCompany(it) == normalizeCompany(target) }) next.add(target)
        saveBlacklist(next)
    }

    suspend fun removeBlacklistCompany(company: String) {
        val key = normalizeCompany(company)
        saveBlacklist(_data.value.companyBlacklist.filterNot { normalizeCompany(it) == key })
    }

    private suspend fun saveBlacklist(list: List<String>) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply {
                    put("key", KEY_COMPANY_BLACKLIST)
                    put("value", list.joinToString("\n"))
                },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    /** 公司黑名单（全局）：命中则跳过投递，支持 BOSS 列表里的截断公司名。 */
    fun isCompanyBlacklisted(company: String): Boolean {
        if (company.isBlank()) return false
        return _data.value.companyBlacklist.any { companyMatchesKeyword(it, company) }
    }

    // ---------------------------------------------------------------------
    // 岗位屏蔽词 / 标签黑名单（全局共用，所有任务与平台）
    // ---------------------------------------------------------------------

    suspend fun addJobBlockWord(word: String) =
        saveGlobalTerms(KEY_JOB_BLOCK_WORDS, addTerm(_data.value.jobBlockWords, word))

    suspend fun renameJobBlockWord(oldWord: String, newWord: String) =
        saveGlobalTerms(KEY_JOB_BLOCK_WORDS, renameTerm(_data.value.jobBlockWords, oldWord, newWord))

    suspend fun removeJobBlockWord(word: String) =
        saveGlobalTerms(KEY_JOB_BLOCK_WORDS, removeTerm(_data.value.jobBlockWords, word))

    suspend fun addTagBlacklistWord(word: String) =
        saveGlobalTerms(KEY_TAG_BLACKLIST, addTerm(_data.value.tagBlacklist, word))

    suspend fun renameTagBlacklistWord(oldWord: String, newWord: String) =
        saveGlobalTerms(KEY_TAG_BLACKLIST, renameTerm(_data.value.tagBlacklist, oldWord, newWord))

    suspend fun removeTagBlacklistWord(word: String) =
        saveGlobalTerms(KEY_TAG_BLACKLIST, removeTerm(_data.value.tagBlacklist, word))

    private fun addTerm(current: List<String>, word: String): List<String> {
        val term = word.trim()
        if (term.isEmpty()) return current
        return (current + term).distinctBy { it.lowercase() }
    }

    private fun renameTerm(current: List<String>, oldWord: String, newWord: String): List<String> {
        val term = newWord.trim()
        if (term.isEmpty()) return current
        val withoutOld = current.filterNot { it.equals(oldWord, ignoreCase = true) }
        return if (withoutOld.any { it.equals(term, ignoreCase = true) }) withoutOld else withoutOld + term
    }

    private fun removeTerm(current: List<String>, word: String): List<String> =
        current.filterNot { it.equals(word, ignoreCase = true) }

    private suspend fun saveGlobalTerms(key: String, list: List<String>) {
        withContext(Dispatchers.IO) {
            putSetting(helper.writableDatabase, key, list.joinToString("\n"))
        }
        reload()
    }

    private fun readGlobalTerms(db: SQLiteDatabase, key: String): List<String> =
        getSetting(db, key, "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    private fun putSetting(db: SQLiteDatabase, key: String, value: String) {
        db.insertWithOnConflict(
            "settings", null,
            ContentValues().apply { put("key", key); put("value", value) },
            SQLiteDatabase.CONFLICT_REPLACE,
        )
    }

    /**
     * v2.21.0 一次性迁移：岗位屏蔽词/标签黑名单由任务级改全局共用，
     * 把所有旧任务的 exclude_keywords / tag_blacklist 合并去重迁入全局 settings。
     * 以标记位保证只迁一次；导入旧版备份（无标记）后 reload 也会补迁。
     * 任务表旧列保留不删，引擎与 UI 不再读写任务级值。
     */
    private fun migrateGlobalBlockLists() {
        val db = helper.writableDatabase
        if (getSetting(db, KEY_GLOBAL_BLOCK_MIGRATED, "") == "1") return
        val excludeRaws = mutableListOf<String>()
        val tagRaws = mutableListOf<String>()
        val hasTagColumn = db.rawQuery("PRAGMA table_info(tasks)", null).use { c ->
            var found = false
            while (c.moveToNext()) if (c.getString(1) == "tag_blacklist") found = true
            found
        }
        val columns = if (hasTagColumn) "exclude_keywords, tag_blacklist" else "exclude_keywords"
        db.rawQuery("SELECT $columns FROM tasks", null).use { c ->
            while (c.moveToNext()) {
                excludeRaws.add(c.getString(0).orEmpty())
                if (hasTagColumn) tagRaws.add(c.getString(1).orEmpty())
            }
        }
        db.beginTransaction()
        try {
            val blockWords = JobFilter.mergeGlobalTerms(readGlobalTerms(db, KEY_JOB_BLOCK_WORDS), excludeRaws)
            val tagWords = JobFilter.mergeGlobalTerms(readGlobalTerms(db, KEY_TAG_BLACKLIST), tagRaws)
            putSetting(db, KEY_JOB_BLOCK_WORDS, blockWords.joinToString("\n"))
            putSetting(db, KEY_TAG_BLACKLIST, tagWords.joinToString("\n"))
            putSetting(db, KEY_GLOBAL_BLOCK_MIGRATED, "1")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * v2.23.0 一次性迁移：删除内置变量 {公司}，清理存量话术文本
     * （templates.content / tasks.greeting / followup_rules.template），句子改通顺。
     * 以标记位保证只跑一次；导入旧版备份（无标记）后 reload 也会补清。
     * 自定义变量不动。
     */
    private fun migrateStripCompanyVariable() {
        val db = helper.writableDatabase
        if (getSetting(db, KEY_COMPANY_VAR_CLEANED, "") == "1") return
        val fields = listOf(
            Triple("templates", "id", "content"),
            Triple("tasks", "id", "greeting"),
            Triple("followup_rules", "account_id", "template"),
        )
        db.beginTransaction()
        try {
            for ((table, idCol, textCol) in fields) {
                val updates = mutableListOf<Pair<Long, String>>()
                db.rawQuery("SELECT $idCol, $textCol FROM $table", null).use { c ->
                    while (c.moveToNext()) {
                        val raw = c.getString(1).orEmpty()
                        val cleaned = TemplateRenderer.stripCompanyVariable(raw)
                        if (cleaned != raw) updates.add(c.getLong(0) to cleaned)
                    }
                }
                for ((id, cleaned) in updates) {
                    db.update(table, ContentValues().apply { put(textCol, cleaned) }, "$idCol=?", arrayOf(id.toString()))
                }
            }
            putSetting(db, KEY_COMPANY_VAR_CLEANED, "1")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * v2.25.0 一次性迁移：追聊模板「二次追聊」改名为「自定义」（仅名字恰为该名称的追聊模板）。
     * 以标记位保证只跑一次；导入旧版备份（无标记）后 reload 也会补改。
     */
    private fun migrateRenameFollowUpTemplate() {
        val db = helper.writableDatabase
        if (getSetting(db, KEY_FOLLOWUP_TEMPLATE_RENAMED, "") == "1") return
        db.beginTransaction()
        try {
            db.execSQL(
                "UPDATE templates SET name='自定义' WHERE name='二次追聊' AND scene=?",
                arrayOf(TemplateScene.FOLLOW_UP.name),
            )
            putSetting(db, KEY_FOLLOWUP_TEMPLATE_RENAMED, "1")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    suspend fun setMyName(name: String) {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.insertWithOnConflict(
                "settings", null,
                ContentValues().apply { put("key", KEY_MY_NAME); put("value", name.trim()) },
                SQLiteDatabase.CONFLICT_REPLACE,
            )
        }
        reload()
    }

    suspend fun log(level: String, message: String, accountId: Long = 0) {
        withContext(Dispatchers.IO) {
            logSync(helper.writableDatabase, level, message, accountId)
        }
        reload()
    }

    suspend fun clearLogs() {
        withContext(Dispatchers.IO) {
            helper.writableDatabase.delete("logs", null, null)
        }
        reload()
    }

    // ---------------------------------------------------------------------
    // 数据备份导出 / 导入
    // ---------------------------------------------------------------------

    /** 导出全部业务数据为备份 JSON 文本（不含运行日志）。 */
    suspend fun exportBackupJson(appVersion: String): String = withContext(Dispatchers.IO) {
        BackupManager.exportJson(
            helper.readableDatabase,
            appVersion,
            System.currentTimeMillis(),
        )
    }

    /**
     * 导入备份并覆盖当前全部业务数据（运行日志保留）。
     * 格式校验或写入失败时抛异常，现有数据不被破坏（事务回滚）。
     */
    suspend fun importBackupJson(text: String) {
        val data = com.jobmate.app.core.BackupFormat.decode(text)
        withContext(Dispatchers.IO) {
            BackupManager.importData(helper.writableDatabase, data)
        }
        reload()
    }

    // ---------------------------------------------------------------------
    // 内部工具
    // ---------------------------------------------------------------------

    private data class LastMessage(val direction: String, val content: String, val ts: Long)

    private fun lastMessageRow(db: SQLiteDatabase, convId: Long): LastMessage? =
        db.rawQuery(
            "SELECT direction, content, timestamp FROM messages WHERE conversation_id=? ORDER BY id DESC LIMIT 1",
            arrayOf(convId.toString()),
        ).use { c -> if (c.moveToFirst()) LastMessage(c.getString(0), c.getString(1), c.getLong(2)) else null }

    private fun findConversationId(db: SQLiteDatabase, accountId: Long, hrName: String, company: String): Long {
        db.rawQuery(
            "SELECT id FROM conversations WHERE account_id=? AND hr_name=? AND company=? ORDER BY last_message_at DESC LIMIT 1",
            arrayOf(accountId.toString(), hrName, company),
        ).use { c -> if (c.moveToFirst()) return c.getLong(0) }
        if (company.isNotBlank()) {
            // 平台列表可能把公司名截断（如“广州星火无限游戏科...”），按前缀匹配已有会话，避免重复或错配
            db.rawQuery(
                "SELECT id, company FROM conversations WHERE account_id=? AND hr_name=? ORDER BY last_message_at DESC",
                arrayOf(accountId.toString(), hrName),
            ).use { c ->
                while (c.moveToNext()) {
                    val stored = c.getString(1).orEmpty()
                    if (stored.isNotBlank() && companyEquals(stored, company)) {
                        return c.getLong(0)
                    }
                }
            }
            db.rawQuery(
                "SELECT id FROM conversations WHERE account_id=? AND hr_name=? AND company='' ORDER BY last_message_at DESC LIMIT 1",
                arrayOf(accountId.toString(), hrName),
            ).use { c -> if (c.moveToFirst()) return c.getLong(0) }
        } else {
            // 智联消息列表本身不返回公司字段：按 HR 名称匹配已有会话（优先保留已有公司/职位）
            db.rawQuery(
                "SELECT id FROM conversations WHERE account_id=? AND hr_name=? ORDER BY last_message_at DESC LIMIT 1",
                arrayOf(accountId.toString(), hrName),
            ).use { c -> if (c.moveToFirst()) return c.getLong(0) }
        }
        return 0L
    }

    private fun insertMessageIfNew(
        db: SQLiteDatabase, convId: Long, direction: Direction, content: String, ts: Long, source: String,
    ) {
        val last = lastMessageRow(db, convId)
        if (last != null && last.direction == direction.name && last.content == content && kotlin.math.abs(ts - last.ts) < 5 * 60_000L) {
            return
        }
        insertMessage(db, convId, direction, content, ts, source)
    }

    private fun insertMessage(db: SQLiteDatabase, convId: Long, direction: Direction, content: String, ts: Long, source: String) {
        db.insertOrThrow(
            "messages", null,
            ContentValues().apply {
                put("conversation_id", convId)
                put("direction", direction.name)
                put("content", content)
                put("timestamp", ts)
                put("source", source)
            },
        )
    }

    private fun logSync(db: SQLiteDatabase, level: String, message: String, accountId: Long = 0) {
        db.insertOrThrow(
            "logs", null,
            ContentValues().apply {
                put("ts", System.currentTimeMillis()); put("level", level); put("message", message); put("account_id", accountId)
            },
        )
        db.execSQL("DELETE FROM logs WHERE id NOT IN (SELECT id FROM logs ORDER BY id DESC LIMIT 300)")
    }

    private fun getSetting(db: SQLiteDatabase, key: String, def: String): String =
        db.rawQuery("SELECT value FROM settings WHERE key=?", arrayOf(key)).use { c -> if (c.moveToFirst()) c.getString(0) else def }

    private fun parseThemeColor(value: String): Int? {
        val s = value.trim().removePrefix("#")
        if (s.length != 6 && s.length != 8) return null
        val raw = s.toLongOrNull(16) ?: return null
        return if (s.length == 6) (0xFF000000L or raw).toInt() else raw.toInt()
    }

    private fun readAccount(c: Cursor): Account = Account(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        platform = Platform.fromId(c.getString(c.getColumnIndexOrThrow("platform"))),
        nickname = c.getString(c.getColumnIndexOrThrow("nickname")),
        note = c.getString(c.getColumnIndexOrThrow("note")),
        enabled = c.getInt(c.getColumnIndexOrThrow("enabled")) == 1,
        deviceActive = c.getInt(c.getColumnIndexOrThrow("device_active")) == 1,
        loginState = runCatching { LoginState.valueOf(c.getString(c.getColumnIndexOrThrow("login_state"))) }.getOrDefault(LoginState.UNKNOWN),
        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
        lastSeenAt = c.getLong(c.getColumnIndexOrThrow("last_seen_at")),
    )

    private fun readAutomationComponent(c: Cursor): AutomationComponentOverride = AutomationComponentOverride(
        platform = Platform.fromId(c.getString(c.getColumnIndexOrThrow("platform"))),
        key = c.getString(c.getColumnIndexOrThrow("key")),
        label = c.getString(c.getColumnIndexOrThrow("label")),
        type = runCatching { SelectorType.valueOf(c.getString(c.getColumnIndexOrThrow("selector_type"))) }
            .getOrDefault(SelectorType.TEXT),
        value = c.getString(c.getColumnIndexOrThrow("selector_value")),
        flow = runCatching { c.getString(c.getColumnIndexOrThrow("flow")) }.getOrDefault("自定义流程")
            .ifBlank { "自定义流程" },
    )

    private fun readConversation(c: Cursor): Conversation {
        val excludedIdx = c.getColumnIndex("followup_excluded")
        return Conversation(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            accountId = c.getLong(c.getColumnIndexOrThrow("account_id")),
            platform = Platform.fromId(c.getString(c.getColumnIndexOrThrow("platform"))),
            hrName = c.getString(c.getColumnIndexOrThrow("hr_name")),
            company = c.getString(c.getColumnIndexOrThrow("company")),
            jobTitle = c.getString(c.getColumnIndexOrThrow("job_title")),
            lastMessage = c.getString(c.getColumnIndexOrThrow("last_message")),
            lastMessageAt = c.getLong(c.getColumnIndexOrThrow("last_message_at")),
            unread = c.getInt(c.getColumnIndexOrThrow("unread")),
            replyState = runCatching { ReplyState.valueOf(c.getString(c.getColumnIndexOrThrow("reply_state"))) }.getOrDefault(ReplyState.WAITING_REPLY),
            followedOn = c.getString(c.getColumnIndexOrThrow("followed_on")),
            followCount = c.getInt(c.getColumnIndexOrThrow("follow_count")),
            lastFollowAt = c.getLong(c.getColumnIndexOrThrow("last_follow_at")),
            lastInboundAt = c.getLong(c.getColumnIndexOrThrow("last_inbound_at")),
            lastOutboundAt = c.getLong(c.getColumnIndexOrThrow("last_outbound_at")),
            appliedAt = c.getLong(c.getColumnIndexOrThrow("applied_at")),
            archived = c.getInt(c.getColumnIndexOrThrow("archived")) == 1,
            followUpExcluded = excludedIdx >= 0 && c.getInt(excludedIdx) == 1,
            labels = c.getString(c.getColumnIndexOrThrow("labels")),
            salary = c.getString(c.getColumnIndexOrThrow("salary")),
            platformTimeText = c.getColumnIndex("platform_time_text").let { idx ->
                if (idx >= 0) c.getString(idx).orEmpty() else ""
            },
        )
    }

    private fun readMessage(c: Cursor): Message = Message(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        conversationId = c.getLong(c.getColumnIndexOrThrow("conversation_id")),
        direction = runCatching { Direction.valueOf(c.getString(c.getColumnIndexOrThrow("direction"))) }.getOrDefault(Direction.IN),
        content = c.getString(c.getColumnIndexOrThrow("content")),
        timestamp = c.getLong(c.getColumnIndexOrThrow("timestamp")),
        source = c.getString(c.getColumnIndexOrThrow("source")),
    )

    private fun readApplication(c: Cursor): ApplicationRecord = ApplicationRecord(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        accountId = c.getLong(c.getColumnIndexOrThrow("account_id")),
        platform = Platform.fromId(c.getString(c.getColumnIndexOrThrow("platform"))),
        jobKey = c.getString(c.getColumnIndexOrThrow("job_key")),
        company = c.getString(c.getColumnIndexOrThrow("company")),
        jobTitle = c.getString(c.getColumnIndexOrThrow("job_title")),
        salary = c.getString(c.getColumnIndexOrThrow("salary")),
        city = c.getString(c.getColumnIndexOrThrow("city")),
        status = runCatching { ApplyStatus.valueOf(c.getString(c.getColumnIndexOrThrow("status"))) }.getOrDefault(ApplyStatus.APPLIED),
        appliedAt = c.getLong(c.getColumnIndexOrThrow("applied_at")),
        greetingSent = c.getInt(c.getColumnIndexOrThrow("greeting_sent")) == 1,
        conversationId = c.getLong(c.getColumnIndexOrThrow("conversation_id")),
        note = c.getString(c.getColumnIndexOrThrow("note")),
    )

    private fun readTask(c: Cursor): Task = Task(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        accountId = c.getLong(c.getColumnIndexOrThrow("account_id")),
        name = c.getString(c.getColumnIndexOrThrow("name")),
        keywords = c.getString(c.getColumnIndexOrThrow("keywords")),
        excludeKeywords = c.getString(c.getColumnIndexOrThrow("exclude_keywords")),
        excludeCompanies = c.getString(c.getColumnIndexOrThrow("exclude_companies")),
        tagBlacklist = c.getColumnIndex("tag_blacklist").let { idx -> if (idx >= 0) c.getString(idx) ?: "" else "" },
        deliveryCap = LoopMath.mergeLegacyDeliveryCap(
            c.getInt(c.getColumnIndexOrThrow("max_total")),
            c.getInt(c.getColumnIndexOrThrow("daily_cap")),
        ),
        intervalMinMs = c.getLong(c.getColumnIndexOrThrow("interval_min_ms")),
        intervalMaxMs = c.getLong(c.getColumnIndexOrThrow("interval_max_ms")),
        greeting = c.getString(c.getColumnIndexOrThrow("greeting")),
        filterProfileId = c.getLong(c.getColumnIndexOrThrow("filter_profile_id")),
        status = runCatching { TaskStatus.valueOf(c.getString(c.getColumnIndexOrThrow("status"))) }.getOrDefault(TaskStatus.IDLE),
        executed = c.getInt(c.getColumnIndexOrThrow("executed")),
        skipped = c.getInt(c.getColumnIndexOrThrow("skipped")),
        failed = c.getInt(c.getColumnIndexOrThrow("failed")),
        lastRunAt = c.getLong(c.getColumnIndexOrThrow("last_run_at")),
        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
        pinned = c.getColumnIndex("pinned").let { idx -> idx >= 0 && c.getInt(idx) == 1 },
    )

    private fun readFilterProfile(c: Cursor): FilterProfile = FilterProfile(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        name = c.getString(c.getColumnIndexOrThrow("name")),
        platform = Platform.fromId(c.getString(c.getColumnIndexOrThrow("platform"))),
        city = c.getString(c.getColumnIndexOrThrow("city")),
        salaryMinK = c.getInt(c.getColumnIndexOrThrow("salary_min_k")),
        salaryMaxK = c.getInt(c.getColumnIndexOrThrow("salary_max_k")),
        experience = c.getString(c.getColumnIndexOrThrow("experience")),
        education = c.getString(c.getColumnIndexOrThrow("education")),
        companySize = c.getString(c.getColumnIndexOrThrow("company_size")),
        companyNature = c.getString(c.getColumnIndexOrThrow("company_nature")),
        industry = c.getString(c.getColumnIndexOrThrow("industry")),
        jobType = c.getString(c.getColumnIndexOrThrow("job_type")),
        extra = c.getString(c.getColumnIndexOrThrow("extra")),
        salaryLabel = c.getString(c.getColumnIndexOrThrow("salary_label")),
        hotFilter = c.getString(c.getColumnIndexOrThrow("hot_filter")),
        financing = c.getString(c.getColumnIndexOrThrow("financing")),
        publishDate = c.getString(c.getColumnIndexOrThrow("publish_date")),
        activeStatus = c.getString(c.getColumnIndexOrThrow("active_status")),
        extraTags = c.getString(c.getColumnIndexOrThrow("extra_tags")),
        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
    )

    private fun readRule(c: Cursor): FollowUpRule = FollowUpRule(
        accountId = c.getLong(c.getColumnIndexOrThrow("account_id")),
        enabled = c.getInt(c.getColumnIndexOrThrow("enabled")) == 1,
        delayHours = c.getInt(c.getColumnIndexOrThrow("delay_hours")),
        maxCount = c.getInt(c.getColumnIndexOrThrow("max_count")),
        minIntervalDays = c.getInt(c.getColumnIndexOrThrow("min_interval_days")),
        startMinute = c.getInt(c.getColumnIndexOrThrow("start_minute")),
        endMinute = c.getInt(c.getColumnIndexOrThrow("end_minute")),
        template = c.getString(c.getColumnIndexOrThrow("template")),
    )

    private fun readTemplate(c: Cursor): Template = Template(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        name = c.getString(c.getColumnIndexOrThrow("name")),
        scene = runCatching { TemplateScene.valueOf(c.getString(c.getColumnIndexOrThrow("scene"))) }.getOrDefault(TemplateScene.GREETING),
        content = c.getString(c.getColumnIndexOrThrow("content")),
        builtIn = c.getInt(c.getColumnIndexOrThrow("built_in")) == 1,
    )

    private fun readLog(c: Cursor): LogEntry = LogEntry(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        ts = c.getLong(c.getColumnIndexOrThrow("ts")),
        level = c.getString(c.getColumnIndexOrThrow("level")),
        message = c.getString(c.getColumnIndexOrThrow("message")),
        accountId = c.getLong(c.getColumnIndexOrThrow("account_id")),
    )

    companion object {
        const val KEY_AUTO_FOLLOW = "auto_follow"
        const val KEY_MY_NAME = "my_name"
        const val KEY_SEEDED = "seeded"
        const val KEY_ONBOARDING = "onboarding_done"
        const val KEY_INIT_SYNC = "init_sync_done"
        const val KEY_COMPANY_BLACKLIST = "company_blacklist"
        const val KEY_JOB_BLOCK_WORDS = "job_block_words"
        const val KEY_TAG_BLACKLIST = "tag_blacklist"
        const val KEY_GLOBAL_BLOCK_MIGRATED = "global_block_migrated"
        const val KEY_COMPANY_VAR_CLEANED = "company_var_cleaned"
        const val KEY_FOLLOWUP_TEMPLATE_RENAMED = "followup_template_renamed"
        const val KEY_BUILTIN_VAR_ORDER = "builtin_var_order"
        const val KEY_CUSTOM_VAR_ORDER = "custom_var_order"
        const val DEFAULT_FOLLOW_UP_TEMPLATE = "您好，之前投递了{岗位}的简历，想了解一下目前的进展，如有时间请回复，谢谢！"
    }
}
