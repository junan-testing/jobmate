package com.jobmate.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.LoadedData
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

private data class BuiltinVar(val label: String, val desc: String)

private val BUILTIN_VARS = listOf(
    BuiltinVar("{岗位}", "当前投递/沟通的职位名称，投递和追聊时自动带入"),
    BuiltinVar("{公司}", "当前投递/沟通的公司名称，投递和追聊时自动带入"),
    BuiltinVar("{姓名}", "当前招聘平台账号昵称，投递和追聊时自动带入"),
)

@Composable
fun VariableManageScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    val nicknameValue = data.accounts.filter { it.enabled }
        .map { "${it.platform.label}：${it.nickname}" }
        .distinct()
        .joinToString(" / ")
        .ifBlank { "未设置启用账号昵称" }

    var editorOpen by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf<String?>(null) }
    var varName by remember { mutableStateOf("") }
    var varValue by remember { mutableStateOf("") }

    fun openEditor(name: String?, value: String) {
        editingName = name
        varName = name.orEmpty()
        varValue = value
        editorOpen = true
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(
            title = "话术变量",
            onBack = onBack,
            trailing = {
                IosIconButton(Icons.Filled.Add, "新建变量", onClick = { openEditor(null, "") })
            },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            SectionHeader("内置变量", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                BUILTIN_VARS.forEachIndexed { index, item ->
                    if (index > 0) IosDivider(inset = 50.dp)
                    IosRow(
                        icon = Icons.Filled.List,
                        title = item.label,
                        subtitle = if (item.label == "{姓名}") nicknameValue else item.desc,
                        showChevron = true,
                        onClick = {
                            runCatching {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("variable", item.label))
                            }
                            context.toast("已复制 ${item.label}")
                        },
                    )
                }
            }
            Text(
                "内置变量在投递、追聊、快捷回复时自动替换，点击可复制到剪贴板。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )

            SectionHeader("自定义变量", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                if (data.customVars.isEmpty()) {
                    Text(
                        "还没有自定义变量。点右上角 + 添加，例如变量名「城市」、值「深圳」，在话术里写 {城市} 即可自动替换。",
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    data.customVars.entries.forEachIndexed { index, (name, value) ->
                        if (index > 0) IosDivider(inset = 50.dp)
                        IosRow(
                            icon = Icons.Filled.List,
                            title = "{$name}",
                            subtitle = value.ifBlank { "（空）" },
                            onClick = { openEditor(name, value) },
                            trailing = {
                                IosIconButton(
                                    icon = Icons.Filled.Delete,
                                    contentDescription = "删除变量",
                                    onClick = {
                                        scope.launch {
                                            app.store.deleteCustomVar(name)
                                            context.toast("已删除变量 {$name}")
                                        }
                                    },
                                    tint = colors.red,
                                    size = 32.dp,
                                    background = false,
                                )
                            },
                        )
                    }
                }
            }
            Text(
                "自定义变量写成 {变量名}，可用在打招呼、追聊和快捷回复里；与内置变量同名时以内置变量为准。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(80.dp))
        }
    }

    if (editorOpen) {
        IosDialog(
            title = if (editingName == null) "新建变量" else "编辑变量",
            onDismiss = { editorOpen = false },
            onConfirm = {
                val name = varName.trim().removePrefix("{").removeSuffix("}").trim()
                val builtin = BUILTIN_VARS.any { it.label == "{$name}" }
                when {
                    name.isEmpty() -> context.toast("请填写变量名")
                    builtin -> context.toast("该名称是内置变量，无需新建")
                    name.length > 12 -> context.toast("变量名建议不超过 12 个字")
                    else -> {
                        scope.launch {
                            val old = editingName
                            if (!old.isNullOrBlank() && old != name) app.store.deleteCustomVar(old)
                            app.store.setCustomVar(name, varValue)
                            editorOpen = false
                            context.toast("变量 {$name} 已保存")
                        }
                    }
                }
            },
            confirmText = "保存",
        ) {
            IosField(
                value = varName,
                onValueChange = { varName = it },
                placeholder = "例如：城市",
                label = "变量名",
                required = true,
                hint = "必填：在话术中写作 {变量名}，最多 12 字",
            )
            IosField(
                value = varValue,
                onValueChange = { varValue = it },
                placeholder = "例如：深圳",
                label = "变量值",
                singleLine = false,
                minLines = 2,
            )
        }
    }
}
