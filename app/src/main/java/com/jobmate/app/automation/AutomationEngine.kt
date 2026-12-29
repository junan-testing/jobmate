package com.jobmate.app.automation

import android.content.Context
import com.jobmate.app.data.DataStore
import com.jobmate.app.ui.NavigationBus
import com.jobmate.app.core.FollowUpPolicy
import com.jobmate.app.core.JobFilter
import com.jobmate.app.core.FilterProfile
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.LoginState
import com.jobmate.app.core.Platform
import com.jobmate.app.core.PlatformTimeParser
import com.jobmate.app.core.sanitizeJobText
import com.jobmate.app.core.LoopMath
import com.jobmate.app.core.ReplyState
import com.jobmate.app.core.Task
import com.jobmate.app.core.TaskStatus
import com.jobmate.app.core.TemplateRenderer
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.notify.JobMateNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 自动化编排：海投任务、定时追聊、手动发送、会话同步、账号切换。
 * 所有自动化操作串行执行（同一时间只跑一个），通过 runLock 互斥。
 */
class AutomationEngine(
    private val context: Context,
    private val store: DataStore,
    private val adapters: AdapterRegistry,
    private val notifier: JobMateNotifier,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val runLock = Mutex()
    private val _state = MutableStateFlow(EngineStateHolder.EMPTY)
    val state: StateFlow<EngineStateHolder.ViewState> = _state.asStateFlow()

    @Volatile private var cancelRequested = false
    @Volatile private var currentTaskId = 0L
    @Volatile private var pendingStartTaskId = 0L

    // ------------------------------------------------------------------
    // 海投
    // ------------------------------------------------------------------

    fun startTask(taskId: Long) {
        if (taskId <= 0L) return
        if (currentTaskId == taskId || pendingStartTaskId != 0L) return
        pendingStartTaskId = taskId
        scope.launch {
            // 暂停后旧任务可能还在做收尾：等待锁释放后再继续，而不是直接失败或把任务留在暂停状态
            val locked = withTimeoutOrNull(6_000) {
                runLock.lock()
                true
            } ?: false
            pendingStartTaskId = 0L
            if (!locked) {
                notifier.alert("已有任务在运行", "请等待当前任务结束后再继续投递")
                return@launch
            }
            currentTaskId = taskId
            cancelRequested = false
            _state.value = EngineStateHolder.ViewState(true, taskId, "海投 · 任务", "准备中")
            try {
                executeTask(taskId)
            } catch (e: Exception) {
                runCatching { store.log("ERROR", "海投异常：${e.message ?: "未知错误"}") }
                notifier.alert("海投任务已暂停", e.message ?: "请打开应用查看日志")
            } finally {
                if (currentTaskId == taskId) {
                    currentTaskId = 0L
                    cancelRequested = false
                    _state.value = EngineStateHolder.EMPTY
                }
                runLock.unlock()
            }
        }
    }

    fun pauseTask(taskId: Long) {
        if (taskId <= 0L) return
        if (currentTaskId == taskId) {
            cancelRequested = true
            _state.update { it.copy(step = "正在暂停…") }
        } else {
            scope.launch {
                // 只有在任务仍处于运行状态时才落为暂停，避免旧请求覆盖刚恢复的任务
                if (currentTaskId != taskId) {
                    val latest = store.data.value.tasks.firstOrNull { it.id == taskId }
                    if (latest?.status == TaskStatus.RUNNING) {
                        store.setTaskStatus(taskId, TaskStatus.PAUSED)
                    }
                }
            }
        }
    }

    private suspend fun executeTask(taskId: Long) {
        val task = store.getTask(taskId) ?: return
        val data = store.data.value
        val account = data.accounts.firstOrNull { it.id == task.accountId } ?: run {
            store.log("ERROR", "海投任务失败：关联账号不存在")
            store.setTaskStatus(taskId, TaskStatus.PAUSED)
            return
        }
        if (!account.enabled) {
            store.log("WARN", "账号「${account.nickname}」已停用，任务未执行", account.id)
            store.setTaskStatus(taskId, TaskStatus.PAUSED)
            return
        }
        val driver = AccessibilityBridge.driver() ?: run {
            store.log("ERROR", "无障碍服务未开启，无法执行海投", account.id)
            store.setTaskStatus(taskId, TaskStatus.PAUSED)
            notifier.alert("需要开启无障碍服务", "请在「我的 → 权限与设置」中开启海投助手无障碍服务")
            return
        }
        val adapter = adapters.get(account.platform)

        currentTaskId = taskId
        // cancelRequested 只由 startTask 在启动前清零；这里保留启动校验期间收到的暂停请求
        if (cancelRequested) {
            store.updateTaskProgress(taskId, status = TaskStatus.PAUSED)
            return
        }
        _state.value = EngineStateHolder.ViewState(true, taskId, "海投 · ${task.name}", "检查账号")
        store.setTaskStatus(taskId, TaskStatus.RUNNING)
        store.log("INFO", "开始海投：${task.name}（${account.platform.label} · ${account.nickname}）", account.id)

        var consecutiveFailures = 0
        try {
            // 1. 校验设备当前登录账号
            val current = try {
                adapter.detectAccountName(driver)
            } catch (e: Exception) {
                store.log("WARN", "账号检测失败：${e.message}", account.id)
                null
            }
            if (current == null) {
                val samePlatform = data.accounts.count { it.platform == account.platform && it.enabled }
                if (samePlatform <= 1) {
                    store.log("WARN", "${account.platform.label} 未读取到当前登录账号，按单账号继续执行", account.id)
                    store.setLoginState(account.id, LoginState.LOGGED_IN)
                } else {
                    store.setLoginState(account.id, LoginState.NEED_LOGIN)
                    throw AutomationException("${account.platform.label} 未登录，请先登录")
                }
            } else if (current != account.nickname) {
                val matched = data.accounts.firstOrNull { it.platform == account.platform && it.nickname == current }
                if (matched != null && matched.id != account.id) {
                    // 设备当前登录的是同平台另一个已登记账号，尝试切到任务指定的账号
                    val switched = adapter.switchAccount(driver, account)
                    if (!switched) {
                        store.log("WARN", "当前登录的是账号「$current」，与任务账号「${account.nickname}」不一致", account.id)
                        throw AutomationException("当前登录的是账号「$current」，请在 ${account.platform.label} 内切换到「${account.nickname}」后重试")
                    }
                    store.setLoginState(account.id, LoginState.LOGGED_IN)
                } else {
                    // 旧昵称或手填昵称与平台显示不一致：以当前登录账号为准，避免卡在“我的”页
                    store.setLoginState(account.id, LoginState.LOGGED_IN, current)
                    store.log("INFO", "账号昵称已按当前登录账号更新为「$current」，继续任务", account.id)
                }
            } else {
                store.setLoginState(account.id, LoginState.LOGGED_IN)
            }

            // 2. 本轮额度：任务投递上限减已执行数；重置进度后可重新投递
            val remaining = LoopMath.remainingDeliveries(task.deliveryCap, task.executed)
            if (remaining <= 0) {
                store.log("INFO", "已达任务投递上限（已投 ${task.executed} / 上限 ${task.deliveryCap}），无需继续投递", account.id)
                store.updateTaskProgress(taskId, status = TaskStatus.COMPLETED)
                return
            }

            // 3. 话术模板
            val greetingTemplate = task.greeting.ifBlank {
                data.templates.firstOrNull { it.scene == TemplateScene.GREETING }?.content
                    ?: "您好，我对贵公司的岗位很感兴趣，希望有机会进一步沟通，谢谢！"
            }
            // 单关键词：旧任务填了多个的只搜第一个，其余忽略；不填则浏览推荐职位
            val keyword = LoopMath.parseLines(task.keywords).firstOrNull() ?: ""
            val filterProfile: FilterProfile? = if (task.filterProfileId > 0) data.filterProfile(task.filterProfileId) else null
            var done = 0
            val blacklistNotified = HashSet<String>()
            val knownNotified = HashSet<String>()
            val blockedNotified = HashSet<String>()
            val tagNotified = HashSet<String>()
            // 岗位屏蔽词/标签黑名单为全局共用（所有任务与平台），不再读任务级字段
            val blockWords = data.jobBlockWords
            val tagBlacklist = data.tagBlacklist

            // 跳过提示：日志 + 悬浮窗 step + Toast，同一 key 只提示一次避免刷屏
            suspend fun notifySkip(msg: String, logMsg: String, key: String, notified: HashSet<String>) {
                if (!notified.add(key)) return
                store.log("INFO", logMsg, account.id)
                _state.update { it.copy(step = msg) }
                runCatching {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }

            suspend fun recoverAndReopen(keyword: String): Boolean {
                val restored = runCatching { adapter.recoverToJobList(driver) }.getOrDefault(false)
                if (!restored) {
                    store.log("WARN", "页面纠错失败：未能回到职位列表", account.id)
                    return false
                }
                // 如果已经回到原职位列表（有职位卡片），直接继续扫描，不再重新搜索关键词与套筛选
                val listReady = runCatching { adapter.scanJobs(driver) }.getOrDefault(emptyList()).isNotEmpty()
                if (listReady) {
                    store.log("INFO", "页面已恢复到原职位列表，无需重新搜索", account.id)
                    return true
                }
                store.log("INFO", "检测到页面偏离，已自动退回职位列表并重新搜索", account.id)
                return runCatching {
                    adapter.openSearch(driver, keyword) { cancelRequested }
                    if (filterProfile != null) {
                        _state.update { it.copy(step = "设置筛选条件") }
                        val warnings = adapter.applySearchFilters(driver, filterProfile) { cancelRequested }
                        if (warnings.isNotEmpty()) {
                            store.log("WARN", "筛选部分未生效：${warnings.joinToString("；")}", account.id)
                        }
                    }
                    true
                }.getOrElse { e ->
                    if (e is AutomationCancelledException) throw e
                    store.log("WARN", "重新打开搜索失败：${e.message}", account.id)
                    false
                }
            }

            _state.update { it.copy(step = if (keyword.isBlank()) "浏览推荐职位" else "搜索「$keyword」") }
            var opened = false
            var openAttempts = 0
            while (!opened) {
                try {
                    adapter.openSearch(driver, keyword) { cancelRequested }
                    if (filterProfile != null) {
                        _state.update { it.copy(step = "设置筛选条件") }
                        val warnings = adapter.applySearchFilters(driver, filterProfile) { cancelRequested }
                        if (warnings.isNotEmpty()) {
                            store.log("WARN", "筛选部分未生效：${warnings.joinToString("；")}", account.id)
                        }
                    }
                    opened = true
                } catch (e: AutomationCancelledException) {
                    throw e
                } catch (e: Exception) {
                    openAttempts++
                    store.log("WARN", "打开搜索被干扰（$openAttempts/2）：${e.message}", account.id)
                    if (openAttempts >= 2) throw e
                    driver.sleep(600)
                    runCatching { adapter.recoverToJobList(driver) }
                }
            }
            var scrollRounds = 0
            var recoveries = 0
            val handledKeys = HashSet<String>()

            while (!cancelRequested && done < remaining && scrollRounds < 40) {
                var jobs = try {
                    adapter.scanJobs(driver)
                } catch (e: AutomationCancelledException) {
                    throw e
                } catch (e: Exception) {
                    store.log("WARN", "扫描职位列表异常，尝试恢复：${e.message}", account.id)
                    if (recoveries < 3 && recoverAndReopen(keyword)) {
                        recoveries++
                        continue
                    }
                    throw AutomationException("扫描职位列表失败：${e.message ?: "未知错误"}")
                }
                if (jobs.isEmpty()) {
                    driver.sleep(450)
                    jobs = runCatching { adapter.scanJobs(driver) }.getOrDefault(emptyList())
                }
                if (jobs.isEmpty()) {
                    if (recoveries < 3 && recoverAndReopen(keyword)) {
                        recoveries++
                        consecutiveFailures = 0
                        // 恢复后不清零滚动轮次：40 轮上限按关键词累计，避免重复逐屏下拉
                        continue
                    }
                    val scrolledEmpty = runCatching { adapter.scrollJobs(driver) }.getOrDefault(false)
                    if (!scrolledEmpty) break
                    scrollRounds++
                    _state.update { it.copy(step = "正在浏览职位列表（第 ${scrollRounds + 1} 屏）") }
                    continue
                }
                var appliedThisRound = false
                var rescanNeeded = false
                val screenSkipReasons = LinkedHashMap<String, Int>()
                fun countScreenSkip(reason: String) {
                    screenSkipReasons[reason] = (screenSkipReasons[reason] ?: 0) + 1
                }

                for (job in jobs) {
                    if (cancelRequested || done >= remaining) break
                    if (job.key in handledKeys) {
                        countScreenSkip("已处理")
                        continue
                    }
                    handledKeys.add(job.key)
                    // 黑名单公司优先判断：命中时跳过并给出可见提示
                    if (store.isCompanyBlacklisted(job.company)) {
                        store.updateTaskProgress(taskId, addSkipped = 1)
                        countScreenSkip("黑名单公司")
                        val companyName = sanitizeJobText(job.company)
                        val msg = "已跳过黑名单公司：$companyName"
                        notifySkip(msg, "$msg（${sanitizeJobText(job.title)}）", companyName, blacklistNotified)
                        continue
                    }
                    if (store.hasApplication(account.id, job.key)) {
                        countScreenSkip("已投递职位")
                        continue
                    }
                    // 已投递/消息记录中的公司不再重复投递（名单可在“已投递公司名单”中删除或清空）
                    if (job.company.isNotBlank() && store.hasKnownCompany(account.id, job.company)) {
                        store.updateTaskProgress(taskId, addSkipped = 1)
                        countScreenSkip("已投递公司")
                        val companyName = sanitizeJobText(job.company)
                        val msg = "已跳过已投递公司：$companyName"
                        notifySkip(msg, "$msg（${sanitizeJobText(job.title)}）", companyName, knownNotified)
                        continue
                    }
                    // 岗位屏蔽词（列表阶段：职位名/公司/标签命中）
                    val blockedWord = JobFilter.matchedBlockWord(job, blockWords)
                    if (blockedWord != null) {
                        store.updateTaskProgress(taskId, addSkipped = 1)
                        countScreenSkip("屏蔽词")
                        val msg = "已跳过含屏蔽词「$blockedWord」的职位：${sanitizeJobText(job.title)}"
                        notifySkip(
                            msg,
                            "$msg（${sanitizeJobText(job.company)}）",
                            "${job.company}|$blockedWord",
                            blockedNotified,
                        )
                        continue
                    }
                    // 标签黑名单（职位卡片标签命中）
                    val blockedTag = JobFilter.matchedTagBlacklist(job, tagBlacklist)
                    if (blockedTag != null) {
                        store.updateTaskProgress(taskId, addSkipped = 1)
                        countScreenSkip("标签黑名单")
                        val msg = "已跳过含黑名单标签「$blockedTag」的职位：${sanitizeJobText(job.title)}"
                        notifySkip(
                            msg,
                            "$msg（${sanitizeJobText(job.company)}）",
                            "${job.company}|$blockedTag",
                            tagNotified,
                        )
                        continue
                    }
                    val excludeCompany = JobFilter.matchedExcludeCompany(job, task)
                    if (excludeCompany != null) {
                        store.updateTaskProgress(taskId, addSkipped = 1)
                        countScreenSkip("排除公司")
                        val msg = "已跳过排除公司：${sanitizeJobText(job.company)}"
                        notifySkip(
                            msg,
                            "$msg（${sanitizeJobText(job.title)}）",
                            job.company,
                            blacklistNotified,
                        )
                        continue
                    }
                    _state.update { it.copy(step = "投递：${sanitizeJobText(job.title)}") }
                    val rendered = TemplateRenderer.renderForJob(greetingTemplate, job, account.nickname, data.customVars)
                    val result = runCatching {
                        adapter.applyAndGreet(driver, job, rendered, blockWords) { cancelRequested }
                    }.getOrElse { e ->
                        if (e is AutomationCancelledException) {
                            ApplyResult(ApplyOutcome.CANCELLED, message = "已暂停")
                        } else {
                            ApplyResult(ApplyOutcome.FAILED, message = e.message ?: "未知错误")
                        }
                    }

                    when (result.outcome) {
                        ApplyOutcome.APPLIED -> {
                            if (result.message.contains("未能自动返回职位列表")) {
                                store.log("WARN", "打招呼后未返回职位列表，正在重试恢复", account.id)
                                runCatching { adapter.recoverToJobList(driver) }
                            }
                            val ts = System.currentTimeMillis()
                            val hr = result.hrName.ifBlank { pickHrName(job.tags) }
                            store.recordApplied(
                                account = account,
                                job = job,
                                hrName = hr,
                                greeting = if (result.greetingSent) rendered else "",
                                ts = ts,
                                greetingSent = result.greetingSent,
                            )
                            store.updateTaskProgress(taskId, addExecuted = 1, addSkipped = 0, addFailed = 0, lastRunAt = ts)
                            if (!result.greetingSent || result.message.isNotBlank()) {
                                store.log("WARN", "已投递 ${sanitizeJobText(job.company)} · ${sanitizeJobText(job.title)}：${result.message}", account.id)
                            }
                            done++
                            consecutiveFailures = 0
                            _state.update { it.copy(step = "已投递 ${sanitizeJobText(job.title)}（$done/$remaining）") }
                            store.log("INFO", "已投递：${sanitizeJobText(job.company)} · ${sanitizeJobText(job.title)}", account.id)
                            // 随机间隔，可被暂停打断
                            val wait = LoopMath.nextDelay(task.intervalMinMs, task.intervalMaxMs)
                            val waitStart = System.currentTimeMillis()
                            while (!cancelRequested && System.currentTimeMillis() - waitStart < wait) {
                                driver.sleep(250)
                            }
                            // 投递后只重新扫描当前这一屏，继续保持从上到下的顺序，不主动滚动
                            appliedThisRound = true
                            break
                        }
                        ApplyOutcome.ALREADY -> {
                            store.updateTaskProgress(taskId, addSkipped = 1)
                            countScreenSkip("已沟通")
                        }
                        ApplyOutcome.SKIPPED_BLOCKED -> {
                            // 职位详情含屏蔽词：计跳过并提示，不计失败
                            store.updateTaskProgress(taskId, addSkipped = 1)
                            countScreenSkip("详情屏蔽词")
                            val word = result.matchedWord.ifBlank { "屏蔽词" }
                            val msg = "已跳过含屏蔽词「$word」的职位：${sanitizeJobText(job.title)}"
                            notifySkip(
                                msg,
                                "$msg（${sanitizeJobText(job.company)}，职位详情命中）",
                                "${job.company}|$word",
                                blockedNotified,
                            )
                        }
                        ApplyOutcome.CANCELLED -> {
                            // 暂停中止：不计失败、不计跳过，结束本轮
                            store.log("INFO", "已暂停，未投递：${sanitizeJobText(job.company)} · ${sanitizeJobText(job.title)}", account.id)
                        }
                        ApplyOutcome.FAILED -> {
                            store.updateTaskProgress(taskId, addFailed = 1)
                            store.log("WARN", "投递失败：${sanitizeJobText(job.company)} · ${sanitizeJobText(job.title)}：${result.message}", account.id)
                            consecutiveFailures++
                            val pageIssue = result.message.contains("点击职位失败") ||
                                result.message.contains("未进入聊天页") ||
                                result.message.contains("列表中未找到职位") ||
                                result.message.contains("未找到沟通按钮")
                            val action = com.jobmate.app.core.AutomationGuards.failureAction(
                                consecutiveFailures, pageIssue, recoveries,
                            )
                            if (action == com.jobmate.app.core.AutomationGuards.FailureAction.RECOVER &&
                                recoverAndReopen(keyword)
                            ) {
                                recoveries++
                                consecutiveFailures = 0
                                // 恢复后不清零滚动轮次（见 BUG-031）
                                rescanNeeded = true
                            } else if (action == com.jobmate.app.core.AutomationGuards.FailureAction.TERMINATE) {
                                throw AutomationException(
                                    "连续 $consecutiveFailures 次投递失败且页面恢复未成功，已暂停：${result.message}",
                                )
                            }
                        }
                    }
                    if (rescanNeeded) break
                }
                // 刚刚有投递或页面已恢复：重新扫描当前屏，继续顺序处理其余职位
                if (appliedThisRound || rescanNeeded) continue
                if (cancelRequested || done >= remaining) break
                val scrolled = runCatching { adapter.scrollJobs(driver) }.getOrElse { e ->
                    store.log("WARN", "滚动职位列表异常：${e.message}", account.id)
                    false
                }
                if (screenSkipReasons.isNotEmpty()) {
                    val summary = screenSkipReasons.entries.joinToString("、") { "${it.key} ${it.value}" }
                    store.log(
                        "INFO",
                        "第 ${scrollRounds + 1} 屏职位已全部跳过（$summary）" +
                            if (scrolled) "，继续浏览下一屏" else "，已无更多职位",
                        account.id,
                    )
                }
                if (!scrolled) break
                scrollRounds++
                _state.update { it.copy(step = "正在浏览职位列表（第 ${scrollRounds + 1} 屏）") }
            }

            val finalStatus = if (cancelRequested) TaskStatus.PAUSED else TaskStatus.COMPLETED
            store.updateTaskProgress(taskId, status = finalStatus)
            store.log("INFO", "海投结束：本轮投递 $done 条，状态${finalStatus.label}", account.id)
        } catch (e: AutomationCancelledException) {
            store.log("INFO", "海投已暂停", account.id)
            store.setTaskStatus(taskId, TaskStatus.PAUSED)
        } catch (e: Exception) {
            if (cancelRequested) {
                store.log("INFO", "海投已暂停", account.id)
                store.setTaskStatus(taskId, TaskStatus.PAUSED)
            } else {
                store.log("ERROR", "海投中断：${e.message ?: "未知错误"}", account.id)
                store.setTaskStatus(taskId, TaskStatus.PAUSED)
                notifier.alert("海投任务已暂停", e.message ?: "请打开应用查看日志")
            }
        } finally {
            val canceledByUser = cancelRequested
            if (canceledByUser) {
                // 暂停时把招聘 App 恢复到职位列表，保证点击「继续投递」时从干净页面重新开始
                runCatching {
                    withTimeoutOrNull(2_500) { adapter.recoverToJobList(driver) }
                }
            }
            currentTaskId = 0L
            cancelRequested = false
            _state.value = EngineStateHolder.EMPTY
            if (!canceledByUser) {
                val back = runCatching { driver.launchApp(context.packageName) }.getOrDefault(false)
                if (!back) runCatching { store.log("WARN", "自动返回海投助手失败") }
            }
        }
    }

    // ------------------------------------------------------------------
    // 追聊
    // ------------------------------------------------------------------

    fun runFollowUps(manual: Boolean = false, accountId: Long? = null) {
        scope.launch {
            if (!runLock.tryLock()) {
                if (manual) notifier.alert("已有任务在运行", "请等待当前任务完成后再追聊")
                return@launch
            }
            try {
                executeFollowUps(manual, accountId)
            } catch (e: Exception) {
                runCatching { store.log("ERROR", "追聊异常：${e.message ?: "未知错误"}") }
                if (manual) notifier.alert("追聊中断", e.message ?: "请打开应用查看日志")
            } finally {
                runLock.unlock()
            }
        }
    }

    private suspend fun executeFollowUps(manual: Boolean, accountId: Long?) {
        val driver = AccessibilityBridge.driver() ?: run {
            if (manual) notifier.alert("需要开启无障碍服务", "请在「我的 → 权限与设置」中开启")
            return
        }
        store.reload()
        val data: LoadedData = store.data.value
        val due = FollowUpPolicy.dueConversations(data.conversations, data.rules, System.currentTimeMillis(), accountId)
        if (due.isEmpty()) {
            if (manual) notifier.alert("没有待追聊的会话", "符合追聊条件的会话为 0")
            return
        }

        currentTaskId = 0L
        cancelRequested = false
        _state.value = EngineStateHolder.ViewState(true, 0, "定时追聊", "待追聊 ${due.size} 条")
        var sent = 0
        var failed = 0
        var consecutiveSendFailures = 0
        try {
            val byAccount = due.groupBy { it.accountId }
            for ((accId, convs) in byAccount) {
                if (cancelRequested) break
                val account = data.accounts.firstOrNull { it.id == accId } ?: continue
                if (!account.enabled) continue
                val adapter = adapters.get(account.platform)

                val current = adapter.detectAccountName(driver)
                if (current != account.nickname) {
                    val switched = adapter.switchAccount(driver, account)
                    if (!switched) {
                        store.log("WARN", "跳过账号「${account.nickname}」的追聊：当前登录账号为「${current ?: "未登录"}」", accId)
                        failed += convs.size
                        continue
                    }
                }

                for (conv in convs) {
                    if (cancelRequested) break
                    val freshData = store.data.value
                    val freshConv = freshData.conversations.firstOrNull { it.id == conv.id } ?: continue
                    val freshRule = freshData.rules[accId]
                    val decision = FollowUpPolicy.decide(freshConv, freshRule, System.currentTimeMillis())
                    if (!decision.eligible) continue

                    val template = freshRule?.template?.ifBlank { null }
                        ?: DataStore.DEFAULT_FOLLOW_UP_TEMPLATE
                    val text = TemplateRenderer.renderForConversation(
                        template, freshConv,
                        freshData.account(freshConv.accountId)?.nickname ?: freshData.myName,
                        freshData.customVars,
                    )
                    if (cancelRequested) break
                    _state.update { it.copy(step = "追聊：${freshConv.hrName}") }
                    val openResult = runCatching { adapter.openConversation(driver, freshConv) }
                    val opened = openResult.getOrElse { e ->
                        store.log("ERROR", "打开会话异常：${freshConv.company} · ${freshConv.hrName}：${e.message}", accId)
                        false
                    }
                    if (!opened) {
                        failed++
                        val companyName = sanitizeJobText(freshConv.company)
                        val hrName = sanitizeJobText(freshConv.hrName)
                        val notFound = openResult.isSuccess && adapter.lastConversationNotFound()
                        val skipMsg = if (notFound) {
                            // 平台中确实找不到该 HR/公司：移出待追聊列表，保留原会话和投递记录
                            runCatching { store.removeFromFollowUp(freshConv.id) }
                            "追聊跳过：$companyName · $hrName 未找到匹配的 HR 和公司，已从待追聊列表移除"
                        } else {
                            "追聊跳过：$companyName · $hrName 打开会话失败，稍后重试"
                        }
                        store.log("WARN", skipMsg, accId)
                        _state.update { it.copy(step = skipMsg) }
                        runCatching {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                android.widget.Toast.makeText(context, skipMsg, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        continue
                    }
                    if (cancelRequested) break
                    val ok = runCatching { adapter.sendText(driver, freshConv, text) }.getOrElse { e ->
                        store.log("ERROR", "追聊发送失败：${freshConv.company} · ${freshConv.hrName}：${e.message}", accId)
                        false
                    }
                    if (ok) {
                        consecutiveSendFailures = 0
                        store.markFollowed(freshConv.id, text, System.currentTimeMillis(), "FOLLOW_UP")
                        sent++
                        store.log("INFO", "已追聊：${freshConv.company} · ${freshConv.hrName}", accId)
                    } else {
                        failed++
                        consecutiveSendFailures++
                        store.log("WARN", "追聊失败：${freshConv.company} · ${freshConv.hrName}", accId)
                        if (consecutiveSendFailures >= 2) throw AutomationException("连续追聊失败，已暂停")
                    }
                    val wait = LoopMath.nextDelay(6000, 12000)
                    var slept = 0L
                    while (slept < wait && !cancelRequested) {
                        val chunk = minOf(500L, wait - slept)
                        driver.sleep(chunk)
                        slept += chunk
                    }
                }
            }
        } catch (e: Exception) {
            if (cancelRequested) {
                store.log("INFO", "追聊已暂停")
            } else {
                store.log("ERROR", "追聊中断：${e.message ?: "未知错误"}")
                notifier.alert("追聊中断", e.message ?: "请打开应用查看日志")
            }
        } finally {
            currentTaskId = 0L
            cancelRequested = false
            _state.value = EngineStateHolder.EMPTY
            runCatching { driver.launchApp(context.packageName) }
            store.log("INFO", "追聊结束：成功 $sent 条，失败 $failed 条")
            if (manual || failed > 0) {
                notifier.alert("追聊完成", "成功 $sent 条，失败 $failed 条")
            }
        }
    }

    // ------------------------------------------------------------------
    // 手动发送（聊天页）
    // ------------------------------------------------------------------

    suspend fun sendManual(convId: Long, text: String): String? = sendFromUi(convId, text, followUp = false)

    suspend fun followUpNow(convId: Long): String? {
        val conv = store.data.value.conversations.firstOrNull { it.id == convId } ?: return "会话不存在"
        if (FollowUpPolicy.followedToday(conv, System.currentTimeMillis())) return "今天已经追聊过了"
        return sendFromUi(convId, "__FOLLOW_UP__", followUp = true)
    }

    private suspend fun sendFromUi(convId: Long, text: String, followUp: Boolean): String? {
        if (!followUp && text.isBlank()) return "消息内容为空"
        val driver = AccessibilityBridge.driver() ?: return "请先在「我的 → 权限与设置」中开启无障碍服务"
        if (!runLock.tryLock()) return "有自动化任务正在运行，请稍后再试"
        try {
            store.reload()
            val data = store.data.value
            val conv = data.conversations.firstOrNull { it.id == convId } ?: return "会话不存在"
            val account = data.account(conv.accountId) ?: return "账号不存在"
            val adapter = adapters.get(conv.platform)
            val content = if (followUp) {
                val rule = data.rules[conv.accountId]
                val template = rule?.template?.ifBlank { null } ?: DataStore.DEFAULT_FOLLOW_UP_TEMPLATE
                TemplateRenderer.renderForConversation(
                    template, conv,
                    data.account(conv.accountId)?.nickname ?: data.myName,
                    data.customVars,
                )
            } else {
                text.trim()
            }
            if (content.isBlank()) return "追聊话术为空，请先在「追聊规则」中设置模板"

            currentTaskId = -1L
            cancelRequested = false
            _state.value = EngineStateHolder.ViewState(true, 0, if (followUp) "追聊" else "发送消息", "打开 ${sanitizeJobText(conv.hrName)}")
            try {
                val current = adapter.detectAccountName(driver)
                if (current != account.nickname) {
                    val switched = adapter.switchAccount(driver, account)
                    if (!switched) return "当前${conv.platform.label}登录账号不是「${account.nickname}」，请先切换"
                }
                if (!adapter.openConversation(driver, conv)) return "未找到与「${sanitizeJobText(conv.hrName)}」的会话，请先在消息页同步"
                val ok = adapter.sendText(driver, conv, content)
                if (!ok) return "消息发送未确认，请检查平台界面"
                val ts = System.currentTimeMillis()
                if (followUp) {
                    store.markFollowed(conv.id, content, ts, "FOLLOW_UP_MANUAL")
                } else {
                    store.markOutbound(conv.id, content, ts, "MANUAL")
                }
                currentTaskId = 0L
                return null
            } catch (e: Exception) {
                store.log("ERROR", "${if (followUp) "追聊" else "发送消息"}失败：${e.message}")
                return e.message ?: "操作失败"
            } finally {
                currentTaskId = 0L
                _state.value = EngineStateHolder.EMPTY
                runCatching { driver.launchApp(context.packageName) }
            }
        } finally {
            runLock.unlock()
        }
    }

    // ------------------------------------------------------------------
    // 会话同步 / 账号检测与切换
    // ------------------------------------------------------------------

    fun cancelSync() {
        SyncProgressBus.requestCancel()
    }

    suspend fun syncConversations(label: String = "消息同步"): String {
        val driver = AccessibilityBridge.driver() ?: return "请先开启无障碍服务"
        if (!runLock.tryLock()) return "有任务正在运行，请稍后再试"
        var syncOk = false
        try {
            SyncProgressBus.start(label)
            store.mergeConversationsWithMissingCompany()
            store.reload()
            val data = store.data.value
            var updated = 0
            var failed = 0
            val enabledByPlatform = data.accounts.filter { it.enabled }.groupBy { it.platform }
            if (enabledByPlatform.isEmpty()) {
                return "未找到已启用的账号，请先在「我的 → 账号」添加账号"
            }
            // 首次初始化时账号可能尚未标记 deviceActive：优先取设备活跃账号，否则取该平台第一个已启用账号
            val activeByPlatform = enabledByPlatform.mapValues { entry ->
                entry.value.firstOrNull { it.deviceActive } ?: entry.value.first()
            }
            for ((platform, active) in activeByPlatform) {
                if (SyncProgressBus.cancelRequested) break
                val adapter = adapters.get(platform)
                SyncProgressBus.update(
                    platform = platform.label,
                    detail = "正在检测登录账号…",
                    pages = 0,
                    conversations = 0,
                    companies = 0,
                )
                try {
                    val current = try {
                        adapter.detectAccountName(driver)
                    } catch (e: Exception) {
                        store.log("WARN", "账号检测失败：${e.message}", active.id)
                        null
                    }
                    if (current == null) {
                        val samePlatform = data.accounts.count { it.platform == platform && it.enabled }
                        if (samePlatform <= 1) {
                            store.log("WARN", "同步 ${platform.label}：未读取到当前登录账号，按单账号继续", active.id)
                        } else {
                            store.log("WARN", "同步跳过 ${platform.label}：未检测到登录账号", active.id)
                            failed++
                            continue
                        }
                    } else
                    if (current != active.nickname) {
                        val badNames = listOf("开通", "VIP", "vip", "会员", "权益", "续费", "升级", "首页", "发现", "消息", "职位")
                        val looksBad = active.nickname.isBlank() || active.nickname == platform.label ||
                            badNames.any { active.nickname.contains(it) }
                        if (looksBad) {
                            // 旧版本误识别出的昵称（如“已开通 VIP”）自动纠正
                            store.setLoginState(active.id, LoginState.LOGGED_IN, current)
                        } else {
                            val matched = data.accounts.firstOrNull { it.platform == platform && it.nickname == current }
                            if (matched != null) {
                                if (!matched.deviceActive) store.setDeviceActive(matched.id)
                                store.log("WARN", "同步跳过 ${platform.label}：当前登录的是账号「$current」，设备当前账号已同步为该账号", active.id)
                            } else {
                                // 未匹配到其他账号：以当前登录账号为准纠正昵称后继续同步
                                store.setLoginState(active.id, LoginState.LOGGED_IN, current)
                                store.log("INFO", "账号昵称已按当前登录账号更新为「$current」", active.id)
                            }
                            if (store.data.value.accounts.any { it.platform == platform && it.nickname == current && it.id != active.id }) {
                                failed++
                                continue
                            }
                        }
                    }
                    if (SyncProgressBus.cancelRequested) break
                    val scanned = adapter.scanConversations(driver)
                    if (SyncProgressBus.cancelRequested) break
                    if (platform == Platform.ZHAOPIN) {
                        store.sanitizeZhaopinConversations(active.id)
                    }
                    store.removeMalformedConversations(active.id, platform)
                    for (s in scanned) {
                        // 数据日期一并同步：优先用平台列表显示的时间，解析不了才用同步时刻
                        val syncNow = System.currentTimeMillis()
                        val platformTs = PlatformTimeParser.parse(s.timeText, syncNow)
                        val changed = store.upsertScannedConversation(
                            accountId = active.id,
                            platform = platform,
                            hrName = s.hrName,
                            company = s.company,
                            jobTitle = s.jobTitle,
                            preview = s.preview,
                            ts = platformTs ?: syncNow,
                            unread = s.unread,
                            previewIsOurs = s.previewIsOurs,
                            salary = s.salary,
                            tsIsPlatformTime = platformTs != null,
                            platformTimeText = s.timeText.trim(),
                        )
                        if (changed) updated++
                    }
                    // 同步成功且读取到会话时，清理该账号平台下已不在平台列表中的旧会话。
                    val removedStale = if (scanned.isNotEmpty()) {
                        store.pruneStaleConversations(active.id, platform, scanned)
                    } else 0
                    if (removedStale > 0) {
                        store.log("INFO", "同步 ${platform.label}：清理 $removedStale 条已失效会话", active.id)
                    }
                    // 智联消息列表没有公司字段：同步后从已保存的会话（来自投递记录等）补齐公司名称
                    val storedCompanies = store.data.value.conversations
                        .filter { it.accountId == active.id && it.platform == platform && it.company.isNotBlank() }
                        .map { it.company.trim() }
                    val companies = (scanned.map { it.company.trim() } + storedCompanies)
                        .filter { it.isNotBlank() }.distinct()
                    SyncProgressBus.update(
                        platform = platform.label,
                        detail = "已读取 ${scanned.size} 条会话",
                        conversations = scanned.size,
                        companies = companies.distinct().size,
                    )
                    if (companies.isNotEmpty()) {
                        val inserted = store.recordKnownCompanies(active.id, platform, companies, "messages")
                        store.log(
                            "INFO",
                            "同步 ${platform.label}：记录 ${companies.distinct().size} 家公司（新增 $inserted）用于避免重复投递",
                            active.id,
                        )
                    }
                    store.log("INFO", "同步 ${platform.label}：扫描 ${scanned.size} 条会话", active.id)
                    if (scanned.isEmpty()) {
                        // 诊断：把消息页实际读到的文本分块写日志，方便定位格式差异
                        val sample = driver.allElements().map { it.text }.filter { it.isNotBlank() }.take(40).joinToString("/")
                        var pos = 0
                        var chunk = 0
                        while (pos < sample.length && chunk < 14) {
                            val end = minOf(pos + 36, sample.length)
                            store.log("DEBUG", "同步文本$chunk:" + sample.substring(pos, end), active.id)
                            pos = end
                            chunk++
                        }
                    }
                } catch (e: Exception) {
                    failed++
                    store.log("ERROR", "同步 ${platform.label} 失败：${e.message}", active.id)
                }
            }
            if (SyncProgressBus.cancelRequested) {
                store.log("INFO", "消息同步已暂停", 0L)
                return "同步已暂停"
            }
            syncOk = !(failed > 0 && failed >= activeByPlatform.size)
            return if (!syncOk) {
                "同步失败：$failed 个平台未同步，请检查无障碍与登录状态"
            } else {
                "同步完成：更新 $updated 条" + if (failed > 0) "，$failed 个平台未同步" else ""
            }
        } finally {
            SyncProgressBus.finish()
            runCatching { driver.launchApp(context.packageName) }
            if (syncOk) {
                runCatching { driver.waitForPackage(context.packageName, 4000) }
                NavigationBus.requestTasks()
            }
            runLock.unlock()
        }
    }

    suspend fun detectAccount(accountId: Long): String {
        val driver = AccessibilityBridge.driver() ?: return "请先开启无障碍服务"
        if (!runLock.tryLock()) return "有任务正在运行，请稍后再试"
        _state.value = EngineStateHolder.ViewState(true, -1, "检测登录", "打开招聘 App 读取当前登录账号…")
        try {
            val account = store.data.value.accounts.firstOrNull { it.id == accountId } ?: return "账号不存在"
            val adapter = adapters.get(account.platform)
            val name = try {
                adapter.detectAccountName(driver)
            } catch (e: Exception) {
                store.log("ERROR", "检测登录失败：${e.message}", accountId)
                null
            }
            store.log("INFO", if (name == null) "检测登录：未读取到昵称" else "检测登录：当前账号 $name", accountId)
            return if (name == null) {
                store.setLoginState(accountId, LoginState.NEED_LOGIN)
                "未检测到登录状态，请在 ${account.platform.label} 中登录"
            } else {
                val badNames = listOf("开通", "VIP", "vip", "会员", "权益", "续费", "升级", "职场人", "去招人", "首页", "发现", "消息", "职位")
                val matched = store.data.value.accounts.firstOrNull { it.platform == account.platform && it.nickname == name }
                when {
                    matched != null && matched.id != accountId -> {
                        store.setLoginState(matched.id, LoginState.LOGGED_IN, name)
                        if (!matched.deviceActive) store.setDeviceActive(matched.id)
                        "当前登录账号：$name（已同步到账号「$name」）"
                    }
                    matched != null -> {
                        store.setLoginState(accountId, LoginState.LOGGED_IN, name)
                        "当前登录账号：$name"
                    }
                    else -> {
                        val looksBad = account.nickname.isBlank() || account.nickname == account.platform.label ||
                            badNames.any { account.nickname.contains(it) }
                        store.setLoginState(accountId, LoginState.LOGGED_IN, if (looksBad) name else null)
                        when {
                            looksBad || account.nickname == name -> "当前登录账号：$name"
                            else -> "当前登录账号：$name（与账号「${account.nickname}」不一致，可点“编辑”修改昵称）"
                        }
                    }
                }
            }
        } finally {
            val back = runCatching { driver.launchApp(context.packageName) }.getOrDefault(false)
            if (!back) store.log("WARN", "自动返回海投助手失败")
            _state.value = EngineStateHolder.EMPTY
            runLock.unlock()
        }
    }

    suspend fun switchAccount(accountId: Long): String {
        val driver = AccessibilityBridge.driver() ?: return "请先开启无障碍服务"
        if (!runLock.tryLock()) return "有任务正在运行，请稍后再试"
        _state.value = EngineStateHolder.ViewState(true, -1, "切换账号", "在招聘 App 内切换登录账号…")
        try {
            val account = store.data.value.accounts.firstOrNull { it.id == accountId } ?: return "账号不存在"
            val adapter = adapters.get(account.platform)
            val ok = try {
                adapter.switchAccount(driver, account)
            } catch (e: Exception) {
                store.log("ERROR", "切换账号失败：${e.message}", accountId)
                false
            }
            return if (ok) {
                store.setDeviceActive(accountId)
                store.setLoginState(accountId, LoginState.LOGGED_IN)
                "已切换到 ${account.nickname}"
            } else {
                "自动切换未成功，请在 ${account.platform.label} 内手动切换到「${account.nickname}」后再试"
            }
        } finally {
            runCatching { driver.launchApp(context.packageName) }
            _state.value = EngineStateHolder.EMPTY
            runLock.unlock()
        }
    }

    fun stopCurrent() {
        cancelRequested = true
        _state.update { it.copy(step = "正在暂停…") }
    }
}

object EngineStateHolder {
    data class ViewState(val running: Boolean = false, val taskId: Long = 0, val label: String = "", val step: String = "")
    val EMPTY = ViewState()
}
