package com.jobmate.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.ui.components.IosButton
import com.jobmate.app.ui.components.IosButtonStyle
import com.jobmate.app.ui.components.IosCard
import com.jobmate.app.ui.components.SubNav
import com.jobmate.app.ui.theme.Ios

private const val MIT_LICENSE_TEXT = """MIT License

Copyright (c) 2026 JunAn

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE."""

@Composable
fun LicenseScreen(onBack: () -> Unit) {
    val colors = Ios.colors
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(colors.bg).statusBarsPadding().navigationBarsPadding()) {
        SubNav("开源许可", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            IosCard {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        "MIT License",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                    )
                    Text(
                        MIT_LICENSE_TEXT,
                        fontSize = 12.sp,
                        color = colors.secondary,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            IosCard {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        "第三方图标",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.text,
                    )
                    Text(
                        "Iconsax\nCopyright (c) Iconsax / Vuesax\nIconsax Free License",
                        fontSize = 12.sp,
                        color = colors.secondary,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        "本应用使用的 Iconsax 免费图标可按 Iconsax Free License 用于个人和商业产品，不单独转售或再分发图标本身。",
                        fontSize = 12.sp,
                        color = colors.secondary,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            IosButton(
                text = "在 Gitee 查看 LICENSE",
                onClick = {
                    if (!context.openUrl("https://gitee.com/lyh53/jobmate/blob/main/LICENSE")) {
                        context.toast("未找到可打开链接的应用")
                    }
                },
                style = IosButtonStyle.Secondary,
                height = 44.dp,
            )
            Spacer(Modifier.height(8.dp))
            IosButton(
                text = "查看 Iconsax 许可证",
                onClick = {
                    if (!context.openUrl("https://docs.iconsax.io/license-and-terms/usage-manifesto")) {
                        context.toast("未找到可打开链接的应用")
                    }
                },
                style = IosButtonStyle.Secondary,
                height = 44.dp,
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}
