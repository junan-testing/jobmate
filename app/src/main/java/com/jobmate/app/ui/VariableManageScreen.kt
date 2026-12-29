package com.jobmate.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jobmate.app.core.LoadedData
import com.jobmate.app.core.VariableOrder
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosSearchField
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.StyledFeatureIcon
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class BuiltinVar(val label: String, val desc: String)

private val BUILTIN_VARS = listOf(
    BuiltinVar("{岗位}", "当前投递/沟通的职位名称，投递和追聊时自动带入"),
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
    var query by remember { mutableStateOf("") }

    val builtinVars = VariableOrder.applyOrder(BUILTIN_VARS, data.builtinVarOrder) { it.label }
    val customEntries = data.customVars.entries.toList()
    val filteredCustom = if (query.isBlank()) {
        customEntries
    } else {
        val q = query.trim()
        customEntries.filter {
            it.key.contains(q, ignoreCase = true) || it.value.contains(q, ignoreCase = true)
        }
    }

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
                DraggableVarList(
                    items = builtinVars,
                    keyOf = { it.label },
                    onReorder = { order -> scope.launch { app.store.saveBuiltinVarOrder(order) } },
                ) { item, dragHandle ->
                    VarRow(
                        title = item.label,
                        subtitle = if (item.label == "{姓名}") nicknameValue else item.desc,
                        dragHandle = dragHandle,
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
                "内置变量在投递、追聊、快捷回复时自动替换，点击可复制到剪贴板。长按左侧图标可拖拽调整顺序。",
                fontSize = 12.sp, color = colors.secondary, lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )

            SectionHeader("自定义变量", Modifier.padding(start = 16.dp))
            IosSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "搜索自定义变量",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                when {
                    customEntries.isEmpty() -> Text(
                        "还没有自定义变量。点右上角 + 添加，例如变量名「城市」、值「深圳」，在话术里写 {城市} 即可自动替换。",
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                    filteredCustom.isEmpty() -> Text(
                        "没有找到包含「${query.trim()}」的自定义变量，换个关键词或清空搜索。",
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                    else -> DraggableVarList(
                        items = filteredCustom,
                        keyOf = { it.key },
                        // 搜索过滤时顺序不完整，暂停拖拽，清空搜索后可拖
                        dragEnabled = query.isBlank(),
                        onReorder = { order -> scope.launch { app.store.saveCustomVarOrder(order) } },
                    ) { entry, dragHandle ->
                        VarRow(
                            title = "{${entry.key}}",
                            subtitle = entry.value.ifBlank { "（空）" },
                            dragHandle = dragHandle,
                            onClick = { openEditor(entry.key, entry.value) },
                            trailing = {
                                IosIconButton(
                                    icon = Icons.Filled.Delete,
                                    contentDescription = "删除变量",
                                    onClick = {
                                        scope.launch {
                                            app.store.deleteCustomVar(entry.key)
                                            context.toast("已删除变量 {${entry.key}}")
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
                "自定义变量写成 {变量名}，可用在打招呼、追聊和快捷回复里；与内置变量同名时以内置变量为准。长按左侧图标可拖拽调整顺序，仅限同类变量内。",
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

@Composable
private fun VarRow(
    title: String,
    subtitle: String,
    dragHandle: Modifier,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = Ios.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧图标即拖拽把手：长按拖动调整同类内顺序
        Box(
            dragHandle.size(36.dp),
            contentAlignment = Alignment.Center,
        ) {
            StyledFeatureIcon(icon = Icons.Filled.List, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.size(6.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = colors.secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (trailing != null) {
            Spacer(Modifier.size(8.dp))
            trailing()
        }
    }
}

/**
 * 同类内长按拖拽排序列表：拖动行跟随手指，目标位置显示虚线占位框，
 * 其余行让位；松手落位并回调新顺序。落位范围限制在本列表内，不能跨类。
 */
@Composable
private fun <T> DraggableVarList(
    items: List<T>,
    keyOf: (T) -> String,
    dragEnabled: Boolean = true,
    onReorder: (List<String>) -> Unit,
    rowContent: @Composable (T, Modifier) -> Unit,
) {
    val colors = Ios.colors
    val density = LocalDensity.current
    var rowHeightPx by remember { mutableFloatStateOf(0f) }
    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    val dragTarget = if (dragFrom >= 0) {
        VariableOrder.targetIndex(dragFrom, dragOffsetPx, rowHeightPx, items.size)
    } else {
        -1
    }

    Box {
        // 虚线位置预览：拖动时在目标落位处显示
        if (dragFrom >= 0 && rowHeightPx > 0f) {
            val placeholderHeight = with(density) { rowHeightPx.toDp() }
            Canvas(
                Modifier.fillMaxWidth().height(placeholderHeight)
                    .offset { IntOffset(0, (dragTarget * rowHeightPx).roundToInt()) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                drawRoundRect(
                    color = colors.accentText,
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    ),
                )
            }
        }
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) IosDivider(inset = 58.dp)
                val isDragged = index == dragFrom
                val shiftPx = when {
                    dragFrom < 0 || isDragged -> 0f
                    dragTarget > dragFrom && index in (dragFrom + 1)..dragTarget -> -rowHeightPx
                    dragTarget < dragFrom && index in dragTarget until dragFrom -> rowHeightPx
                    else -> 0f
                }
                val handleModifier = if (dragEnabled && items.size > 1) {
                    Modifier.pointerInput(keyOf(item), items.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragFrom = index
                                dragOffsetPx = 0f
                            },
                            onDragEnd = {
                                val from = dragFrom
                                val to = VariableOrder.targetIndex(from, dragOffsetPx, rowHeightPx, items.size)
                                dragFrom = -1
                                dragOffsetPx = 0f
                                if (from >= 0 && to != from) {
                                    onReorder(VariableOrder.move(items, from, to).map(keyOf))
                                }
                            },
                            onDragCancel = {
                                dragFrom = -1
                                dragOffsetPx = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetPx += dragAmount.y
                            },
                        )
                    }
                } else {
                    Modifier
                }
                Box(
                    Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .offset {
                            IntOffset(
                                0,
                                (if (isDragged) dragOffsetPx else shiftPx).roundToInt(),
                            )
                        }
                        .then(
                            if (isDragged) {
                                Modifier.shadow(6.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.card)
                            } else {
                                Modifier
                            },
                        )
                        .onSizeChanged { if (rowHeightPx == 0f) rowHeightPx = it.height.toFloat() },
                ) {
                    rowContent(item, handleModifier)
                }
            }
        }
    }
}
