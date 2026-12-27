package com.himeeve.app.navigation

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.himeeve.app.R
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class LoginTab { EMAIL, PHONE }

/**
 * Elevated LokLok-inspired Authentication screen for HimeEve:
 * - Powered by Firebase Authentication (Email/Password, Phone OTP, Google OAuthProvider)
 * - Ambient animated ember glow behind the brand emblem
 * - Smooth AnimatedContent transitions between Email / Phone OTP & Login / Register
 * - Subtle password strength meter during registration
 * - Quick Google sign-in pill button + Skip/Guest option
 * - Clean validation, Forgot Password dialog, and legal footer
 */
@Composable
fun LoginScreen(navController: NavHostController) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(LoginTab.EMAIL) }
    var isRegisterMode by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var phone by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var otpSent by remember { mutableStateOf(false) }
    var otpCountdown by remember { mutableIntStateOf(0) }

    var isLoading by remember { mutableStateOf(false) }
    var isSendingOtp by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }

    LaunchedEffect(otpCountdown) {
        if (otpCountdown > 0) {
            delay(1_000L)
            otpCountdown -= 1
        }
    }

    // Subtle ambient pulse behind the emblem
    val infinite = rememberInfiniteTransition(label = "auth-glow")
    val glowScale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow-scale"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow-alpha"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = HimeEveAccent,
        unfocusedBorderColor = HimeEveLine,
        focusedContainerColor = HimeEveSurface,
        unfocusedContainerColor = HimeEveSurfaceSoft,
        focusedTextColor = HimeEveInk,
        unfocusedTextColor = HimeEveInk,
        cursorColor = HimeEveAccent,
        focusedLeadingIconColor = HimeEveAccent,
        unfocusedLeadingIconColor = HimeEveMuted
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HimeEveBackground)
    ) {
        // Subtle top warm atmospheric gradient (non-intrusive, works in light & dark)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFE6F01).copy(alpha = 0.14f),
                            Color(0xFFF02D2C).copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Close on left, Lewati (Guest) on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = HimeEveInk)
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = HimeEveSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.6f)),
                    modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { navController.popBackStack() }
                ) {
                    Text(
                        "Lewati",
                        color = HimeEveMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Brand emblem with soft animated flame halo
            Box(
                modifier = Modifier.size(112.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                            alpha = glowAlpha
                        }
                        .blur(20.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFE6F01), Color(0xFFF02D2C), Color.Transparent)
                            )
                        )
                )
                Surface(
                    modifier = Modifier.size(78.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.45f))
                ) {
                    AsyncImage(
                        model = R.drawable.himeeve_logo,
                        contentDescription = "HimeEve logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.padding(11.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = isRegisterMode,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "auth-heading"
            ) { register ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (register) "Buat Akun" else "Selamat Datang",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = HimeEveInk,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (register) {
                            "Mulai simpan anime, film & tokusatsu favoritmu"
                        } else {
                            "Masuk untuk lanjut menonton lintas perangkat"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = HimeEveMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Elevated Auth Card container
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = HimeEveSurface,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Segmented tab switcher: Email / No. HP
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(15.dp),
                        color = HimeEveSurfaceSoft,
                        border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.5f))
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            LoginSegmentTab(
                                label = "Email",
                                icon = Icons.Rounded.Email,
                                selected = activeTab == LoginTab.EMAIL,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    activeTab = LoginTab.EMAIL
                                    errorText = null
                                }
                            )
                            LoginSegmentTab(
                                label = "No. HP",
                                icon = Icons.Rounded.PhoneAndroid,
                                selected = activeTab == LoginTab.PHONE,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    activeTab = LoginTab.PHONE
                                    errorText = null
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            val dir = if (targetState == LoginTab.PHONE) 1 else -1
                            (slideInHorizontally(tween(240)) { it / 4 * dir } + fadeIn(tween(220))) togetherWith
                                (slideOutHorizontally(tween(200)) { -it / 4 * dir } + fadeOut(tween(160)))
                        },
                        label = "auth-tab-content"
                    ) { tab ->
                        if (tab == LoginTab.EMAIL) {
                            Column {
                                AnimatedVisibility(visible = isRegisterMode) {
                                    Column {
                                        OutlinedTextField(
                                            value = displayName,
                                            onValueChange = { displayName = it; errorText = null },
                                            label = { Text("Nama panggilan") },
                                            leadingIcon = { Icon(Icons.Rounded.Person, null, modifier = Modifier.size(19.dp)) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            colors = fieldColors,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(Modifier.height(12.dp))
                                    }
                                }
                                OutlinedTextField(
                                    value = email,
                                    onValueChange = { email = it; errorText = null },
                                    label = { Text("Alamat email") },
                                    placeholder = { Text("nama@email.com") },
                                    leadingIcon = { Icon(Icons.Rounded.Email, null, modifier = Modifier.size(19.dp)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it; errorText = null },
                                    label = { Text("Kata sandi") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(19.dp)) },
                                    singleLine = true,
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    trailingIcon = {
                                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                            Icon(
                                                if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Tampilkan sandi",
                                                tint = HimeEveMuted
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Subtle password strength bar during registration
                                AnimatedVisibility(visible = isRegisterMode && password.isNotEmpty()) {
                                    val strength = when {
                                        password.length >= 10 && password.any { it.isDigit() } && password.any { it.isUpperCase() } -> 1f
                                        password.length >= 8 -> 0.66f
                                        password.length >= 6 -> 0.42f
                                        else -> 0.2f
                                    }
                                    val barColor by animateColorAsState(
                                        when {
                                            strength >= 0.9f -> Color(0xFF16A34A)
                                            strength >= 0.6f -> Color(0xFFFE6F01)
                                            else -> Color(0xFFF02D2C)
                                        },
                                        label = "pw-strength-color"
                                    )
                                    Column(modifier = Modifier.padding(top = 8.dp)) {
                                        LinearProgressIndicator(
                                            progress = { strength },
                                            color = barColor,
                                            trackColor = HimeEveLine.copy(alpha = 0.4f),
                                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            when {
                                                strength >= 0.9f -> "Kata sandi kuat"
                                                strength >= 0.6f -> "Kata sandi cukup baik"
                                                else -> "Minimal 6 karakter"
                                            },
                                            fontSize = 11.sp,
                                            color = barColor
                                        )
                                    }
                                }

                                if (!isRegisterMode) {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                        TextButton(onClick = {
                                            resetEmail = email
                                            showForgotDialog = true
                                        }) {
                                            Text("Lupa kata sandi?", color = HimeEveAccent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                } else {
                                    Spacer(Modifier.height(14.dp))
                                }
                            }
                        } else {
                            Column {
                                OutlinedTextField(
                                    value = phone,
                                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(13); errorText = null },
                                    label = { Text("Nomor HP") },
                                    prefix = { Text("+62 ", fontWeight = FontWeight.SemiBold, color = HimeEveInk) },
                                    placeholder = { Text("81234567890") },
                                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, null, modifier = Modifier.size(19.dp)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = otpCode,
                                        onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(6); errorText = null },
                                        label = { Text("Kode OTP") },
                                        placeholder = { Text("6 digit") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            when {
                                                phone.length < 9 -> errorText = "Masukkan nomor HP yang valid."
                                                activity == null -> errorText = "Tidak dapat memulai verifikasi OTP."
                                                else -> {
                                                    errorText = null
                                                    isSendingOtp = true
                                                    FirebaseAuthRepository.sendPhoneOtp(
                                                        activity = activity,
                                                        phoneNumberE164 = "+62$phone",
                                                        onCodeSent = { vId, _ ->
                                                            isSendingOtp = false
                                                            verificationId = vId
                                                            otpSent = true
                                                            otpCountdown = 60
                                                            Toast.makeText(
                                                                context,
                                                                "Kode OTP dikirim ke +62$phone",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        onAutoVerified = { credential ->
                                                            isSendingOtp = false
                                                            isLoading = true
                                                            scope.launch {
                                                                val res = FirebaseAuthRepository.signInWithPhoneCredential(
                                                                    context,
                                                                    credential
                                                                )
                                                                isLoading = false
                                                                res.onSuccess {
                                                                    Toast.makeText(context, "Berhasil masuk!", Toast.LENGTH_SHORT).show()
                                                                    navController.popBackStack()
                                                                }.onFailure { err ->
                                                                    errorText = err.message
                                                                }
                                                            }
                                                        },
                                                        onFailed = { msg ->
                                                            isSendingOtp = false
                                                            errorText = msg
                                                        }
                                                    )
                                                }
                                            }
                                        },
                                        enabled = otpCountdown == 0 && !isSendingOtp && !isLoading,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HimeEveAccent.copy(alpha = 0.14f),
                                            contentColor = HimeEveAccent
                                        ),
                                        modifier = Modifier.height(54.dp)
                                    ) {
                                        if (isSendingOtp) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = HimeEveAccent
                                            )
                                        } else {
                                            Text(
                                                if (otpCountdown > 0) "${otpCountdown}d" else if (otpSent) "Kirim Ulang" else "Kirim OTP",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                            }
                        }
                    }

                    errorText?.let { msg ->
                        Text(
                            text = msg,
                            color = Color(0xFFF02D2C),
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                        )
                    }

                    // Primary Flame Pill CTA
                    Button(
                        enabled = !isLoading && !isSendingOtp,
                        onClick = {
                            errorText = null
                            if (activeTab == LoginTab.EMAIL) {
                                when {
                                    !email.contains("@") || !email.contains(".") ->
                                        errorText = "Masukkan alamat email yang valid."
                                    password.length < 6 ->
                                        errorText = "Kata sandi minimal 6 karakter."
                                    else -> {
                                        isLoading = true
                                        scope.launch {
                                            val result = if (isRegisterMode) {
                                                FirebaseAuthRepository.registerWithEmail(
                                                    context = context,
                                                    displayName = displayName,
                                                    email = email,
                                                    password = password
                                                )
                                            } else {
                                                FirebaseAuthRepository.signInWithEmail(
                                                    context = context,
                                                    email = email,
                                                    password = password
                                                )
                                            }
                                            isLoading = false
                                            result.onSuccess {
                                                Toast.makeText(
                                                    context,
                                                    if (isRegisterMode) "Akun dibuat & masuk!" else "Selamat datang kembali!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                navController.popBackStack()
                                            }.onFailure { err ->
                                                errorText = err.message
                                            }
                                        }
                                    }
                                }
                            } else {
                                when {
                                    phone.length < 9 -> errorText = "Masukkan nomor HP yang valid."
                                    verificationId.isNullOrBlank() -> errorText = "Tekan Kirim OTP terlebih dahulu."
                                    otpCode.length < 4 -> errorText = "Masukkan kode OTP (minimal 4 digit)."
                                    else -> {
                                        isLoading = true
                                        scope.launch {
                                            val result = FirebaseAuthRepository.signInWithPhoneCode(
                                                context = context,
                                                verificationId = verificationId!!,
                                                smsCode = otpCode
                                            )
                                            isLoading = false
                                            result.onSuccess {
                                                Toast.makeText(context, "Berhasil masuk dengan nomor HP!", Toast.LENGTH_SHORT).show()
                                                navController.popBackStack()
                                            }.onFailure { err ->
                                                errorText = err.message
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HimeEveAccent,
                            contentColor = Color.White
                        )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (isRegisterMode) "Daftar Sekarang" else "Masuk",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = HimeEveLine)
                        Text("atau lanjutkan dengan", color = HimeEveMuted, fontSize = 11.sp)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = HimeEveLine)
                    }

                    Spacer(Modifier.height(14.dp))

                    // Secondary Google pill button (Firebase OAuthProvider)
                    OutlinedButton(
                        enabled = !isLoading && !isSendingOtp,
                        onClick = {
                            if (activity == null) {
                                errorText = "Tidak dapat membuka Google Sign-In."
                                return@OutlinedButton
                            }
                            errorText = null
                            isLoading = true
                            scope.launch {
                                val result = FirebaseAuthRepository.signInWithGoogle(activity)
                                isLoading = false
                                result.onSuccess {
                                    Toast.makeText(context, "Berhasil masuk dengan Google!", Toast.LENGTH_SHORT).show()
                                    navController.popBackStack()
                                }.onFailure { err ->
                                    errorText = err.message
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        border = BorderStroke(1.dp, HimeEveLine),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = HimeEveBackground.copy(alpha = 0.6f),
                            contentColor = HimeEveInk
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("G", color = Color(0xFFEA4335), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Google",
                            color = HimeEveInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Switch Login / Register
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    if (isRegisterMode) "Sudah punya akun?" else "Belum punya akun?",
                    color = HimeEveMuted,
                    fontSize = 13.sp
                )
                TextButton(onClick = { isRegisterMode = !isRegisterMode; errorText = null }) {
                    Text(
                        if (isRegisterMode) "Masuk" else "Daftar",
                        color = HimeEveAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Dengan melanjutkan, kamu menyetujui Ketentuan Layanan & Kebijakan Privasi.",
                color = HimeEveMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Reset Kata Sandi") },
            text = {
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email terdaftar") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = resetEmail.trim()
                    if (!target.contains("@") || !target.contains(".")) {
                        Toast.makeText(context, "Masukkan alamat email yang valid.", Toast.LENGTH_SHORT).show()
                        return@TextButton
                    }
                    showForgotDialog = false
                    scope.launch {
                        val res = FirebaseAuthRepository.sendPasswordReset(context, target)
                        val msg = res.fold(
                            onSuccess = { "Instruksi reset dikirim jika email terdaftar." },
                            onFailure = { it.message ?: "Gagal mengirim email reset." }
                        )
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Kirim", color = HimeEveAccent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Batal", color = HimeEveMuted)
                }
            }
        )
    }
}

@Composable
private fun LoginSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) HimeEveSurface else Color.Transparent,
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) HimeEveAccent else HimeEveMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) HimeEveInk else HimeEveMuted
            )
        }
    }
}
