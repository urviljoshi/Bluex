package com.bluex.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink

@Composable
fun Turntable(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val animationsEnabled = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
    val transition = rememberInfiniteTransition(label = "record-spin")
    val degrees by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "record-degrees",
    )
    val shouldSpin = isPlaying && animationsEnabled

    Box(modifier = modifier.size(230.dp), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .size(196.dp)
                .rotate(if (shouldSpin) degrees else 0f),
        ) {
            drawCircle(Color(0xFF0C0C0D))
            repeat(18) { index ->
                drawCircle(
                    color = Color(0xFF202024).copy(alpha = 0.42f),
                    radius = size.minDimension * (0.12f + index * 0.023f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            rotate(25f) {
                drawArc(
                    color = Color.White.copy(alpha = 0.05f),
                    startAngle = 200f,
                    sweepAngle = 70f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.12f, size.height * 0.12f),
                    size = Size(size.width * 0.76f, size.height * 0.76f),
                    style = Stroke(width = 9.dp.toPx()),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(78.dp)
                .background(
                    brush = Brush.radialGradient(listOf(Gold, Color(0xFFB9772E))),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Ink, CircleShape),
            )
        }
        ToneArm(modifier = Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun ToneArm(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(88.dp)) {
        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFFD9C6A3), Color(0xFF9C8354))),
            radius = 11.dp.toPx(),
            center = Offset(size.width - 18.dp.toPx(), 18.dp.toPx()),
        )
        drawLine(
            brush = Brush.linearGradient(listOf(Color(0xFFCBBB95), Color(0xFF8A744A))),
            start = Offset(size.width - 21.dp.toPx(), 26.dp.toPx()),
            end = Offset(size.width - 58.dp.toPx(), 88.dp.toPx()),
            strokeWidth = 4.dp.toPx(),
        )
    }
}
