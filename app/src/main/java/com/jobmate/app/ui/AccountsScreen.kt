package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.Account
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Platform
import com.jobmate.app.ui.components.EmptyState
import com.jobmate.app.ui.components.IosAvatar
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosPill
import com.jobmate.app.ui.components.IosSegmented
import com.jobmate.app.ui.components.IosSwitch
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun AccountsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors

    var showAdd by remember { mutableStateOf(false) }
    var addPlatform by remember { mutableStateOf(Platform.BOSS) }
    var addNickname by remember { mutableStateOf("") }
    var addNote by remember { mutableStateOf("") }

    var editing by remember { mutableStateOf<Account?>(null) }
    var editNickname by remember { mutableStateOf("") }
    var editNote by remember { mutableStateOf("") }

    var pendingDelete by remember { mutableStateOf<Account?>(null) }
    var busyId by remember { mutableStateOf(-1L) }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        SubNav(
            title = "账号",
            onBack = onBack,
            trailing = {
                IosIconButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "添加账号",
                    onClick = {
                        addPlatform = Platform.BOSS
                        addNickname = ""
                        addNote = ""
                        showAdd = true
                    },
                )
            },
        )

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            if (data.accounts.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Person,
                    title = "还没有账号",
                    message = "点击右上角添加账号。每个账号需要先在你手机上的 BOSS直聘 / 智联招聘 中登录，本应用不保存你的平台密码。",
                )
            }
            data.accounts.forEach { account ->
                IosCard(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IosAvatar(account.nickname, 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        account.nickname,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    if (account.deviceActive) IosPill("设备当前", colors.blue)
                                }
                                Text(
                                    listOf(account.platform.label, account.loginState.label, account.note)
                                        .filter { it.isNotBlank() }.joinToString(" · "),
                                    fontSize = 13.sp,
                                    color = colors.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IosSwitch(account.enabled) { checked ->
                                scope.launch { app.store.setAccountEnabled(account.id, checked) }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("启用该账号", fontSize = 15.sp, color = colors.text, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                editing = account
                                editNickname = account.nickname
                                editNote = account.note
                            }) {
                                Text("编辑", fontSize = 14.sp, color = colors.accentText)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IosButton(
                                text = "检测登录",
                                onClick = {
                                    if (busyId < 0) {
                                        busyId = account.id
                                        scope.launch {
                                            val result = app.engine.detectAccount(account.id)
                                            busyId = -1
                                            context.toast(result)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                style = IosButtonStyle.Secondary,
                                height = 38.dp,
                                loading = busyId == account.id,
                            )
                            IosButton(
                                text = "设为当前",
                                onClick = {
                                    if (busyId < 0) {
                                        busyId = account.id
                                        scope.launch {
                                            val result = app.engine.switchAccount(account.id)
                                            busyId = -1
                                            context.toast(result)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                style = IosButtonStyle.Secondary,
                                height = 38.dp,
                                enabled = busyId < 0 && !account.deviceActive,
                            )
                            IosButton(
                                text = "删除",
                                onClick = { pendingDelete = account },
                                modifier = Modifier.weight(1f),
                                style = IosButtonStyle.Danger,
                                height = 38.dp,
                            )
                        }
                    }
                }
            }
            Text(
                "说明：同一平台可在本应用登记多个账号，但招聘 App 同时只登录一个账号。切换账号时本应用会尝试在平台内切换，失败时请手动切换后再点「检测登录」。删除账号不会退出平台 App 中的登录。",
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showAdd) {
        IosDialog(
            title = "添加账号",
            onDismiss = { showAdd = false },
            onConfirm = {
                val platform = addPlatform
                val nickname = addNickname.trim().ifBlank { platform.label }
                val note = addNote.trim()
                scope.launch {
                    app.store.addAccount(platform, nickname, note)
                    showAdd = false
                    val launched = context.launchPackage(platform.packageName)
                    context.toast(
                        if (launched) {
                            "请在 ${platform.label} 中登录这个账号，登录后回来点「检测登录」，昵称会自动识别"
                        } else {
                            "请先安装 ${platform.label}，登录后回来点「检测登录」"
                        },
                    )
                }
            },
            confirmText = "添加",
        ) {
            IosSegmented(
                options = listOf("BOSS直聘", "智联招聘"),
                selectedIndex = if (addPlatform == Platform.BOSS) 0 else 1,
                onSelect = { addPlatform = if (it == 0) Platform.BOSS else Platform.ZHAOPIN },
            )
            IosField(
                value = addNickname,
                onValueChange = { addNickname = it },
                placeholder = "可不填，登录后自动识别",
                label = "账号昵称（可不填）",
            )
            IosField(
                value = addNote,
                onValueChange = { addNote = it },
                placeholder = "例如：手机尾号 1234",
                label = "备注（可选）",
            )
        }
    }

    editing?.let { account ->
        IosDialog(
            title = "编辑账号",
            onDismiss = { editing = null },
            onConfirm = {
                if (editNickname.isBlank()) {
                    context.toast("昵称不能为空")
                } else {
                    val target = account
                    val nickname = editNickname.trim()
                    val note = editNote.trim()
                    scope.launch {
                        app.store.updateAccount(target.id, nickname, note)
                        editing = null
                        context.toast("已保存")
                    }
                }
            },
        ) {
            IosField(
                value = editNickname,
                onValueChange = { editNickname = it },
                placeholder = "账号昵称",
                label = "账号昵称",
                required = true,
                hint = "必填：与招聘 App 内显示的昵称保持一致",
            )
            IosField(
                value = editNote,
                onValueChange = { editNote = it },
                placeholder = "备注",
                label = "备注（可选）",
            )
        }
    }

    pendingDelete?.let { account ->
        IosDialog(
            title = "删除账号",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                if (app.engine.state.value.running) {
                    context.toast("有任务正在运行，请先暂停后再删除账号")
                } else {
                    val target = account
                    scope.launch {
                        app.store.deleteAccount(target.id)
                        pendingDelete = null
                        context.toast("已删除账号及其本地记录")
                    }
                }
            },
            confirmText = "删除",
            destructive = true,
        ) {
            Text(
                "将删除「${account.nickname}」在本应用内的会话、消息、投递记录与海投任务。平台 App 内的登录状态不会改变。",
                fontSize = 14.sp,
                color = colors.secondary,
                lineHeight = 20.sp,
            )
        }
    }
}
