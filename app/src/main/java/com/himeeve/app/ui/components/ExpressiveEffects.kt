package com.himeeve.app.ui.components

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.himeeve.app.ui.theme.HimeEveAccent
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a vibrant or dominant color from the active hero poster via Android Palette API,
 * smoothly animated over 500ms for Dynamic Ambient Glow behind the Hero Carousel.
 */
@Composable
fun rememberPosterDominantColor(
    imageUrl: String?,
    fallback: Color = HimeEveAccent
): State<Color> {
    val context = LocalContext.current
    var targetColor by remember { mutableStateOf(fallback) }

    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) {
            targetColor = fallback
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val result = context.imageLoader.execute(request)
                val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                if (bitmap != null) {
                    val palette = withContext(Dispatchers.Default) {
                        Palette.from(bitmap).maximumColorCount(12).generate()
                    }
                    val argb = palette.vibrantSwatch?.rgb
                        ?: palette.lightVibrantSwatch?.rgb
                        ?: palette.dominantSwatch?.rgb
                    if (argb != null) Color(argb) else fallback
                } else {
                    fallback
                }
            }.getOrDefault(fallback)
        }
        targetColor = extracted
    }

    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 500),
        label = "hero-ambient-glow"
    )
}

/**
 * Expressive spring press animation (`0.94f`, `Spring.DampingRatioMediumBouncy`) + tactile haptic.
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.94f,
    enableHaptics: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "expressive-bounce-scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (enableHaptics) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Frosted glassmorphism surface backed by `dev.chrisbanes.haze`.
 */
fun Modifier.himeEveGlass(
    hazeState: HazeState?,
    shape: Shape = RoundedCornerShape(50),
    tintColor: Color = Color.White.copy(alpha = 0.24f),
    borderColor: Color = Color.White.copy(alpha = 0.42f),
    blurRadius: Dp = 18.dp
): Modifier = this
    .clip(shape)
    .then(
        if (hazeState != null) {
            Modifier.hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = tintColor,
                    tint = HazeTint(tintColor),
                    blurRadius = blurRadius,
                    noiseFactor = 0.04f
                )
            )
        } else {
            Modifier.background(tintColor, shape)
        }
    )
    .border(1.dp, borderColor, shape)

/**
 * Global shimmer modifier powered by `com.valentinilk.shimmer:compose-shimmer`.
 */
fun Modifier.himeEveShimmer(): Modifier = composed {
    val shimmerInstance = rememberShimmer(shimmerBounds = ShimmerBounds.View)
    this.shimmer(shimmerInstance)
}
