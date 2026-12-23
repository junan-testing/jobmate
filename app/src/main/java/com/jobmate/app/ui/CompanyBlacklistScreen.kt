package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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

@Composable
fun CompanyBlacklistScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var editorOpen by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(
            title = "屏蔽公司",
            onBack = onBack,
            trailing = {
                IosIconButton(Icons.Filled.Add, "添加黑名单公司", onClick = {
                    editingTarget = null
                    input = ""
                    editorOpen = true
                })
            },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                "名单里的公司即使出现在搜索结果中也不会自动投递，支持公司全称或名称片段；消息同步记录到的公司也会一并过滤。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
            SectionHeader("已屏蔽公司（${data.companyBlacklist.size}）", Modifier.padding(start = 16.dp))
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                if (data.companyBlacklist.isEmpty()) {
                    Text(
                        "还没有屏蔽任何公司。点右上角 + 添加公司名称。",
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    data.companyBlacklist.forEachIndexed { index, company ->
                        if (index > 0) IosDivider(inset = 16.dp)
                        IosRow(
                            title = company,
                            subtitle = "即使搜索到也不会投递",
                            onClick = {
                                editingTarget = company
                                input = company
                                editorOpen = true
                            },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "编辑", fontSize = 13.sp, color = colors.accentText,
                                        modifier = Modifier.clickable {
                                            editingTarget = company
                                            input = company
                                            editorOpen = true
                                        }.padding(horizontal = 6.dp, vertical = 8.dp),
                                    )
                                    Text(
                                        "删除", fontSize = 13.sp, color = colors.red,
                                        modifier = Modifier.clickable { deleteTarget = company }
                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(80.dp))
        }
    }

    if (editorOpen) {
        val oldName = editingTarget
        IosDialog(
            title = if (oldName == null) "添加黑名单公司" else "编辑黑名单公司",
            onDismiss = { editorOpen = false },
            onConfirm = {
                val name = input.trim()
                if (name.isEmpty()) {
                    context.toast("请填写公司名称")
                } else {
                    scope.launch {
                        if (oldName == null) app.store.addBlacklistCompany(name)
                        else app.store.renameBlacklistCompany(oldName, name)
                        editorOpen = false
                        context.toast(if (oldName == null) "已加入黑名单：$name" else "已修改黑名单公司：$name")
                    }
                }
            },
            confirmText = "保存",
        ) {
            IosField(
                value = input,
                onValueChange = { input = it },
                placeholder = "例如：某某科技有限公司",
                label = "公司名称",
                required = true,
                hint = "必填：支持完整公司名或名称片段，模糊匹配",
            )
        }
    }

    deleteTarget?.let { target ->
        IosDialog(
            title = "移出黑名单",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                scope.launch {
                    app.store.removeBlacklistCompany(target)
                    deleteTarget = null
                    context.toast("已移出黑名单：$target")
                }
            },
            confirmText = "删除",
            dismissText = "取消",
            destructive = true,
        ) {
            Text(
                "确定将「$target」移出屏蔽公司吗？移出后搜索到该公司会重新参与投递。",
                fontSize = 14.sp, color = colors.secondary, lineHeight = 20.sp,
            )
        }
    }
}
