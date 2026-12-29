package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import com.jobmate.app.core.JobFilter
import com.jobmate.app.core.LoadedData
import com.jobmate.app.ui.components.AppIcon
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosField
import com.jobmate.app.ui.components.IosIconButton
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.IosSearchField
import com.jobmate.app.ui.components.SectionHeader
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios
import kotlinx.coroutines.launch

/**
 * 屏蔽管理：索引页选模块，屏蔽公司 / 岗位屏蔽词 / 标签黑名单各一个独立页面，
 * 每页可搜索名单，附说明与职位卡片示例示意（高亮检查位置）。
 * 名单对所有海投任务与两个平台共用，存储与引擎逻辑不变。
 */
@Composable
fun BlockManageScreen(data: LoadedData, onBack: () -> Unit, onOpenModule: (String) -> Unit) {
    val colors = Ios.colors
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(title = "屏蔽管理", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                "三类名单对所有海投任务共用（BOSS直聘与智联招聘）：命中就跳过该职位。点进模块可搜索、增删改，并有示例说明查的是哪里。",
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                IosRow(
                    title = "屏蔽公司",
                    subtitle = "查职位卡片上的公司名称，命中不投递",
                    trailingText = "${data.companyBlacklist.size} 家",
                    showChevron = true,
                    onClick = { onOpenModule("blockCompany") },
                )
                IosDivider(inset = 16.dp)
                IosRow(
                    title = "岗位屏蔽词",
                    subtitle = "查职位名称、公司、标签与详情文字，命中跳过并提示",
                    trailingText = "${data.jobBlockWords.size} 个",
                    showChevron = true,
                    onClick = { onOpenModule("blockWords") },
                )
                IosDivider(inset = 16.dp)
                IosRow(
                    title = "标签黑名单",
                    subtitle = "只查卡片标签行的小标签，命中跳过并提示",
                    trailingText = "${data.tagBlacklist.size} 个",
                    showChevron = true,
                    onClick = { onOpenModule("blockTags") },
                )
            }
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
fun BlockCompanyScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    BlockListPage(
        title = "屏蔽公司",
        description = "检查职位卡片上的公司名称（下图红框处）。名单里的名称或片段被公司名包含时（不区分大小写），该职位直接跳过、不自动投递。支持公司全称或名称片段；消息同步记录到的公司也会一并过滤。所有海投任务与 BOSS直聘、智联招聘共用。",
        example = BlockExample.COMPANY,
        searchPlaceholder = "搜索屏蔽公司",
        countText = "已屏蔽公司（${data.companyBlacklist.size}）",
        emptyText = "还没有屏蔽任何公司。点右上角 + 添加公司名称。",
        noResultText = { "没有找到包含「$it」的公司，换个关键词或清空搜索。" },
        addTitle = "添加黑名单公司",
        editTitle = "编辑黑名单公司",
        fieldLabel = "公司名称",
        placeholder = "例如：某某科技有限公司",
        fieldHint = "必填：支持完整公司名或名称片段，模糊匹配",
        emptyInputToast = "请填写公司名称",
        addToast = { "已加入黑名单：$it" },
        editToast = { "已修改黑名单公司：$it" },
        deleteTitle = "移出黑名单",
        deleteMessage = { "确定将「$it」移出屏蔽公司吗？移出后搜索到该公司会重新参与投递。" },
        deleteToast = { "已移出黑名单：$it" },
        words = data.companyBlacklist,
        onAdd = { app.store.addBlacklistCompany(it) },
        onRename = { old, new -> app.store.renameBlacklistCompany(old, new) },
        onRemove = { app.store.removeBlacklistCompany(it) },
        onBack = onBack,
    )
}

@Composable
fun BlockWordsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    BlockListPage(
        title = "岗位屏蔽词",
        description = "检查职位名称、公司、卡片标签，以及点开后的职位详情文字（下图红框处）。任意位置包含屏蔽词（不区分大小写）就跳过该职位并提示命中的词。例如填「医疗」，职位名没写、但详情职责里写了医疗，同样跳过。所有海投任务与 BOSS直聘、智联招聘共用。",
        example = BlockExample.BLOCK_WORD,
        searchPlaceholder = "搜索岗位屏蔽词",
        countText = "已添加屏蔽词（${data.jobBlockWords.size}）",
        emptyText = "还没有添加屏蔽词。点右上角 + 添加，例如：汽车、整机系统、医疗。",
        noResultText = { "没有找到包含「$it」的屏蔽词，换个关键词或清空搜索。" },
        addTitle = "添加岗位屏蔽词",
        editTitle = "编辑岗位屏蔽词",
        fieldLabel = "屏蔽词",
        placeholder = "例如：汽车",
        fieldHint = "必填：职位名称、公司、标签或详情包含该词时跳过",
        emptyInputToast = "请填写屏蔽词",
        addToast = { "已添加岗位屏蔽词：$it" },
        editToast = { "已修改岗位屏蔽词：$it" },
        deleteTitle = "删除岗位屏蔽词",
        deleteMessage = { "确定删除「$it」吗？删除后含该词的职位会重新参与投递。" },
        deleteToast = { "已删除岗位屏蔽词：$it" },
        words = data.jobBlockWords,
        onAdd = { app.store.addJobBlockWord(it) },
        onRename = { old, new -> app.store.renameJobBlockWord(old, new) },
        onRemove = { app.store.removeJobBlockWord(it) },
        onBack = onBack,
    )
}

@Composable
fun BlockTagsScreen(data: LoadedData, onBack: () -> Unit) {
    val app = rememberApp()
    BlockListPage(
        title = "标签黑名单",
        description = "只检查职位卡片下方的标签行（下图红框处，一行最多 5 个小标签，如经验、学历、双休、技能）。任一标签包含黑名单词（不区分大小写）就跳过该职位并提示。HR、地点、公司融资与规模信息不在标签行，不会被这里检查。所有海投任务与 BOSS直聘、智联招聘共用。",
        example = BlockExample.TAG,
        searchPlaceholder = "搜索标签黑名单",
        countText = "已添加黑名单标签（${data.tagBlacklist.size}）",
        emptyText = "还没有添加黑名单标签。点右上角 + 添加，例如：猎头、外包。",
        noResultText = { "没有找到包含「$it」的标签词，换个关键词或清空搜索。" },
        addTitle = "添加标签黑名单",
        editTitle = "编辑标签黑名单",
        fieldLabel = "标签词",
        placeholder = "例如：猎头",
        fieldHint = "必填：职位卡片标签包含该词时跳过",
        emptyInputToast = "请填写标签词",
        addToast = { "已添加标签黑名单：$it" },
        editToast = { "已修改标签黑名单：$it" },
        deleteTitle = "删除标签黑名单",
        deleteMessage = { "确定删除「$it」吗？删除后含该词的职位会重新参与投递。" },
        deleteToast = { "已删除标签黑名单：$it" },
        words = data.tagBlacklist,
        onAdd = { app.store.addTagBlacklistWord(it) },
        onRename = { old, new -> app.store.renameTagBlacklistWord(old, new) },
        onRemove = { app.store.removeTagBlacklistWord(it) },
        onBack = onBack,
    )
}

private enum class BlockExample { COMPANY, BLOCK_WORD, TAG }

@Composable
private fun BlockListPage(
    title: String,
    description: String,
    example: BlockExample,
    searchPlaceholder: String,
    countText: String,
    emptyText: String,
    noResultText: (String) -> String,
    addTitle: String,
    editTitle: String,
    fieldLabel: String,
    placeholder: String,
    fieldHint: String,
    emptyInputToast: String,
    addToast: (String) -> String,
    editToast: (String) -> String,
    deleteTitle: String,
    deleteMessage: (String) -> String,
    deleteToast: (String) -> String,
    words: List<String>,
    onAdd: suspend (String) -> Unit,
    onRename: suspend (String, String) -> Unit,
    onRemove: suspend (String) -> Unit,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = Ios.colors
    var query by remember { mutableStateOf("") }
    var editorOpen by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var input by remember { mutableStateOf("") }
    val filtered = JobFilter.filterBlockList(words, query)

    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav(title = title, onBack = onBack) {
            IosIconButton(Icons.Filled.Add, addTitle, onClick = {
                editingTarget = null
                input = ""
                editorOpen = true
            })
        }
        IosSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = searchPlaceholder,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Text(
                description,
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            BlockExampleIllustration(example)
            SectionHeader(
                if (query.isBlank()) countText else "搜索结果（${filtered.size}）",
                Modifier.padding(start = 16.dp),
            )
            IosCard(Modifier.padding(horizontal = 16.dp)) {
                when {
                    words.isEmpty() -> Text(
                        emptyText,
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                    filtered.isEmpty() -> Text(
                        noResultText(query.trim()),
                        fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                    else -> filtered.forEachIndexed { index, word ->
                        if (index > 0) IosDivider(inset = 16.dp)
                        IosRow(
                            title = word,
                            onClick = {
                                editingTarget = word
                                input = word
                                editorOpen = true
                            },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier.size(38.dp).clip(CircleShape)
                                            .clickable {
                                                editingTarget = word
                                                input = word
                                                editorOpen = true
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AppIcon(
                                            res = R.drawable.ic_ix_edit,
                                            tint = colors.accentText,
                                            size = 21.dp,
                                            contentDescription = "编辑",
                                        )
                                    }
                                    Box(
                                        Modifier.size(38.dp).clip(CircleShape)
                                            .clickable { deleteTarget = word },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AppIcon(
                                            res = R.drawable.ic_ix_delete,
                                            tint = colors.red,
                                            size = 21.dp,
                                            contentDescription = "删除",
                                        )
                                    }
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
        val oldWord = editingTarget
        IosDialog(
            title = if (oldWord == null) addTitle else editTitle,
            onDismiss = { editorOpen = false },
            onConfirm = {
                val word = input.trim()
                if (word.isEmpty()) {
                    context.toast(emptyInputToast)
                } else {
                    scope.launch {
                        if (oldWord == null) onAdd(word) else onRename(oldWord, word)
                        editorOpen = false
                        // 搜索状态下保存了不匹配当前搜索词的条目：清空搜索让它可见
                        val cleared = query.isNotBlank() &&
                            JobFilter.filterBlockList(listOf(word), query).isEmpty()
                        if (cleared) query = ""
                        context.toast(
                            (if (oldWord == null) addToast(word) else editToast(word)) +
                                if (cleared) "，已清空搜索" else ""
                        )
                    }
                }
            },
            confirmText = "保存",
        ) {
            IosField(
                value = input,
                onValueChange = { input = it },
                placeholder = placeholder,
                label = fieldLabel,
                required = true,
                hint = fieldHint,
            )
        }
    }

    deleteTarget?.let { target ->
        IosDialog(
            title = deleteTitle,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                scope.launch {
                    onRemove(target)
                    deleteTarget = null
                    context.toast(deleteToast(target))
                }
            },
            confirmText = "删除",
            dismissText = "取消",
            destructive = true,
        ) {
            Text(
                deleteMessage(target),
                fontSize = 14.sp, color = colors.secondary, lineHeight = 20.sp,
            )
        }
    }
}

/** 示例示意：Compose 绘制的职位卡片（虚构数据，非平台截图），红框标出本模块检查的位置。 */
@Composable
private fun BlockExampleIllustration(example: BlockExample) {
    val colors = Ios.colors
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        ExampleJobCard(example)
        if (example == BlockExample.BLOCK_WORD) {
            Spacer(Modifier.height(10.dp))
            ExampleJobDetail()
        }
        Text(
            when (example) {
                BlockExample.COMPANY -> "红框为检查位置：公司名称包含名单里的名称或片段时跳过。"
                BlockExample.BLOCK_WORD -> "红框为检查位置：职位名称、公司、标签或详情文字包含屏蔽词时跳过。"
                BlockExample.TAG -> "红框为检查位置：标签行任一小标签包含黑名单词时跳过。"
            },
            fontSize = 12.sp, color = colors.secondary, lineHeight = 17.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun ExampleCardShell(caption: String, content: @Composable () -> Unit) {
    val colors = Ios.colors
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.card)
            .border(1.dp, colors.separator, RoundedCornerShape(14.dp))
            .padding(14.dp),
    ) {
        Text(caption, fontSize = 11.sp, color = colors.tertiary)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** 高亮框：检查位置用红框 + 浅红底标出；未高亮时只留同等内边距保持版式一致。 */
@Composable
private fun HighlightBox(highlighted: Boolean, content: @Composable () -> Unit) {
    val colors = Ios.colors
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (highlighted) Modifier
                    .background(colors.red.copy(alpha = 0.07f))
                    .border(1.5.dp, colors.red, RoundedCornerShape(8.dp))
                else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) { content() }
}

@Composable
private fun ExampleJobCard(example: BlockExample) {
    val colors = Ios.colors
    ExampleCardShell("BOSS直聘职位卡片 · 示例示意") {
        HighlightBox(highlighted = example == BlockExample.BLOCK_WORD) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "医疗设备软件测试工程师",
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = colors.text,
                    modifier = Modifier.weight(1f),
                )
                Text("13-18K", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.orange)
            }
        }
        Spacer(Modifier.height(4.dp))
        HighlightBox(highlighted = example == BlockExample.COMPANY) {
            Text("示例科技有限公司 · 深圳·龙华", fontSize = 13.sp, color = colors.secondary)
        }
        Spacer(Modifier.height(4.dp))
        HighlightBox(highlighted = example == BlockExample.TAG) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("3-5年", "大专", "双休", "五险一金", "功能测试").forEach { tag ->
                    Text(
                        tag, fontSize = 11.sp, color = colors.secondary,
                        modifier = Modifier.clip(RoundedCornerShape(5.dp))
                            .background(colors.fill)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(colors.fill),
                contentAlignment = Alignment.Center,
            ) {
                Text("王", fontSize = 11.sp, color = colors.secondary)
            }
            Spacer(Modifier.width(6.dp))
            Text("王女士 · 招聘专员", fontSize = 12.sp, color = colors.secondary)
            Spacer(Modifier.weight(1f))
            Text("今日活跃", fontSize = 11.sp, color = colors.green)
        }
    }
}

@Composable
private fun ExampleJobDetail() {
    val colors = Ios.colors
    ExampleCardShell("职位详情 · 示例示意") {
        Text("岗位职责", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.text)
        Spacer(Modifier.height(4.dp))
        HighlightBox(highlighted = true) {
            Text(
                buildAnnotatedString {
                    append("负责")
                    withStyle(SpanStyle(color = colors.red, fontWeight = FontWeight.Bold)) {
                        append("医疗")
                    }
                    append("设备软件的功能测试与缺陷跟踪，编写测试用例并跟进版本发布。")
                },
                fontSize = 13.sp, color = colors.secondary, lineHeight = 19.sp,
            )
        }
    }
}
