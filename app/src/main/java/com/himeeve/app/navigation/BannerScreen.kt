package com.himeeve.app.navigation

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import com.himeeve.app.ui.components.AppText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.platform.LocalContext
import com.himeeve.app.R
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import kotlinx.coroutines.delay

@Composable
fun bannerscreen(navController: NavController) {
    val context = LocalContext.current
    var contentVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(120)
        contentVisible = true
    }

    Box(
        modifier = Modifier.fillMaxSize().background(HimeEveBackground).padding(horizontal = 26.dp, vertical = 30.dp)
    ) {
        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 18 })
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(28.dp))
                Text(
                    text = "Rehat sejenak. Banyak cerita menanti.",
                    style = MaterialTheme.typography.headlineMedium,
                    color = HimeEveInk,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Temukan tontonan favoritmu berikutnya dan duduk santai.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = HimeEveAccent,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                MascotFloatAnimation(modifier = Modifier.size(280.dp), drawableRes = R.drawable.mascot_fox_sleeping)
            }
        }
        Button(
            onClick = {
                context.getSharedPreferences(HIMEEVE_PREFERENCES, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(HAS_SEEN_BANNER, true)
                    .apply()
                navController.navigate("Home screen") {
                    popUpTo("Banner Screen") { inclusive = true }
                    launchSingleTop = true
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = MaterialTheme.colorScheme.onPrimary),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text("Mulai menjelajah", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium)
        }
    }
}
