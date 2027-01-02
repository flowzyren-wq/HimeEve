package com.himeeve.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.himeeve.app.R
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveSurface
import java.io.File

enum class AvatarMotif {
    KITSUNE,
    SAKURA,
    RYUU,
    TSUKI,
    SPARKLE,
    SHADOW,
    SORA,
    HIKARI
}

data class PresetAvatarSpec(
    val id: String,
    val label: String,
    val emblem: String,
    val gradientColors: List<Color>,
    val motif: AvatarMotif
)

val HimeEvePresetAvatars: List<PresetAvatarSpec> = listOf(
    PresetAvatarSpec(
        id = "kitsune",
        label = "Kitsune",
        emblem = "狐",
        gradientColors = listOf(Color(0xFFFE6F01), Color(0xFFFF9A3C)),
        motif = AvatarMotif.KITSUNE
    ),
    PresetAvatarSpec(
        id = "sakura",
        label = "Sakura",
        emblem = "桜",
        gradientColors = listOf(Color(0xFFEC4899), Color(0xFFF472B6)),
        motif = AvatarMotif.SAKURA
    ),
    PresetAvatarSpec(
        id = "ryuu",
        label = "Ryuu",
        emblem = "龍",
        gradientColors = listOf(Color(0xFFDC2626), Color(0xFFF97316)),
        motif = AvatarMotif.RYUU
    ),
    PresetAvatarSpec(
        id = "tsuki",
        label = "Tsuki",
        emblem = "月",
        gradientColors = listOf(Color(0xFF4F46E5), Color(0xFF818CF8)),
        motif = AvatarMotif.TSUKI
    ),
    PresetAvatarSpec(
        id = "akari",
        label = "Akari",
        emblem = "星",
        gradientColors = listOf(Color(0xFFF59E0B), Color(0xFFFBBF24)),
        motif = AvatarMotif.SPARKLE
    ),
    PresetAvatarSpec(
        id = "kuro",
        label = "Kuro",
        emblem = "影",
        gradientColors = listOf(Color(0xFF1F2937), Color(0xFF4B5563)),
        motif = AvatarMotif.SHADOW
    ),
    PresetAvatarSpec(
        id = "sora",
        label = "Sora",
        emblem = "空",
        gradientColors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8)),
        motif = AvatarMotif.SORA
    ),
    PresetAvatarSpec(
        id = "hikari",
        label = "Hikari",
        emblem = "光",
        gradientColors = listOf(Color(0xFF059669), Color(0xFF34D399)),
        motif = AvatarMotif.HIKARI
    )
)

fun findPresetAvatar(id: String): PresetAvatarSpec? =
    HimeEvePresetAvatars.firstOrNull { it.id == id }

/**
 * Anime/character-inspired vector/canvas preset avatar with gradient + motif + emblem.
 */
@Composable
fun HimeEvePresetAvatarArtwork(
    preset: PresetAvatarSpec,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 22f
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = preset.gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val ringAlpha = Color.White.copy(alpha = 0.22f)

            when (preset.motif) {
                AvatarMotif.KITSUNE -> {
                    val leftEar = Path().apply {
                        moveTo(w * 0.20f, h * 0.42f)
                        lineTo(w * 0.28f, h * 0.14f)
                        lineTo(w * 0.43f, h * 0.30f)
                        close()
                    }
                    val rightEar = Path().apply {
                        moveTo(w * 0.80f, h * 0.42f)
                        lineTo(w * 0.72f, h * 0.14f)
                        lineTo(w * 0.57f, h * 0.30f)
                        close()
                    }
                    drawPath(leftEar, color = ringAlpha)
                    drawPath(rightEar, color = ringAlpha)
                }
                AvatarMotif.SAKURA -> {
                    for (i in 0 until 5) {
                        val angle = (i * 72.0) * Math.PI / 180.0
                        val px = cx + (w * 0.26f) * kotlin.math.cos(angle).toFloat()
                        val py = cy + (h * 0.26f) * kotlin.math.sin(angle).toFloat()
                        drawCircle(color = ringAlpha, radius = w * 0.13f, center = Offset(px, py))
                    }
                }
                AvatarMotif.TSUKI -> {
                    drawCircle(color = ringAlpha, radius = w * 0.34f, center = Offset(cx, cy))
                    drawCircle(
                        color = preset.gradientColors.first().copy(alpha = 0.75f),
                        radius = w * 0.26f,
                        center = Offset(cx + w * 0.11f, cy - h * 0.08f)
                    )
                }
                AvatarMotif.SPARKLE -> {
                    val star = Path().apply {
                        moveTo(cx, h * 0.14f)
                        lineTo(cx + w * 0.09f, cy - h * 0.09f)
                        lineTo(w * 0.86f, cy)
                        lineTo(cx + w * 0.09f, cy + h * 0.09f)
                        lineTo(cx, h * 0.86f)
                        lineTo(cx - w * 0.09f, cy + h * 0.09f)
                        lineTo(w * 0.14f, cy)
                        lineTo(cx - w * 0.09f, cy - h * 0.09f)
                        close()
                    }
                    drawPath(star, color = ringAlpha)
                }
                else -> {
                    drawCircle(
                        color = ringAlpha,
                        radius = w * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.05f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f),
                        radius = w * 0.24f,
                        center = Offset(cx - w * 0.12f, cy - h * 0.12f)
                    )
                }
            }
        }
        Text(
            text = preset.emblem,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSizeSp.sp
        )
    }
}

/**
 * Reusable circular user avatar with optional #FE6F01 ring.
 * Supports:
 * - "file": locally persisted image path from gallery picker
 * - "preset": built-in anime/character vector/canvas preset
 * - "none": guest mascot (when isGuest=true) or initial badge on HimeEveAccent
 *
 * Ready for ProfileScreen header and DetailsScreen comments.
 */
@Composable
fun HimeEveUserAvatar(
    displayName: String,
    avatarType: String = "none",
    avatarValue: String = "",
    size: Dp = 66.dp,
    ringColor: Color = HimeEveAccent,
    ringWidth: Dp = 2.dp,
    showRing: Boolean = true,
    isGuest: Boolean = false,
    borderSpec: AvatarBorderSpec? = null,
    isBorderAnimated: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val preset = if (avatarType == "preset") findPresetAvatar(avatarValue) else null
    val hasValidFile = avatarType == "file" && avatarValue.isNotBlank() && File(avatarValue).exists()

    if (borderSpec != null) {
        val clickableModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
        AnimatedAvatarBorder(
            borderSpec = borderSpec,
            size = size,
            modifier = clickableModifier,
            isAnimated = isBorderAnimated
        ) { innerSize ->
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
                    .background(
                        when {
                            hasValidFile || preset != null || isGuest -> HimeEveSurface
                            else -> HimeEveAccent
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    hasValidFile -> {
                        AsyncImage(
                            model = File(avatarValue),
                            contentDescription = "Avatar $displayName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    preset != null -> {
                        HimeEvePresetAvatarArtwork(
                            preset = preset,
                            fontSizeSp = (innerSize.value * 0.34f).coerceIn(11f, 24f)
                        )
                    }
                    isGuest -> {
                        AsyncImage(
                            model = R.drawable.mascot_hime_splash,
                            contentDescription = "Avatar Tamu",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                    else -> {
                        val initial = (displayName.trim().takeIf { it.isNotEmpty() } ?: "H").take(1).uppercase()
                        Text(
                            text = initial,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (innerSize.value * 0.36f).coerceIn(11f, 24f).sp
                        )
                    }
                }
            }
        }
        return
    }

    val outerModifier = modifier
        .size(size)
        .clip(CircleShape)
        .then(if (showRing) Modifier.border(ringWidth, ringColor, CircleShape).padding(3.dp) else Modifier)
        .clip(CircleShape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(
        modifier = outerModifier.background(
            when {
                hasValidFile || preset != null -> HimeEveSurface
                isGuest -> HimeEveSurface
                else -> HimeEveAccent
            }
        ),
        contentAlignment = Alignment.Center
    ) {
        when {
            hasValidFile -> {
                AsyncImage(
                    model = File(avatarValue),
                    contentDescription = "Avatar $displayName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            preset != null -> {
                HimeEvePresetAvatarArtwork(
                    preset = preset,
                    fontSizeSp = (size.value * 0.34f).coerceIn(13f, 26f)
                )
            }
            isGuest -> {
                AsyncImage(
                    model = R.drawable.mascot_hime_splash,
                    contentDescription = "Avatar Tamu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            else -> {
                val initial = (displayName.trim().takeIf { it.isNotEmpty() } ?: "H").take(1).uppercase()
                Text(
                    text = initial,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = (size.value * 0.36f).coerceIn(13f, 26f).sp
                )
            }
        }
    }
}
