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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios

private data class PrivacyPoint(val title: String, val body: String)

@Composable
fun DataPrivacyScreen(onBack: () -> Unit) {
    val colors = Ios.colors
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("数据与隐私", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "本页面说明海投助手的本地数据存储、系统权限用途、数据删除方式以及自动化功能的边界。",
                fontSize = 12.sp,
                color = colors.secondary,
                lineHeight = 19.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            )

            PrivacySection(
                title = "本地数据存储",
                subtitle = "应用采用本地 SQLite 数据库保存数据，不向自有服务器上传内容。",
                points = listOf(
                    PrivacyPoint(
                        "保存范围",
                        "账号登记信息、会话、消息、投递记录、海投任务、已投公司名单、话术模板、变量、筛选方案和自动化日志。",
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
                        "会移除本机 SQLite 数据库和全部本地配置；需要保留的投递记录请在操作前自行记录或导出。",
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
                        "平台页面改版可能导致定位失效，可在「自动化组件」调整定位，并在「自动化日志」查看失败原因。",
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
            fontSize = 12.sp,
            color = colors.secondary,
            lineHeight = 18.sp,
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
                                fontSize = 12.sp,
                                color = colors.secondary,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
