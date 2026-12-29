package com.jobmate.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jobmate.app.automation.AccessibilityBridge
import com.jobmate.app.automation.Permissions
import com.jobmate.app.JobMateApp
import com.jobmate.app.R
import com.jobmate.app.core.DateRangeFilter
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosTab
import com.jobmate.app.ui.components.IosTabBar
import com.jobmate.app.ui.theme.Ios
import com.jobmate.app.ui.theme.JobMateTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        setContent {
            val app = application as JobMateApp
            val themeData by app.store.data.collectAsStateWithLifecycle()
            JobMateTheme(themeConfig = themeData.themeConfig) {
                var showSplash by rememberSaveable { mutableStateOf(savedInstanceState == null) }
                Box(Modifier.fillMaxSize()) {
                    AppRoot()
                    if (showSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    }
                }
            }
        }
    }
}

private val MainTabs = listOf(
    IosTab("home", "首页", iconRes = R.drawable.ic_ix_home),
    IosTab("messages", "消息", iconRes = R.drawable.ic_ix_messages),
    IosTab("tasks", "海投", iconRes = R.drawable.ic_ix_send),
    IosTab("me", "设置", iconRes = R.drawable.ic_ix_settings),
)

@Composable
private fun FirstRunInitDialog(
    running: Boolean,
    result: String?,
    failed: Boolean,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = Ios.colors
    Dialog(
        onDismissRequest = { if (!running) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.card,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        ) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "首次使用初始化",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
                Spacer(Modifier.height(16.dp))
                if (running) {
                    CircularProgressIndicator(
                        color = colors.accentText,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "正在同步消息，并读取全部会话公司记录…",
                        fontSize = 14.sp,
                        color = colors.secondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                } else {
                    Text(
                        result.orEmpty(),
                        fontSize = 14.sp,
                        color = colors.text,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp,
                    )
                    Spacer(Modifier.height(18.dp))
                    if (failed) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IosButton(
                                "稍后",
                                onClick = onClose,
                                modifier = Modifier.weight(1f),
                                style = IosButtonStyle.Secondary,
                                height = 44.dp,
                            )
                            IosButton(
                                "重试",
                                onClick = onRetry,
                                modifier = Modifier.weight(1f),
                                height = 44.dp,
                            )
                        }
                    } else {
                        IosButton(
                            "好的",
                            onClick = onClose,
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val app = rememberApp()
    val data by app.store.data.collectAsStateWithLifecycle()
    val engine by app.engine.state.collectAsStateWithLifecycle()

    var tabKey by rememberSaveable { mutableStateOf("home") }
    var onboardStep by rememberSaveable { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    var route by rememberSaveable { mutableStateOf("tabs") }
    var routeId by rememberSaveable { mutableStateOf(0L) }
    var tasksSegment by rememberSaveable { mutableStateOf(0) }
    var messagesFilter by rememberSaveable { mutableStateOf(0) }
    var messagesPlatformFilter by rememberSaveable { mutableStateOf(0) }
    var tasksPlatformFilter by rememberSaveable { mutableStateOf(0) }
    var messagesQuery by rememberSaveable { mutableStateOf("") }
    var tasksQuery by rememberSaveable { mutableStateOf("") }
    var tasksDateFilter by rememberSaveable { mutableStateOf(DateRangeFilter.TODAY) }
    var messagesDateFilter by rememberSaveable { mutableStateOf(DateRangeFilter.ALL) }
    val homeRequests by NavigationBus.homeRequests.collectAsStateWithLifecycle()
    LaunchedEffect(homeRequests) {
        if (homeRequests > 0L) {
            route = "tabs"
            tabKey = "home"
        }
    }
    val tasksRequests by NavigationBus.tasksRequests.collectAsStateWithLifecycle()
    LaunchedEffect(tasksRequests) {
        if (tasksRequests > 0L) {
            route = "tabs"
            tabKey = "tasks"
            app.store.reload()
        }
    }

    // 权限状态：每次回到前台刷新
    var permsTick by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) permsTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val accessibilityOn = remember(permsTick) {
        Permissions.accessibilityEnabled(context) || AccessibilityBridge.connected
    }
    val notifListenerOn = remember(permsTick) { Permissions.notificationListenerEnabled(context) }

    // 首次使用初始化：自动同步一次消息（并记录全部会话公司，用于后续避免重复投递）
    var initRunning by remember { mutableStateOf(false) }
    var initResult by remember { mutableStateOf<String?>(null) }
    var initFailed by remember { mutableStateOf(false) }
    var initAttempt by remember { mutableStateOf(0) }
    val enabledAccounts = data.accounts.filter { it.enabled }
    LaunchedEffect(
        route, data.onboardingDone, data.initSyncDone, enabledAccounts.size,
        accessibilityOn, initAttempt,
    ) {
        if (route == "tabs" && data.onboardingDone && !data.initSyncDone &&
            enabledAccounts.isNotEmpty() && accessibilityOn && !initRunning && !initFailed
        ) {
            initRunning = true
            val result = runCatching { app.engine.syncConversations("首次使用初始化") }
                .getOrElse { "初始化同步失败：${it.message ?: "未知错误"}" }
            initRunning = false
            if (result.startsWith("同步完成")) {
                app.store.setInitialSyncDone()
                initResult = "$result\n首次初始化已完成，并已记录消息列表中的公司"
            } else {
                initFailed = true
                initResult = result
            }
        }
    }

    fun navigate(name: String, id: Long = 0L) {
        route = name
        routeId = id
    }

    fun backToTabs() {
        route = "tabs"
    }

    BackHandler(enabled = route != "tabs") {
        if (route in setOf("blockCompany", "blockWords", "blockTags")) navigate("blockManage") else backToTabs()
    }

    Box(Modifier.fillMaxSize().background(Ios.colors.bg)) {
        Box(Modifier.fillMaxSize()) {
                when (route) {
                    "tabs" -> if (!data.onboardingDone) {
                        GuideScreen(
                            accessibilityOn = accessibilityOn,
                            notifListenerOn = notifListenerOn,
                            onBack = { scope.launch { app.store.setOnboardingDone() } },
                            onFinish = { scope.launch { app.store.setOnboardingDone() } },
                        )
                    } else when (tabKey) {
                        "home" -> HomeScreen(
                            data = data,
                            engine = engine,
                            accessibilityOn = accessibilityOn,
                            notifListenerOn = notifListenerOn,
                            onOpenChat = { navigate("chat", it) },
                            onOpenTasks = { tabKey = "tasks"; tasksSegment = 1 },
                            onOpenTodayApplied = {
                                tabKey = "tasks"
                                tasksSegment = 1
                                tasksPlatformFilter = 0
                                tasksQuery = ""
                                tasksDateFilter = DateRangeFilter.TODAY
                            },
                            onOpenMessagesFilter = { filter ->
                                tabKey = "messages"
                                messagesFilter = filter
                                messagesPlatformFilter = 0
                                messagesQuery = ""
                                messagesDateFilter = DateRangeFilter.ALL
                            },
                            onNewTask = { navigate("taskEdit", 0L) },
                            onOpenAccounts = { navigate("accounts") },
                            onOpenPermissions = {
                                // 横幅文案按缺失的权限切换，跳转也必须跟着切换：
                                // 无障碍未开先去无障碍设置，只缺消息读取时去通知使用权设置。
                                if (!accessibilityOn) {
                                    if (!context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                                        context.toast("请在系统设置中开启无障碍服务")
                                    }
                                } else if (!notifListenerOn) {
                                    if (!context.openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) {
                                        context.toast("请在系统设置中开启通知使用权")
                                    }
                                }
                            },
                        )
                        "messages" -> MessagesScreen(
                            data = data,
                            accessibilityOn = accessibilityOn,
                            filter = messagesFilter,
                            onFilterChange = { newFilter ->
                                messagesFilter = newFilter
                                if (newFilter == 3 ||
                                    (newFilter == 2 && messagesDateFilter == DateRangeFilter.LAST_30_DAYS)
                                ) {
                                    messagesDateFilter = DateRangeFilter.ALL
                                }
                            },
                            platformFilter = messagesPlatformFilter,
                            onPlatformFilterChange = { messagesPlatformFilter = it },
                            searchQuery = messagesQuery,
                            onSearchQueryChange = { messagesQuery = it },
                            dateFilter = messagesDateFilter,
                            onDateFilterChange = { messagesDateFilter = it },
                            onOpenChat = { navigate("chat", it) },
                            onOpenPermissions = {
                                if (!context.openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)) {
                                    context.toast("请在系统设置中开启无障碍服务")
                                }
                            },
                        )
                        "tasks" -> TasksScreen(
                            data = data,
                            engine = engine,
                            segment = tasksSegment,
                            onSegmentChange = { tasksSegment = it },
                            platformFilter = tasksPlatformFilter,
                            onPlatformFilterChange = { tasksPlatformFilter = it },
                            searchQuery = tasksQuery,
                            onSearchQueryChange = { tasksQuery = it },
                            dateFilter = tasksDateFilter,
                            onDateFilterChange = { tasksDateFilter = it },
                            onNewTask = { navigate("taskEdit", 0L) },
                            onEditTask = { navigate("taskEdit", it) },
                            onOpenChat = { navigate("chat", it) },
                        )
                        "me" -> MeScreen(
                            data = data,
                            accessibilityOn = accessibilityOn,
                            notifListenerOn = notifListenerOn,
                            onOpenAccounts = { navigate("accounts") },
                            onOpenTemplates = { navigate("templates") },
                            onOpenRules = { navigate("rules") },
                            onOpenLogs = { navigate("logs") },
                            onOpenComponents = { navigate("automationComponents") },
                            onOpenAppearance = { navigate("appearance") },
                            onOpenGuide = { navigate("guide") },
                            onOpenPrivacy = { navigate("privacy") },
                            onOpenAbout = { navigate("about") },
                            onOpenVariables = { navigate("variables") },
                            onOpenBlockManage = { navigate("blockManage") },
                            onOpenAppliedCompanies = { navigate("appliedCompanies") },
                        )
                    }
                    "chat" -> ChatScreen(routeId, data, onBack = { backToTabs() })
                    "taskEdit" -> TaskWizardScreen(routeId, data, engineBusy = engine.running, onBack = { backToTabs() })
                    "accounts" -> AccountsScreen(data, onBack = { backToTabs() })
                    "templates" -> TemplatesScreen(data, onBack = { backToTabs() })
                    "rules" -> RulesScreen(data, onBack = { backToTabs() })
                    "logs" -> LogsScreen(data, onBack = { backToTabs() })
                    "automationComponents" -> AutomationComponentsScreen(data, onBack = { backToTabs() })
                    "appearance" -> AppearanceSettingsScreen(data, onBack = { backToTabs() })
                    "guide" -> GuideScreen(
                        accessibilityOn = accessibilityOn,
                        notifListenerOn = notifListenerOn,
                        onBack = { backToTabs() },
                    )
                    "privacy" -> DataPrivacyScreen(onBack = { backToTabs() })
                    "about" -> AboutScreen(
                        onBack = { backToTabs() },
                        onOpenChangelog = { navigate("changelog") },
                        onOpenLicense = { navigate("license") },
                    )
                    "license" -> LicenseScreen(onBack = { backToTabs() })
                    "changelog" -> ChangelogScreen(onBack = { backToTabs() })
                    "variables" -> VariableManageScreen(data, onBack = { backToTabs() })
                    "blockManage" -> BlockManageScreen(data, onBack = { backToTabs() }, onOpenModule = { navigate(it) })
                    "blockCompany" -> BlockCompanyScreen(data, onBack = { navigate("blockManage") })
                    "blockWords" -> BlockWordsScreen(data, onBack = { navigate("blockManage") })
                    "blockTags" -> BlockTagsScreen(data, onBack = { navigate("blockManage") })
                    "appliedCompanies" -> AppliedCompaniesScreen(data, onBack = { backToTabs() })
                }
        }
        if (route == "tabs" && data.onboardingDone) {
            IosTabBar(
                tabs = MainTabs,
                selectedKey = tabKey,
                onSelect = { tabKey = it },
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
            )
        }
        if (initRunning || initResult != null) {
            FirstRunInitDialog(
                running = initRunning,
                result = initResult,
                failed = initFailed,
                onRetry = {
                    initResult = null
                    initFailed = false
                    initAttempt++
                },
                onClose = { initResult = null },
            )
        }
    }

    // 应用内纯文字提示（不带图标/表情）
    val toastMessage by ToastBus.messages.collectAsStateWithLifecycle()
    LaunchedEffect(toastMessage?.id) {
        val current = toastMessage ?: return@LaunchedEffect
        delay(2200)
        if (ToastBus.messages.value?.id == current.id) ToastBus.messages.value = null
    }
    toastMessage?.let { msg ->
        val hintBg = Ios.colors.hintBackground
        val hintText = if (hintBg.red * 0.299f + hintBg.green * 0.587f + hintBg.blue * 0.114f < 0.55f) {
            Color.White
        } else {
            Color(0xFF111827)
        }
        Box(
            Modifier.fillMaxSize().padding(bottom = 92.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Text(
                text = msg.text,
                color = hintText,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(hintBg.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }

    // 打开时刷新一次待追聊等统计
    LaunchedEffect(route, tabKey) {
        if (route == "tabs" && tabKey == "home") app.store.reload()
    }
}
