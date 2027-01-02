package com.himeeve.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.himeeve.app.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class AvatarBorderRarity(val label: String, val dotColor: Color) {
    RARE("Rare", Color(0xFFD6336C)),
    EPIC("Epic", Color(0xFF3B5BDB)),
    LEGEND("Legend", Color(0xFFFE6F01))
}

data class AvatarBorderSpec(
    val id: String,
    val name: String,
    val rarity: AvatarBorderRarity,
    val price: Int,
    val pfpFraction: Float,
    @DrawableRes val drawableRes: Int,
    val accentColor: Color,
    val secondaryColor: Color,
    val motionLabel: String
)

object AvatarBorderCatalog {
    val ALL: List<AvatarBorderSpec> = listOf(
        AvatarBorderSpec(
            id = "sakura_spirit",
            name = "Sakura Spirit",
            rarity = AvatarBorderRarity.RARE,
            price = 250,
            pfpFraction = 0.695f,
            drawableRes = R.drawable.border_sakura_spirit,
            accentColor = Color(0xFFD6336C),
            secondaryColor = Color(0xFFF3A8BE),
            motionLabel = "Kelopak sakura berputar 3D mengikuti angin + kilau rose-gold"
        ),
        AvatarBorderSpec(
            id = "celestial_astrolabe",
            name = "Celestial Astrolabe",
            rarity = AvatarBorderRarity.EPIC,
            price = 450,
            pfpFraction = 0.745f,
            drawableRes = R.drawable.border_celestial_astrolabe,
            accentColor = Color(0xFFD4A037),
            secondaryColor = Color(0xFF3B5BDB),
            motionLabel = "Bintang mengorbit dengan jejak komet emas + kerlip 4-ujung"
        ),
        AvatarBorderSpec(
            id = "tacet_resonance",
            name = "Tacet Resonance",
            rarity = AvatarBorderRarity.EPIC,
            price = 520,
            pfpFraction = 0.735f,
            drawableRes = R.drawable.border_tacet_resonance,
            accentColor = Color(0xFF0CA6B8),
            secondaryColor = Color(0xFFE5B84B),
            motionLabel = "Busur HUD cyan-emas berlawanan arah + waveform frekuensi"
        ),
        AvatarBorderSpec(
            id = "crimson_phoenix",
            name = "Crimson Phoenix",
            rarity = AvatarBorderRarity.LEGEND,
            price = 850,
            pfpFraction = 0.735f,
            drawableRes = R.drawable.border_crimson_phoenix,
            accentColor = Color(0xFFFE6F01),
            secondaryColor = Color(0xFFF02D2C),
            motionLabel = "Pita bara api meruncing naik dari sayap + aura hangat"
        ),
        AvatarBorderSpec(
            id = "imperial_sovereign",
            name = "Imperial Sovereign",
            rarity = AvatarBorderRarity.LEGEND,
            price = 950,
            pfpFraction = 0.730f,
            drawableRes = R.drawable.border_imperial_sovereign,
            accentColor = Color(0xFFD49A1A),
            secondaryColor = Color(0xFF128056),
            motionLabel = "Kilau specular emas 24k + diamond-star zamrud di mahkota"
        ),
        AvatarBorderSpec(
            id = "void_cataclysm",
            name = "Void Cataclysm",
            rarity = AvatarBorderRarity.LEGEND,
            price = 1200,
            pfpFraction = 0.675f,
            drawableRes = R.drawable.border_void_cataclysm,
            accentColor = Color(0xFF7630D4),
            secondaryColor = Color(0xFF4C3AE3),
            motionLabel = "2 pita tinta void melilit obsidian + debu kristal amethyst"
        )
    )

    fun findById(id: String?): AvatarBorderSpec? {
        val clean = id?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return ALL.firstOrNull { it.id == clean }
    }
}

/**
 * 3-Layer 60fps Native Compose Avatar Border Renderer:
 * - Layer 1: Breathing ambient radial glow behind PFP
 * - PFP Slot: Precision circular clip matching each PNG's inner ring opening
 * - Layer 2: High-res transparent PNG frame + specular sweep highlight
 * - Layer 3: Theme-specific 60fps Canvas micro-particles (zero per-frame Path allocations)
 */
@Composable
fun AnimatedAvatarBorder(
    borderSpec: AvatarBorderSpec?,
    size: Dp,
    modifier: Modifier = Modifier,
    isAnimated: Boolean = true,
    avatarContent: @Composable (Dp) -> Unit
) {
    if (borderSpec == null) {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            avatarContent(size)
        }
        return
    }

    val pfpSize = size * borderSpec.pfpFraction
    val infiniteTransition = if (isAnimated) {
        rememberInfiniteTransition(label = "avatar_border_${borderSpec.id}")
    } else {
        null
    }

    val progress by (infiniteTransition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "border_cycle"
    ) ?: remember { androidx.compose.runtime.mutableFloatStateOf(0.25f) })

    val breath by (infiniteTransition?.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "border_breath"
    ) ?: remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) })

    // Pre-allocated Path objects to keep 60fps draw loop allocation-free
    val reusablePath = remember { Path() }
    val reusablePath2 = remember { Path() }

    val glowAlpha = 0.18f + 0.18f * breath
    val glowScale = 0.985f + 0.040f * breath
    val frameScale = if (borderSpec.rarity == AvatarBorderRarity.LEGEND) {
        1.0f + 0.012f * breath
    } else {
        1.0f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Breathing Ambient Glow behind PFP
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = glowScale
                    scaleY = glowScale
                    alpha = glowAlpha
                }
                .drawWithCache {
                    val brush = Brush.radialGradient(
                        colors = listOf(
                            borderSpec.accentColor.copy(alpha = 0.55f),
                            borderSpec.secondaryColor.copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
                        radius = this.size.minDimension * 0.52f
                    )
                    onDrawBehind {
                        drawCircle(brush = brush)
                    }
                }
        )

        // PFP Slot: Clipped accurately to the frame's inner ring opening
        Box(
            modifier = Modifier
                .size(pfpSize)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            avatarContent(pfpSize)
        }

        // Layer 2: Transparent PNG Frame + Specular Sweep Sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = frameScale
                    scaleY = frameScale
                    compositingStrategy = CompositingStrategy.Offscreen
                }
        ) {
            Image(
                painter = painterResource(id = borderSpec.drawableRes),
                contentDescription = borderSpec.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            // Specular Sweep masked onto the frame pixels
            Canvas(modifier = Modifier.fillMaxSize()) {
                val angleDeg = progress * 360f
                val sweepBrush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.08f to Color.White.copy(alpha = 0.28f),
                    0.12f to borderSpec.accentColor.copy(alpha = 0.24f),
                    0.18f to Color.Transparent,
                    1.00f to Color.Transparent
                )
                rotate(degrees = angleDeg, pivot = center) {
                    drawRect(
                        brush = sweepBrush,
                        blendMode = BlendMode.SrcAtop
                    )
                }
            }
        }

        // Layer 3: Theme-specific 60fps Canvas micro-particles
        if (isAnimated) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension * (borderSpec.pfpFraction * 0.5f + 0.055f)
                when (borderSpec.id) {
                    "sakura_spirit" -> drawSakuraParticles(this, r, progress, reusablePath)
                    "celestial_astrolabe" -> drawCelestialParticles(this, r, progress, reusablePath)
                    "tacet_resonance" -> drawTacetHud(this, r, progress, breath)
                    "crimson_phoenix" -> drawPhoenixEmbers(this, r, progress, reusablePath)
                    "imperial_sovereign" -> drawImperialGlints(this, r, progress, breath, reusablePath)
                    "void_cataclysm" -> drawVoidRibbons(this, r, progress, reusablePath, reusablePath2)
                }
            }
        }
    }
}

private fun drawFourPointStar(path: Path, cx: Float, cy: Float, outerR: Float, innerR: Float) {
    path.reset()
    for (i in 0 until 8) {
        val angle = i * (PI / 4.0) - PI / 2.0
        val rad = if (i % 2 == 0) outerR else innerR
        val x = cx + (cos(angle) * rad).toFloat()
        val y = cy + (sin(angle) * rad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
}

private fun drawSakuraParticles(scope: DrawScope, r: Float, progress: Float, path: Path) {
    val cx = scope.center.x
    val cy = scope.center.y
    val petalCount = 5
    for (i in 0 until petalCount) {
        val t = (progress + i / petalCount.toFloat()) % 1f
        // Drift from bottom-left branch upward-right with gentle wind arc
        val startAngle = 2.35f + i * 0.42f
        val angle = startAngle - t * 1.45f
        val dist = r * (0.98f + 0.14f * sin(t * PI.toFloat()))
        val px = cx + cos(angle) * dist
        val py = cy + sin(angle) * dist - t * r * 0.16f
        val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.88f
        val flipX = cos((progress * 4f + i) * PI.toFloat()).coerceIn(-1f, 1f)
        val pSize = r * (0.075f + (i % 2) * 0.02f)

        path.reset()
        path.moveTo(0f, -pSize)
        path.cubicTo(pSize * 0.9f, -pSize * 0.7f, pSize * 0.95f, pSize * 0.4f, 0f, pSize * 0.95f)
        path.cubicTo(-pSize * 0.95f, pSize * 0.4f, -pSize * 0.9f, -pSize * 0.7f, 0f, -pSize)
        path.close()

        scope.withTransform({
            translate(px, py)
            rotate(degrees = (progress * 180f + i * 55f), pivot = Offset.Zero)
            scale(scaleX = flipX.let { if (kotlin.math.abs(it) < 0.25f) 0.25f else it }, scaleY = 1f, pivot = Offset.Zero)
        }) {
            drawPath(path, color = Color(0xFFFFB7CE).copy(alpha = alpha))
            drawPath(path, color = Color(0xFFD6336C).copy(alpha = alpha * 0.45f), style = Stroke(width = 1.1f))
        }
    }
}

private fun drawCelestialParticles(scope: DrawScope, r: Float, progress: Float, path: Path) {
    val cx = scope.center.x
    val cy = scope.center.y
    val orbitRadius = r * 1.04f
    val arcSpan = orbitRadius * 2f
    val topLeft = Offset(cx - orbitRadius, cy - orbitRadius)
    val arcSize = Size(arcSpan, arcSpan)

    // 2 orbiting stars with tapered golden comet trails
    for (k in 0 until 2) {
        val headDeg = (progress * 360f + k * 180f) % 360f
        val tailSegments = 6
        for (s in 0 until tailSegments) {
            val frac = 1f - (s / tailSegments.toFloat())
            val segStart = headDeg - (s + 1) * 6.5f
            scope.drawArc(
                color = Color(0xFFE6B655).copy(alpha = frac * 0.55f),
                startAngle = segStart,
                sweepAngle = 6.8f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = (1.5f + frac * 3.0f), cap = StrokeCap.Round)
            )
        }
        val rad = Math.toRadians(headDeg.toDouble())
        val hx = cx + (cos(rad) * orbitRadius).toFloat()
        val hy = cy + (sin(rad) * orbitRadius).toFloat()
        drawFourPointStar(path, hx, hy, r * 0.085f, r * 0.025f)
        scope.drawPath(path, color = Color(0xFFFFE59E))
    }

    // Twinkling 4-point stars near crescent (top-left) & constellation (bottom-right)
    val twinkleOffsets = listOf(
        Offset(cx - r * 0.85f, cy - r * 0.72f),
        Offset(cx + r * 0.82f, cy + r * 0.76f),
        Offset(cx + r * 0.52f, cy - r * 0.92f)
    )
    twinkleOffsets.forEachIndexed { idx, pos ->
        val tw = 0.45f + 0.55f * ((sin((progress * 2f * PI + idx * 1.9).toFloat()) + 1f) * 0.5f)
        drawFourPointStar(path, pos.x, pos.y, r * 0.07f * tw, r * 0.02f * tw)
        scope.drawPath(path, color = Color(0xFFFFDF8E).copy(alpha = 0.85f * tw))
    }
}

private fun drawTacetHud(scope: DrawScope, r: Float, progress: Float, breath: Float) {
    val cx = scope.center.x
    val cy = scope.center.y
    val outerR = r * 1.07f
    val innerR = r * 0.99f
    val outerTL = Offset(cx - outerR, cy - outerR)
    val outerSz = Size(outerR * 2f, outerR * 2f)
    val innerTL = Offset(cx - innerR, cy - innerR)
    val innerSz = Size(innerR * 2f, innerR * 2f)

    // Counter-rotating segmented cyan & gold HUD arcs
    val cwDeg = progress * 360f
    val ccwDeg = -progress * 360f
    for (i in 0 until 3) {
        scope.drawArc(
            color = Color(0xFF22D3EE).copy(alpha = 0.65f),
            startAngle = cwDeg + i * 120f,
            sweepAngle = 38f,
            useCenter = false,
            topLeft = outerTL,
            size = outerSz,
            style = Stroke(width = 2.6f, cap = StrokeCap.Round)
        )
        scope.drawArc(
            color = Color(0xFFF5C451).copy(alpha = 0.58f),
            startAngle = ccwDeg + i * 120f + 45f,
            sweepAngle = 32f,
            useCenter = false,
            topLeft = innerTL,
            size = innerSz,
            style = Stroke(width = 2.2f, cap = StrokeCap.Round)
        )
    }

    // Active waveform frequency ticks on rim
    val tickCount = 18
    for (i in 0 until tickCount) {
        val a = (i / tickCount.toFloat()) * 2f * PI.toFloat() + progress * 0.6f
        val wave = 0.35f + 0.65f * ((sin(progress * 6f * PI.toFloat() + i * 1.3f) + 1f) * 0.5f)
        val startDist = r * 1.02f
        val endDist = startDist + r * (0.04f + 0.055f * wave * (0.7f + 0.3f * breath))
        val tickColor = if (i % 2 == 0) Color(0xFF22D3EE) else Color(0xFFF5C451)
        scope.drawLine(
            color = tickColor.copy(alpha = 0.55f * wave),
            start = Offset(cx + cos(a) * startDist, cy + sin(a) * startDist),
            end = Offset(cx + cos(a) * endDist, cy + sin(a) * endDist),
            strokeWidth = 2.1f,
            cap = StrokeCap.Round
        )
    }
}

private fun drawPhoenixEmbers(scope: DrawScope, r: Float, progress: Float, path: Path) {
    val cx = scope.center.x
    val cy = scope.center.y
    val emberColors = listOf(Color(0xFFFE6F01), Color(0xFFFEB800), Color(0xFFF02D2C))
    for (i in 0 until 6) {
        val t = (progress * 1.3f + i / 6f) % 1f
        // Curve rising from left phoenix wing upward along ring
        val baseAngle = 2.65f - t * 1.85f + (i % 3) * 0.14f
        val radialOffset = r * (0.98f + 0.14f * sin(t * PI.toFloat()) + (i % 2) * 0.05f)
        val px = cx + cos(baseAngle) * radialOffset
        val py = cy + sin(baseAngle) * radialOffset - t * r * 0.20f
        val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.90f
        val len = r * (0.12f - 0.04f * t)
        val wid = r * 0.038f

        path.reset()
        path.moveTo(0f, -len)
        path.quadraticTo(wid, 0f, 0f, len * 0.55f)
        path.quadraticTo(-wid, 0f, 0f, -len)
        path.close()

        scope.withTransform({
            translate(px, py)
            rotate(degrees = Math.toDegrees(baseAngle.toDouble()).toFloat() + 18f, pivot = Offset.Zero)
        }) {
            drawPath(path, color = emberColors[i % emberColors.size].copy(alpha = alpha))
        }
    }
}

private fun drawImperialGlints(scope: DrawScope, r: Float, progress: Float, breath: Float, path: Path) {
    val cx = scope.center.x
    val cy = scope.center.y
    // Emerald diamond-star glints at tilted crown (top-right) & laurel (bottom-left)
    val glints = listOf(
        Triple(cx + r * 0.68f, cy - r * 0.84f, Color(0xFF10B981)),
        Triple(cx + r * 0.86f, cy - r * 0.62f, Color(0xFFFFE07D)),
        Triple(cx - r * 0.72f, cy + r * 0.74f, Color(0xFF34D399)),
        Triple(cx - r * 0.88f, cy + r * 0.42f, Color(0xFFFFDF73))
    )
    glints.forEachIndexed { idx, (gx, gy, col) ->
        val pulse = ((sin((progress * 2f * PI + idx * 1.55).toFloat()) + 1f) * 0.5f)
        val sizeScale = 0.45f + 0.55f * pulse * (0.85f + 0.15f * breath)
        drawFourPointStar(path, gx, gy, r * 0.105f * sizeScale, r * 0.024f * sizeScale)
        scope.drawPath(path, color = col.copy(alpha = 0.88f * pulse))
    }
}

private fun drawVoidRibbons(scope: DrawScope, r: Float, progress: Float, path1: Path, path2: Path) {
    val cx = scope.center.x
    val cy = scope.center.y
    val ribbonColors = listOf(Color(0xFF8B5CF6), Color(0xFF4C3AE3))
    val paths = listOf(path1, path2)

    // 2 tapered purple-indigo void ink ribbons coiling around the obsidian ring
    for (k in 0 until 2) {
        val p = paths[k]
        p.reset()
        val startRad = progress * 2f * PI.toFloat() + k * PI.toFloat()
        val steps = 22
        val span = 1.65f
        for (s in 0..steps) {
            val f = s / steps.toFloat()
            val a = startRad + f * span
            val wave = sin(f * 3f * PI.toFloat() + progress * 2f * PI.toFloat()) * r * 0.045f
            val rr = r * 1.03f + wave
            val x = cx + cos(a) * rr
            val y = cy + sin(a) * rr
            if (s == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        scope.drawPath(
            path = p,
            color = ribbonColors[k].copy(alpha = 0.62f),
            style = Stroke(width = r * 0.042f, cap = StrokeCap.Round)
        )
    }

    // Floating amethyst crystal dust shards
    for (i in 0 until 6) {
        val t = (progress + i / 6f) % 1f
        val a = i * (2f * PI.toFloat() / 6f) + progress * 0.9f
        val dist = r * (0.97f + 0.13f * sin(t * PI.toFloat()))
        val px = cx + cos(a) * dist
        val py = cy + sin(a) * dist
        val alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.85f
        val sz = r * 0.055f

        path1.reset()
        path1.moveTo(0f, -sz)
        path1.lineTo(sz * 0.62f, 0f)
        path1.lineTo(0f, sz)
        path1.lineTo(-sz * 0.62f, 0f)
        path1.close()

        scope.withTransform({
            translate(px, py)
            rotate(degrees = i * 45f + progress * 120f, pivot = Offset.Zero)
        }) {
            drawPath(path1, color = Color(0xFFC084FC).copy(alpha = alpha))
        }
    }
}
