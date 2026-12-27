package com.himeeve.app.utils

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational

/**
 * Helper to enter Android Picture-in-Picture (PiP) mode during video playback.
 */
object PipHelper {
    fun isSupported(activity: Activity): Boolean =
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    fun enterPip(
        activity: Activity,
        aspectWidth: Int = 16,
        aspectHeight: Int = 9
    ): Boolean {
        if (!isSupported(activity)) return false
        return runCatching {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(aspectWidth.coerceAtLeast(1), aspectHeight.coerceAtLeast(1)))
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setAutoEnterEnabled(true)
                    }
                }
                .build()
            activity.enterPictureInPictureMode(params)
        }.getOrDefault(false)
    }
}
