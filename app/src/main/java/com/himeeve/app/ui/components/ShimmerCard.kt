package com.himeeve.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive skeleton shimmer brush in HimeEve Light Theme.
 */
@Composable
fun rememberHimeEveShimmerBrush(): Brush {
    val base = Color(0xFFECEEF2)
    val highlight = Color(0xFFF9FAFC)
    val transition = rememberInfiniteTransition(label = "himeeve-shimmer")
    val xOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 960f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer-offset"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(xOffset - 320f, 0f),
        end = Offset(xOffset, 240f)
    )
}

@Composable
fun ShimmerPosterCard(modifier: Modifier = Modifier) {
    val blockColor = Color(0xFFE8EBF0)
    Column(modifier = modifier.himeEveShimmer()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(14.dp))
                .background(blockColor)
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(blockColor)
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.45f)
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(blockColor)
        )
    }
}

@Composable
fun ShimmerPosterRow(count: Int = 3, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            ShimmerPosterCard(modifier = Modifier.width(126.dp))
        }
    }
}

@Composable
fun ShimmerPosterGrid(
    columns: Int = 3,
    rows: Int = 2,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(columns) {
                    ShimmerPosterCard(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
