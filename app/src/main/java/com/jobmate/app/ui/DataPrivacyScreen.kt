package com.jobmate.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.core.BackupFormat
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.IosDialog
import com.jobmate.app.ui.components.IosDivider
import com.jobmate.app.ui.components.IosRow
import com.jobmate.app.ui.components.SubNav
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.jobmate.app.ui.theme.Ios

private data class PrivacyPoint(val title: String, val body: String)

@Composable
fun DataPrivacyScreen(onBack: () -> Unit) {
    val colors = Ios.colors
    val app = rememberApp()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    // 待确认导入的备份文本与解析结果；确认前不触碰现有数据。
    var pendingImport by remember { mutableStateOf<Pair<String, BackupFormat.BackupData>?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = runCatching {
                val version = context.packageManager
                    .getPackageInfo(context.packageName, 0).versionName ?: ""
                val json = app.store.exportBackupJson(version)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开所选文件")
                }
            }
            busy = false
            context.toast(
                if (result.isSuccess) "备份已导出"
                else "导出失败：${result.exceptionOrNull()?.message ?: "未知错误"}",
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = runCatching {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    } ?: error("无法打开所选文件")
                }
                // 先完整校验格式与版本，校验通过才弹确认框。
                text to BackupFormat.decode(text)
            }
            busy = false
            result.onSuccess { pendingImport = it }
                .onFailure {
                    context.toast(
                        (it as? BackupFormat.BackupException)?.message
                            ?: "导入失败：${it.message ?: "未知错误"}",
                    )
                }
        }
    }
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("数据与隐私", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "本页面说明海投助手的本地数据存储、系统权限用途、数据删除方式以及自动化功能的边界。",
                fontSize = 14.sp,
                color = colors.secondary,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            )

            BackupSection(
                busy = busy,
                onExport = {
                    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))
                    exportLauncher.launch("海投助手备份-$date.json")
                },
                onImport = { importLauncher.launch(arrayOf("*/*")) },
            )

            PrivacySection(
                title = "本地数据存储",
                subtitle = "应用采用本地 SQLite 数据库保存数据，不向自有服务器上传内容。",
                points = listOf(
                    PrivacyPoint(
                        "保存范围",
                        "账号登记信息、会话、消息、投递记录、海投任务、已投公司名单、话术模板、变量、筛选方案和运行日志。",
                    ),
                    PrivacyPoint(
                        "账号密码",
                        "招聘平台登录在官方 App 内完成，本应用不保存招聘平台的账号密码。",
                    ),
                    PrivacyPoint(
                        "网络权限",
                        "应用本身未申请联网权限。关于页中的 Gitee 链接会交由系统浏览器打开，由浏览器处理网络访问。",
                    ),
                ),
            )

            PrivacySection(
                title = "权限用途",
                subtitle = "以下系统权限仅在对应功能运行时使用。",
                points = listOf(
                    PrivacyPoint(
                        "无障碍服务",
                        "用于读取招聘 App 当前界面结构，并执行职位投递、发送招呼或追聊、页面切换等自动化操作。",
                    ),
                    PrivacyPoint(
                        "通知使用权",
                        "用于读取 BOSS直聘、智联招聘 的通知，同步会话消息和未读状态。",
                    ),
                    PrivacyPoint(
                        "系统通知权限",
                        "用于展示任务运行结果和待追聊提醒。拒绝后不影响本地数据保存，但可能收不到提醒。",
                    ),
                ),
            )

            PrivacySection(
                title = "数据保留与删除",
                subtitle = "不同删除操作影响的数据范围不同，请在操作前确认。",
                points = listOf(
                    PrivacyPoint(
                        "删除任务",
                        "删除任务但保留历史投递记录和消息；任务计数清空与任务删除是两个独立操作。",
                    ),
                    PrivacyPoint(
                        "删除账号",
                        "删除本机该账号关联的会话、消息、投递记录和海投任务；不会影响招聘平台内的账号。",
                    ),
                    PrivacyPoint(
                        "卸载或清除数据",
                        "会移除本机 SQLite 数据库和全部本地配置；操作前请先用上方「导出备份」保存数据，卸载后无法恢复。",
                    ),
                    PrivacyPoint(
                        "已投公司名单",
                        "支持单项删除或一键清空；名单清理不会删除历史投递记录和消息。",
                    ),
                ),
            )

            PrivacySection(
                title = "自动化与平台适配",
                subtitle = "自动化依赖招聘 App 的页面结构，存在被平台改版影响的情况。",
                points = listOf(
                    PrivacyPoint(
                        "界面适配",
                        "平台页面改版可能导致定位失效，可在「定位组件」调整定位，并在「运行日志」查看失败原因。",
                    ),
                    PrivacyPoint(
                        "任务暂停",
                        "遇到验证码、滑块、登录失效或平台额度提示时，请暂停任务并在对应招聘 App 内手动处理。",
                    ),
                    PrivacyPoint(
                        "使用范围",
                        "请在本人设备上使用，保持锁屏安全；可随时在系统设置中关闭无障碍服务和通知使用权。",
                    ),
                ),
            )

            Spacer(Modifier.height(36.dp))
        }
    }

    pendingImport?.let { (text, data) ->
        val exportedDate = if (data.exportedAt > 0) {
            java.time.Instant.ofEpochMilli(data.exportedAt)
                .atZone(java.time.ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        } else {
            "未知时间"
        }
        IosDialog(
            title = "导入备份？",
            onDismiss = { pendingImport = null },
            onConfirm = {
                pendingImport = null
                busy = true
                scope.launch {
                    val result = runCatching { app.store.importBackupJson(text) }
                    busy = false
                    context.toast(
                        if (result.isSuccess) "备份已导入"
                        else "导入失败，现有数据未被修改：${result.exceptionOrNull()?.message ?: "未知错误"}",
                    )
                }
            },
            confirmText = "覆盖导入",
            destructive = true,
        ) {
            Text(
                "备份导出于 $exportedDate" +
                    (if (data.appVersion.isNotBlank()) "（应用版本 ${data.appVersion}）" else "") +
                    "，含账号 ${data.rowCount("accounts")} 个、任务 ${data.rowCount("tasks")} 个、" +
                    "会话 ${data.rowCount("conversations")} 条、投递记录 ${data.rowCount("applications")} 条、" +
                    "已投公司 ${data.rowCount("known_companies")} 家。",
                fontSize = 14.sp,
                color = colors.secondary,
                lineHeight = 21.sp,
            )
            Text(
                "导入将覆盖当前全部数据（运行日志保留），且无法撤销。建议先导出一份当前数据的备份。",
                fontSize = 14.sp,
                color = colors.secondary,
                lineHeight = 21.sp,
            )
        }
    }
}

@Composable
private fun PrivacySection(
    title: String,
    subtitle: String,
    points: List<PrivacyPoint>,
) {
    val colors = Ios.colors
    Column(Modifier.padding(top = 14.dp)) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            subtitle,
            fontSize = 14.sp,
            color = colors.secondary,
            lineHeight = 20.sp,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
        )
        IosCard {
            Column(
                Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                points.forEachIndexed { index, point ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                point.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.text,
                            )
                            Text(
                                point.body,
                                fontSize = 14.sp,
                                color = colors.secondary,
                                lineHeight = 22.sp,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun BackupSection(busy: Boolean, onExport: () -> Unit, onImport: () -> Unit) {
    val colors = Ios.colors
    Column(Modifier.padding(top = 14.dp)) {
        Text(
            "数据备份",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            "卸载应用会清除全部本地数据，换机或重装前请先导出备份。",
            fontSize = 14.sp,
            color = colors.secondary,
            lineHeight = 20.sp,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
        )
        IosCard {
            Column {
                IosRow(
                    title = "导出备份",
                    subtitle = "账号、任务、会话、投递记录、已投公司、黑名单、话术与设置打包为一个 JSON 文件（不含运行日志）。备份含求职数据，请勿随意转发。",
                    showChevron = true,
                    enabled = !busy,
                    onClick = onExport,
                )
                IosDivider()
                IosRow(
                    title = "导入备份",
                    subtitle = "选择此前导出的备份文件，确认后将覆盖当前全部数据（运行日志保留）。",
                    showChevron = true,
                    enabled = !busy,
                    onClick = onImport,
                )
            }
        }
    }
}
