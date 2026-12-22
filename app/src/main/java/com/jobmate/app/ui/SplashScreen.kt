package com.jobmate.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobmate.app.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 冷启动进入动画：奶牛猫骑着纸飞机从左下轻快滑入（轻微回弹 + 悬浮感），
 * 随后名称与标语淡入，约 1.3 秒后整体淡出。
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0.86f) }
    val dx = remember { Animatable(-46f) }
    val dy = remember { Animatable(26f) }
    val rot = remember { Animatable(-6f) }
    val alpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(1f) }
    val bg = Color(0xFF050507)

    val infinite = rememberInfiniteTransition(label = "splashFloat")
    val bob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "bob",
    )
    val glow by infinite.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "glow",
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 300f)) }
            launch { dx.animateTo(0f, spring(dampingRatio = 0.66f, stiffness = 260f)) }
            launch { dy.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 300f)) }
            launch { rot.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 280f)) }
            launch { alpha.animateTo(1f, tween(320)) }
            launch {
                delay(220)
                textAlpha.animateTo(1f, tween(420))
            }
        }
        delay(620)
        contentAlpha.animateTo(0f, tween(220))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .graphicsLayer { this.alpha = contentAlpha.value }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(224.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        translationX = dx.value
                        translationY = dy.value + bob
                        rotationZ = rot.value
                        this.alpha = alpha.value
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { this.alpha = glow }
                        .background(
                            Brush.radialGradient(listOf(Color(0xFF7FD0FF), Color.Transparent)),
                            shape = RoundedCornerShape(56.dp),
                        ),
                )
                Image(
                    painter = painterResource(R.drawable.splash_cat),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(52.dp)),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "海投助手",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF5F7FA),
                modifier = Modifier.graphicsLayer { this.alpha = textAlpha.value },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "让找工作更简单",
                fontSize = 13.sp,
                color = Color(0xB3FFFFFF),
                modifier = Modifier.graphicsLayer { this.alpha = textAlpha.value },
            )
        }
    }
}
