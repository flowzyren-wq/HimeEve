package com.himeeve.app.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Permanent local storage helper for user-picked profile avatars.
 * Copies selected gallery images into `context.filesDir/avatars/profile_avatar.jpg`
 * so the avatar survives app restarts and cache clears.
 */
object ProfileAvatarStorage {
    private const val AVATARS_DIR = "avatars"
    private const val AVATAR_FILE_NAME = "profile_avatar.jpg"
    private const val AVATAR_TEMP_NAME = "profile_avatar.tmp"
    private const val BANNER_FILE_NAME = "profile_banner.jpg"
    private const val BANNER_TEMP_NAME = "profile_banner.tmp"

    fun getAvatarFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, AVATARS_DIR)
        return File(dir, AVATAR_FILE_NAME)
    }

    fun hasSavedAvatarFile(context: Context): Boolean {
        val file = getAvatarFile(context)
        return file.exists() && file.length() > 0L
    }

    fun getBannerFile(context: Context): File {
        val dir = File(context.applicationContext.filesDir, AVATARS_DIR)
        return File(dir, BANNER_FILE_NAME)
    }

    fun hasSavedBannerFile(context: Context): Boolean {
        val file = getBannerFile(context)
        return file.exists() && file.length() > 0L
    }

    suspend fun saveAvatarFromUri(context: Context, sourceUri: Uri): Result<String> =
        copyUriToFile(context, sourceUri, AVATAR_TEMP_NAME, AVATAR_FILE_NAME)

    suspend fun saveAvatar(context: Context, sourceUri: Uri): Result<String> =
        saveAvatarFromUri(context, sourceUri)

    suspend fun saveBanner(context: Context, sourceUri: Uri): Result<String> =
        copyUriToFile(context, sourceUri, BANNER_TEMP_NAME, BANNER_FILE_NAME)

    private suspend fun copyUriToFile(
        context: Context,
        sourceUri: Uri,
        tempName: String,
        destName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            val dir = File(appCtx.filesDir, AVATARS_DIR).apply {
                if (!exists()) mkdirs()
            }
            val tempFile = File(dir, tempName)
            val destFile = File(dir, destName)

            val input = appCtx.contentResolver.openInputStream(sourceUri)
                ?: error("Tidak dapat membaca gambar dari galeri.")
            input.use { inStream ->
                tempFile.outputStream().use { outStream ->
                    inStream.copyTo(outStream)
                    outStream.flush()
                }
            }
            if (tempFile.length() <= 0L) {
                tempFile.delete()
                error("File gambar kosong.")
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            destFile.absolutePath
        }
    }

    fun clearAvatarFile(context: Context) {
        runCatching {
            val file = getAvatarFile(context)
            if (file.exists()) file.delete()
        }
    }

    fun clearBannerFile(context: Context) {
        runCatching {
            val file = getBannerFile(context)
            if (file.exists()) file.delete()
        }
    }
}
