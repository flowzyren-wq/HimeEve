package com.himeeve.app.utils

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Helper to enter Android Picture-in-Picture (PiP) mode during video playback
 * and track PiP state reactively so player overlays hide cleanly.
 */
object PipHelper {
    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    fun setInPipMode(active: Boolean) {
        _isInPipMode.value = active
    }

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
                        val autoPip = runCatching { HimeEvePreferences.getSnapshotBlocking(activity).autoPipEnabled }.getOrDefault(true)
                        setAutoEnterEnabled(autoPip)
                    }
                }
                .build()
            val entered = activity.enterPictureInPictureMode(params)
            if (entered) _isInPipMode.value = true
            entered
        }.getOrDefault(false)
    }
}
