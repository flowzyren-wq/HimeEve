package com.himeeve.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.himeeve.app.R
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

fun <T> himeEveBouncySpring() = spring<T>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow
)

fun HapticFeedback.performExpressiveTick() {
    performHapticFeedback(HapticFeedbackType.TextHandleMove)
}

/**
 * Tactile press physics (Emil Kowalski / aiforui.dev):
 * interruptible spring scale (0.94f) + subtle haptic confirmation.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.94f,
    enableHaptic: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = himeEveBouncySpring(),
        label = "bounce-click-scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (enableHaptic) haptic.performExpressiveTick()
            onClick()
        }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.himeEveSharedPoster(key: String): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalNavAnimatedVisibilityScope.current
    if (sharedScope == null || animScope == null || key.isBlank()) return this
    return with(sharedScope) {
        this@himeEveSharedPoster.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animScope
        )
    }
}

@Composable
fun AnimatedCounterText(
    count: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = HimeEveInk,
    fontWeight: FontWeight = FontWeight.Bold,
    suffix: String = ""
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            (slideInVertically(tween(220)) { -it / 2 } + fadeIn(tween(180)))
                .togetherWith(slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140)))
        },
        label = "animated-counter",
        modifier = modifier
    ) { target ->
        AppText(
            text = "$target$suffix",
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ExpressiveFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = HimeEveAccent
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.94f
            selected -> 1.02f
            else -> 1f
        },
        animationSpec = himeEveBouncySpring(),
        label = "pill-scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor else HimeEveSurface,
        animationSpec = himeEveBouncySpring(),
        label = "pill-bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else HimeEveInk,
        animationSpec = himeEveBouncySpring(),
        label = "pill-fg"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .clickable(interactionSource = interactionSource, indication = null) {
                haptic.performExpressiveTick()
                onClick()
            },
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = if (selected) null else BorderStroke(1.dp, HimeEveLine)
    ) {
        AppText(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun HimeEveEmptyFoxState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(HimeEveAccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.mascot_fox_sleeping),
                contentDescription = title,
                modifier = Modifier.size(112.dp),
                contentScale = ContentScale.Fit
            )
        }
        Spacer(Modifier.height(16.dp))
        AppText(
            text = title,
            color = HimeEveInk,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        AppText(
            text = subtitle,
            color = HimeEveMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent)
            ) {
                AppText(
                    text = actionLabel,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun LokLokSectionHeader(
    title: String,
    subtitle: String? = null,
    statusBadge: String? = null,
    statusBadgeColor: Color = HimeEveAccent,
    itemCount: Int = 0,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            androidx.compose.foundation.layout.Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppText(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = HimeEveInk,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (!statusBadge.isNullOrBlank()) {
                    Surface(
                        color = statusBadgeColor.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.5.dp, statusBadgeColor.copy(alpha = 0.35f))
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(statusBadgeColor)
                            )
                            AppText(
                                text = statusBadge,
                                color = statusBadgeColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            if (!subtitle.isNullOrBlank()) {
                AppText(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = HimeEveMuted,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
        }
        if (itemCount > 0) {
            Surface(
                color = HimeEveSurface,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.8f))
            ) {
                AppText(
                    text = "$itemCount",
                    color = HimeEveMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private val RollingEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * NumberFlow-style per-digit rolling counter using native Compose AnimatedContent.
 * Each digit slides vertically and fades independently so unchanged digits stay calm.
 */
@Composable
fun RollingNumberText(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = HimeEveInk,
    fontWeight: FontWeight = FontWeight.Bold,
    prefix: String = "",
    suffix: String = ""
) {
    val digits = remember(value) { value.toString() }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix.isNotEmpty()) {
            AppText(
                text = prefix,
                style = style,
                color = color,
                fontWeight = fontWeight,
                maxLines = 1,
                softWrap = false
            )
        }
        digits.forEachIndexed { index, char ->
            androidx.compose.runtime.key(digits.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val direction = if (targetState >= initialState) 1 else -1
                        (slideInVertically(
                            animationSpec = tween(durationMillis = 280, easing = RollingEase)
                        ) { fullHeight -> direction * fullHeight } + fadeIn(tween(180)))
                            .togetherWith(
                                slideOutVertically(
                                    animationSpec = tween(durationMillis = 240, easing = RollingEase)
                                ) { fullHeight -> -direction * fullHeight } + fadeOut(tween(140))
                            )
                    },
                    label = "rolling-digit-$index"
                ) { digit ->
                    AppText(
                        text = digit.toString(),
                        style = style,
                        color = color,
                        fontWeight = fontWeight,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (suffix.isNotEmpty()) {
            AppText(
                text = suffix,
                style = style,
                color = color,
                fontWeight = fontWeight,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

data class HimeEveReactionOption(
    val id: String,
    val icon: ImageVector,
    val label: String,
    val accent: Color = Color(0xFFFE6F01)
)

val DefaultHimeEveReactions = listOf(
    HimeEveReactionOption("fire", Icons.Rounded.LocalFireDepartment, "Seru", Color(0xFFFE6F01)),
    HimeEveReactionOption("love", Icons.Rounded.Favorite, "Favorit", Color(0xFFEF4444)),
    HimeEveReactionOption("peak", Icons.Rounded.AutoAwesome, "Masterpiece", Color(0xFFF59E0B)),
    HimeEveReactionOption("cry", Icons.Rounded.SentimentDissatisfied, "Baper", Color(0xFF3B82F6))
)

/**
 * Affect UI-style animated emoji reaction pill bar:
 * spring bounce press physics, floating pulse on selection, animated pill tint, and haptic tick.
 */
@Composable
fun HimeEveReactionBar(
    selectedReactionId: String?,
    onSelectReaction: (String?) -> Unit,
    modifier: Modifier = Modifier,
    reactions: List<HimeEveReactionOption> = DefaultHimeEveReactions,
    counts: Map<String, Int> = emptyMap()
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        reactions.forEach { option ->
            val selected = selectedReactionId == option.id
            var pulseActive by remember(option.id) { mutableStateOf(false) }
            LaunchedEffect(selected) {
                if (selected) {
                    pulseActive = true
                    delay(180)
                    pulseActive = false
                }
            }
            val interactionSource = remember(option.id) { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val pillScale by animateFloatAsState(
                targetValue = when {
                    pressed -> 0.92f
                    pulseActive -> 1.07f
                    selected -> 1.02f
                    else -> 1f
                },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "reaction-pill-scale"
            )
            val emojiScale by animateFloatAsState(
                targetValue = if (pulseActive) 1.38f else if (selected) 1.12f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "reaction-emoji-scale"
            )
            val bgColor by animateColorAsState(
                targetValue = if (selected) option.accent.copy(alpha = 0.14f) else HimeEveSurface,
                animationSpec = himeEveBouncySpring(),
                label = "reaction-pill-bg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) option.accent.copy(alpha = 0.55f) else HimeEveLine,
                animationSpec = himeEveBouncySpring(),
                label = "reaction-pill-border"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) option.accent else HimeEveInk,
                animationSpec = himeEveBouncySpring(),
                label = "reaction-pill-text"
            )
            val displayCount = (counts[option.id] ?: 0) + if (selected) 1 else 0

            Surface(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(RoundedCornerShape(50))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        haptic.performExpressiveTick()
                        onSelectReaction(if (selected) null else option.id)
                    },
                shape = RoundedCornerShape(50),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = option.label,
                        tint = textColor,
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer {
                                scaleX = emojiScale
                                scaleY = emojiScale
                            }
                    )
                    AppText(
                        text = option.label,
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (displayCount > 0) {
                        RollingNumberText(
                            value = displayCount,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


