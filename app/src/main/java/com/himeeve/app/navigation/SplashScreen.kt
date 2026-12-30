package com.himeeve.app.navigation

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import com.himeeve.app.ui.components.AppText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.himeeve.app.R
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import kotlinx.coroutines.delay

internal const val HIMEEVE_PREFERENCES = "himeeve_preferences"
internal const val HAS_SEEN_BANNER = "has_seen_banner"

@Composable
fun SplashScreen(navController: NavHostController) {
    val context = LocalContext.current
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val hasSeenBanner = context.getSharedPreferences(HIMEEVE_PREFERENCES, Context.MODE_PRIVATE)
            .getBoolean(HAS_SEEN_BANNER, false)
        if (!hasSeenBanner) {
            alpha.animateTo(1f, animationSpec = tween(120))
        } else {
            alpha.snapTo(1f)
        }
        navController.navigate(if (hasSeenBanner) "Home screen" else "Banner Screen") {
            popUpTo("Splash") { inclusive = true }
            launchSingleTop = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.White),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        MascotFloatAnimation(modifier = Modifier.size(160.dp), drawableRes = R.drawable.himeeve_logo)

        Spacer(Modifier.height(16.dp))
        Text(
            text = "HimeEve",
            modifier = Modifier.alpha(alpha.value),
            style = MaterialTheme.typography.displayMedium,
            color = HimeEveInk
        )
        Text(
            text = "Your next story starts here",
            modifier = Modifier.alpha(alpha.value),
            fontSize = 14.sp,
            color = HimeEveAccent
        )
    }
}

@Composable
fun MascotFloatAnimation(modifier: Modifier, drawableRes: Int) {
    val transition = rememberInfiniteTransition(label = "mascot-float")
    val offsetY by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot-offset-y"
    )
    Image(
        painter = painterResource(id = drawableRes),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.graphicsLayer { translationY = offsetY }
    )
}
