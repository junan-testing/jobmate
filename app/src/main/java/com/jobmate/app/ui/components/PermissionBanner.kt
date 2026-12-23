package com.jobmate.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import com.jobmate.app.ui.theme.Ios

/**
 * 首页与消息页共用的权限提示条。
 * 整行是唯一入口，右侧箭头只承担导航提示；呼吸光晕只作用于警示图标。
 */
@Composable
fun PermissionBanner(
    title: String,
    message: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actionText: String = "去开启",
) {
    val colors = Ios.colors
    val context = LocalContext.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
    val breath = if (animationsEnabled) {
        val infinite = rememberInfiniteTransition(label = "permissionBreath")
        val pulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 1400,
                    easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f),
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "permissionBreathPulse",
        )
        pulse
    } else {
        0f
    }
    val haloScale = if (animationsEnabled) 0.86f + breath * 0.26f else 1f
    val haloAlpha = if (animationsEnabled) 0.25f + breath * 0.43f else 0.4f
    val iconScale = if (animationsEnabled) 1f + breath * 0.045f else 1f
    val warningText = if (colors.bg.luminance() > 0.5f) {
        lerp(colors.orange, Color.Black, 0.38f)
    } else {
        lerp(colors.orange, Color.White, 0.22f)
    }
    val shape = RoundedCornerShape(18.dp)

    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape)
            .background(colors.orange.copy(alpha = 0.07f))
            .border(1.dp, colors.orange.copy(alpha = 0.20f), shape)
            .clickable(onClickLabel = actionText, role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(32.dp)
                    .scale(haloScale)
                    .alpha(haloAlpha)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.orange),
            )
            Box(
                Modifier.size(34.dp)
                    .scale(iconScale)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.orange.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    res = R.drawable.ic_ix_warning,
                    tint = colors.orange,
                    size = 19.dp,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = warningText,
                lineHeight = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                message,
                fontSize = 11.5.sp,
                color = colors.text.copy(alpha = 0.86f),
                lineHeight = 15.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Box(
            Modifier.width(28.dp).height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = warningText,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
