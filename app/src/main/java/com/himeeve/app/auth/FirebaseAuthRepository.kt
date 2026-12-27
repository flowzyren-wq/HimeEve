package com.himeeve.app.auth

import android.app.Activity
import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Representasi akun pengguna HimeEve yang bersumber langsung dari Firebase Authentication.
 */
data class HimeEveUser(
    val uid: String,
    val displayName: String,
    val identifier: String,
    val method: String,
    val isEmailVerified: Boolean
)

/**
 * Repository utama autentikasi HimeEve menggunakan Firebase Authentication.
 *
 * Mendukung:
 * - Email & password (login, registrasi dengan display name, reset password)
 * - Nomor HP (+62) dengan verifikasi OTP (PhoneAuthProvider)
 * - Google Sign-In melalui Firebase OAuthProvider ("google.com")
 * - Pemantauan sesi reaktif melalui AuthStateListener (Flow<HimeEveUser?>)
 *
 * Catatan konfigurasi: letakkan file `google-services.json` dari Firebase Console
 * ke dalam direktori `app/google-services.json` dan aktifkan provider Email/Password,
 * Phone, serta Google di Firebase Authentication.
 */
object FirebaseAuthRepository {

    private const val NOT_CONFIGURED_MSG =
        "Firebase belum dikonfigurasi. Tambahkan app/google-services.json dari Firebase Console."

    fun isConfigured(context: Context): Boolean {
        return runCatching {
            FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
        }.getOrDefault(false)
    }

    private fun authOrNull(context: Context): FirebaseAuth? {
        return if (isConfigured(context)) {
            runCatching { FirebaseAuth.getInstance() }.getOrNull()
        } else {
            null
        }
    }

    fun currentUser(context: Context): HimeEveUser? {
        return authOrNull(context)?.currentUser?.toHimeEveUser()
    }

    fun observeAuthState(context: Context): Flow<HimeEveUser?> = callbackFlow {
        val auth = authOrNull(context)
        if (auth == null) {
            trySend(null)
            awaitClose {}
            return@callbackFlow
        }

        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toHimeEveUser())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toHimeEveUser())
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signInWithEmail(
        context: Context,
        email: String,
        password: String
    ): Result<HimeEveUser> {
        val auth = authOrNull(context)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        return runCatching {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            result.user?.toHimeEveUser()
                ?: error("Gagal memuat data pengguna dari Firebase.")
        }.recoverCatching { throw IllegalStateException(friendlyError(it), it) }
    }

    suspend fun registerWithEmail(
        context: Context,
        displayName: String,
        email: String,
        password: String
    ): Result<HimeEveUser> {
        val auth = authOrNull(context)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        return runCatching {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user
                ?: error("Akun gagal dibuat di Firebase.")

            val cleanName = displayName.trim().ifBlank {
                email.substringBefore("@").replaceFirstChar { it.uppercase() }
            }
            val profileUpdate = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            firebaseUser.updateProfile(profileUpdate).await()
            firebaseUser.reload().await()

            (auth.currentUser ?: firebaseUser).toHimeEveUser()
        }.recoverCatching { throw IllegalStateException(friendlyError(it), it) }
    }

    suspend fun sendPasswordReset(
        context: Context,
        email: String
    ): Result<Unit> {
        val auth = authOrNull(context)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        return runCatching {
            auth.sendPasswordResetEmail(email.trim()).await()
            Unit
        }.recoverCatching { throw IllegalStateException(friendlyError(it), it) }
    }

    fun sendPhoneOtp(
        activity: Activity,
        phoneNumberE164: String,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: (PhoneAuthCredential) -> Unit,
        onFailed: (String) -> Unit
    ) {
        val auth = authOrNull(activity)
        if (auth == null) {
            onFailed(NOT_CONFIGURED_MSG)
            return
        }

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(phoneNumberE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                    onAutoVerified(credential)
                }

                override fun onVerificationFailed(e: FirebaseException) {
                    onFailed(friendlyError(e))
                }

                override fun onCodeSent(
                    verificationId: String,
                    token: PhoneAuthProvider.ForceResendingToken
                ) {
                    onCodeSent(verificationId, token)
                }
            })
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    suspend fun signInWithPhoneCredential(
        context: Context,
        credential: PhoneAuthCredential
    ): Result<HimeEveUser> {
        val auth = authOrNull(context)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        return runCatching {
            val result = auth.signInWithCredential(credential).await()
            result.user?.toHimeEveUser()
                ?: error("Verifikasi nomor HP gagal.")
        }.recoverCatching { throw IllegalStateException(friendlyError(it), it) }
    }

    suspend fun signInWithPhoneCode(
        context: Context,
        verificationId: String,
        smsCode: String
    ): Result<HimeEveUser> {
        val credential = PhoneAuthProvider.getCredential(verificationId, smsCode.trim())
        return signInWithPhoneCredential(context, credential)
    }

    suspend fun signInWithGoogle(activity: Activity): Result<HimeEveUser> {
        val auth = authOrNull(activity)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        return runCatching {
            val pendingResult = auth.pendingAuthResult
            val result = if (pendingResult != null) {
                pendingResult.await()
            } else {
                val provider = OAuthProvider.newBuilder("google.com")
                    .setScopes(listOf("email", "profile"))
                    .build()
                auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            result.user?.toHimeEveUser()
                ?: error("Gagal masuk dengan akun Google.")
        }.recoverCatching { throw IllegalStateException(friendlyError(it), it) }
    }

    fun signOut(context: Context) {
        authOrNull(context)?.signOut()
    }

    private fun FirebaseUser.toHimeEveUser(): HimeEveUser {
        val primaryProvider = providerData
            .firstOrNull { it.providerId != "firebase" }
            ?.providerId
            .orEmpty()

        val method = when (primaryProvider) {
            "google.com" -> "google"
            "phone" -> "phone"
            else -> "email"
        }

        val resolvedIdentifier = when {
            !email.isNullOrBlank() -> email!!
            !phoneNumber.isNullOrBlank() -> phoneNumber!!
            else -> uid.take(10)
        }

        val resolvedName = when {
            !displayName.isNullOrBlank() -> displayName!!
            !email.isNullOrBlank() -> email!!.substringBefore("@").replaceFirstChar { it.uppercase() }
            !phoneNumber.isNullOrBlank() -> "Member ${phoneNumber!!.takeLast(4)}"
            else -> "Member HimeEve"
        }

        return HimeEveUser(
            uid = uid,
            displayName = resolvedName,
            identifier = resolvedIdentifier,
            method = method,
            isEmailVerified = isEmailVerified
        )
    }

    private fun friendlyError(throwable: Throwable): String {
        return when (throwable) {
            is FirebaseAuthInvalidUserException -> "Akun tidak ditemukan atau sudah dinonaktifkan."
            is FirebaseAuthInvalidCredentialsException -> "Email, kata sandi, atau kode OTP tidak valid."
            is FirebaseAuthUserCollisionException -> "Email ini sudah terdaftar. Silakan masuk."
            is IllegalStateException -> throwable.message ?: "Autentikasi gagal."
            else -> throwable.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Terjadi kesalahan saat menghubungi Firebase."
        }
    }
}
