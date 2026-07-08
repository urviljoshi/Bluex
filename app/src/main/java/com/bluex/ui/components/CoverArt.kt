package com.bluex.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.bluex.data.model.CoverColor

@Composable
fun CoverArt(
    color: CoverColor,
    modifier: Modifier = Modifier,
    radius: Dp = 10.dp,
    round: Boolean = false,
    artworkUri: String? = null,
) {
    val shape = if (round) CircleShape else RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(coverBrush(color)),
    ) {
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private fun coverBrush(color: CoverColor): Brush {
    val colors = when (color) {
        CoverColor.Ember -> listOf(Color(0xFF7A3B2E), Color(0xFF2B1712))
        CoverColor.Blue -> listOf(Color(0xFF2C4A52), Color(0xFF12232A))
        CoverColor.Moss -> listOf(Color(0xFF6D5A2A), Color(0xFF2A2110))
        CoverColor.Violet -> listOf(Color(0xFF4A2F5C), Color(0xFF1D1226))
        CoverColor.Gold -> listOf(Color(0xFFB9772E), Color(0xFF5C3411))
        CoverColor.Pine -> listOf(Color(0xFF33403A), Color(0xFF141B18))
    }
    return Brush.linearGradient(colors)
}
