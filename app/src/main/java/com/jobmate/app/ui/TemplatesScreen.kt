package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.Template
import com.jobmate.app.core.TemplateScene
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosSegmented
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

@Composable
fun TemplatesScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors

    var editorOpen by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf(0L) }
    var name by remember { mutableStateOf("") }
    var sceneIndex by remember { mutableStateOf(0) }
    var content by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Template?>(null) }

    fun openEditor(template: Template?) {
        editId = template?.id ?: 0L
        name = template?.name.orEmpty()
        sceneIndex = (template?.scene ?: TemplateScene.GREETING).ordinal
        content = template?.content.orEmpty()
        editorOpen = true
    }

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding().imePadding()) {
        SubNav(
            title = "话术模板",
            onBack = onBack,
            trailing = {
                IosIconButton(Icons.Filled.Add, "新建模板", onClick = { openEditor(null) })
            },
        )
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            TemplateScene.entries.forEach { scene ->
                val templates = data.templates.filter { it.scene == scene }
                SectionHeader(scene.label)
                IosCard(Modifier.padding(horizontal = 16.dp)) {
                    if (templates.isEmpty()) {
                        Text(
                            "暂无${scene.label}模板",
                            fontSize = 13.sp,
                            color = colors.secondary,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    templates.forEachIndexed { index, template ->
                        if (index > 0) IosDivider()
                        IosRow(
                            title = template.name,
                            subtitle = template.content,
                            onClick = { openEditor(template) },
                            trailing = {
                                IosIconButton(
                                    icon = Icons.Filled.Delete,
                                    contentDescription = "删除模板",
                                    onClick = { pendingDelete = template },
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
                "可用变量：{岗位} {公司} {姓名}。点击模板可编辑；打招呼模板用于海投，追聊模板用于定时追聊，快捷回复显示在聊天输入框上方。",
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (editorOpen) {
        IosDialog(
            title = if (editId == 0L) "新建模板" else "编辑模板",
            onDismiss = { editorOpen = false },
            onConfirm = {
                if (name.isBlank() || content.isBlank()) {
                    context.toast("请填写模板名称与内容")
                } else {
                    val template = Template(
                        id = editId,
                        name = name.trim(),
                        scene = TemplateScene.entries[sceneIndex],
                        content = content.trim(),
                    )
                    scope.launch {
                        app.store.saveTemplate(template)
                        editorOpen = false
                        context.toast("已保存")
                    }
                }
            },
            confirmText = "保存",
        ) {
            IosField(
                value = name,
                onValueChange = { name = it },
                placeholder = "模板名称",
                label = "名称",
                required = true,
                hint = "必填：用于在模板列表中识别",
            )
            IosSegmented(
                options = listOf("打招呼", "追聊", "快捷回复"),
                selectedIndex = sceneIndex,
                onSelect = { sceneIndex = it },
            )
            IosField(
                value = content,
                onValueChange = { content = it },
                placeholder = "话术内容",
                label = "内容",
                singleLine = false,
                minLines = 4,
                hint = "变量：{岗位} {公司} {姓名}",
                required = true,
            )
        }
    }

    pendingDelete?.let { template ->
        IosDialog(
            title = "删除模板",
            onDismiss = { pendingDelete = null },
            onConfirm = {
                val target = template
                scope.launch {
                    app.store.deleteTemplate(target.id)
                    pendingDelete = null
                    context.toast("已删除")
                }
            },
            confirmText = "删除",
            destructive = true,
        ) {
            Text(
                "删除「${template.name}」后，已使用该模板内容的任务与规则不受影响。",
                fontSize = 14.sp,
                color = colors.secondary,
                lineHeight = 20.sp,
            )
        }
    }
}
