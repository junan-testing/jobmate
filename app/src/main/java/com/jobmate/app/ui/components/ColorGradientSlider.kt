package com.jobmate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp

/** 带渐变轨道的颜色滑杆：点击或拖动调整，用于色相/饱和度/亮度。 */
@Composable
fun ColorGradientSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    gradient: Brush,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableStateOf(0) }
    fun update(x: Float) {
        if (widthPx <= 0) return
        val fraction = (x / widthPx).coerceIn(0f, 1f)
        onValueChange(range.start + (range.endInclusive - range.start) * fraction)
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().height(28.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(range) { detectTapGestures { update(it.x) } }
            .pointerInput(range) {
                detectDragGestures { change, _ ->
                    update(change.position.x)
                    change.consume()
                }
            },
    ) {
        Box(
            Modifier.align(Alignment.CenterStart).fillMaxWidth().height(8.dp)
                .clip(RoundedCornerShape(4.dp)).background(gradient),
        )
        val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        val offset = (maxWidth - 18.dp) * fraction
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = offset).size(18.dp)
                .clip(CircleShape).background(Color.White)
                .border(1.5.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
        )
    }
}
