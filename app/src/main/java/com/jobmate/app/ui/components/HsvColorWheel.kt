package com.jobmate.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** HSV 色度轮：外圈调色相，半径调饱和度，当前亮度保持不变。 */
@Composable
fun HsvColorWheel(
    color: Int,
    onColorChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) } }
    fun updateFromPosition(position: Offset) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return
        val cx = canvasSize.width / 2f
        val cy = canvasSize.height / 2f
        val radius = minOf(cx, cy).coerceAtLeast(1f)
        val dx = position.x - cx
        val dy = position.y - cy
        val hue = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 360.0) % 360.0).toFloat()
        val saturation = (hypot(dx.toDouble(), dy.toDouble()).toFloat() / radius).coerceIn(0f, 1f)
        val value = hsv[2].coerceAtLeast(0.25f)
        onColorChange(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value, 1f)))
    }

    Canvas(
        modifier
            .size(184.dp)
            .clip(CircleShape)
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) { detectTapGestures { updateFromPosition(it) } }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    updateFromPosition(change.position)
                    change.consume()
                }
            },
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val colors = List(13) { index ->
            Color(android.graphics.Color.HSVToColor(floatArrayOf((index * 30f) % 360f, 1f, 1f, 1f)))
        }
        drawCircle(
            brush = Brush.sweepGradient(colors, center),
            radius = radius,
            center = center,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.Transparent),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )
        val angle = Math.toRadians(hsv[0].toDouble())
        val distance = hsv[1] * radius
        val thumb = Offset(
            center.x + cos(angle).toFloat() * distance,
            center.y + sin(angle).toFloat() * distance,
        )
        drawCircle(
            color = Color.Black.copy(alpha = 0.35f),
            radius = 11.dp.toPx(),
            center = thumb,
            style = Stroke(1.dp.toPx()),
        )
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = thumb,
            style = Stroke(2.dp.toPx()),
        )
    }
}
