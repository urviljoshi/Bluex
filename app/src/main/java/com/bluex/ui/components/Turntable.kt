package com.bluex.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.bluex.data.model.CoverColor
import com.bluex.ui.theme.Gold
import com.bluex.ui.theme.Ink

@Composable
fun Turntable(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    artworkUri: String? = null,
    color: CoverColor? = null,
    size: Dp = 230.dp,
) {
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
    val shouldSpin = isPlaying && !reduceMotion
    val recordSize = size * 0.86f
    val labelSize = size * 0.34f

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(recordSize)
                .rotate(if (shouldSpin) degrees else 0f)
                .clip(CircleShape)
                .background(discBrush(color))
                .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!artworkUri.isNullOrBlank()) {
                AsyncImage(
                    model = artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(Color.Black.copy(alpha = if (artworkUri.isNullOrBlank()) 0f else 0.26f))
                repeat(18) { index ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (artworkUri.isNullOrBlank()) 0.06f else 0.1f),
                        radius = this.size.minDimension * (0.12f + index * 0.023f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                rotate(25f) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.09f),
                        startAngle = 200f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(this.size.width * 0.12f, this.size.height * 0.12f),
                        size = Size(this.size.width * 0.76f, this.size.height * 0.76f),
                        style = Stroke(width = 9.dp.toPx()),
                    )
                }
                drawCircle(
                    color = Color(0xFF08080A).copy(alpha = 0.36f),
                    radius = this.size.minDimension * 0.18f,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(labelSize)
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

private fun discBrush(color: CoverColor?): Brush {
    val colors = when (color) {
        CoverColor.Ember -> listOf(Color(0xFF7A3B2E), Color(0xFF17100E))
        CoverColor.Blue -> listOf(Color(0xFF2C4A52), Color(0xFF0D171C))
        CoverColor.Moss -> listOf(Color(0xFF6D5A2A), Color(0xFF191408))
        CoverColor.Violet -> listOf(Color(0xFF4A2F5C), Color(0xFF150D1C))
        CoverColor.Gold -> listOf(Color(0xFFB9772E), Color(0xFF2B1708))
        CoverColor.Pine -> listOf(Color(0xFF33403A), Color(0xFF0D1210))
        null -> listOf(Color(0xFF0C0C0D), Color(0xFF18181C))
    }
    return Brush.radialGradient(colors)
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

