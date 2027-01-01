package com.himeeve.app.auth

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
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
 * - Native Google Sign-In In-App menggunakan Android Credential Manager ("Pilih akun" modal)
 * - Pembaruan nama tampilan & pemantauan sesi reaktif melalui AuthStateListener (Flow<HimeEveUser?>)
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

    suspend fun updateDisplayName(
        context: Context,
        newDisplayName: String
    ): Result<HimeEveUser> {
        val auth = authOrNull(context)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        val firebaseUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Sesi login tidak ditemukan."))
        val cleanName = newDisplayName.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Nama tampilan minimal 2 karakter."))
        }
        return runCatching {
            val profileUpdate = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName.take(60))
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

    /**
     * Native in-app Google Sign-In using Android Credential Manager ("Pilih akun" bottom sheet)
     * without launching Chrome Custom Tabs.
     */
    suspend fun signInWithGoogle(activity: Activity): Result<HimeEveUser> {
        val auth = authOrNull(activity)
            ?: return Result.failure(IllegalStateException(NOT_CONFIGURED_MSG))
        val webClientId = resolveDefaultWebClientId(activity)
            ?: return Result.failure(
                IllegalStateException(
                    "Konfigurasi default_web_client_id Google Sign-In belum ditemukan di google-services.json."
                )
            )

        return runCatching {
            val credentialManager = CredentialManager.create(activity)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val primaryRequest = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val response = try {
                credentialManager.getCredential(request = primaryRequest, context = activity)
            } catch (e: NoCredentialException) {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setAutoSelectEnabled(false)
                    .setServerClientId(webClientId)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                credentialManager.getCredential(request = fallbackRequest, context = activity)
            }

            val credential = response.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                error("Tipe kredensial Google tidak dikenali.")
            }

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val result = auth.signInWithCredential(firebaseCredential).await()
            result.user?.toHimeEveUser()
                ?: error("Gagal masuk dengan akun Google.")
        }.recoverCatching { throw IllegalStateException(friendlyError(it), it) }
    }

    private fun resolveDefaultWebClientId(context: Context): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId).trim().takeIf { it.isNotBlank() } }.getOrNull()
    }

    fun signOut(context: Context) {
        authOrNull(context)?.signOut()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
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

        val safeEmail = email?.takeIf { it.isNotBlank() }
        val safePhone = phoneNumber?.takeIf { it.isNotBlank() }
        val safeName = displayName?.takeIf { it.isNotBlank() }

        val resolvedIdentifier = safeEmail ?: safePhone ?: uid.take(10)

        val resolvedName = when {
            safeName != null -> safeName
            safeEmail != null -> safeEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            safePhone != null -> "Member ${safePhone.takeLast(4)}"
            else -> "Pengguna HimeEve"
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
            is GetCredentialCancellationException -> "Pemilihan akun Google dibatalkan."
            is NoCredentialException -> "Tidak ada akun Google tersedia di perangkat atau Web Client ID / SHA-1 belum cocok."
            is GoogleIdTokenParsingException -> "Gagal membaca token akun Google."
            is GetCredentialException -> throwable.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: "Gagal membuka pemilih akun Google di aplikasi."
            is FirebaseAuthInvalidUserException -> "Akun tidak ditemukan atau sudah dinonaktifkan."
            is FirebaseAuthInvalidCredentialsException -> "Email, kata sandi, atau kode OTP tidak valid."
            is FirebaseAuthUserCollisionException -> "Email ini sudah terdaftar. Silakan masuk."
            is IllegalStateException -> throwable.message ?: "Autentikasi gagal."
            is IllegalArgumentException -> throwable.message ?: "Input tidak valid."
            else -> throwable.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Terjadi kesalahan saat menghubungi Firebase."
        }
    }
}
