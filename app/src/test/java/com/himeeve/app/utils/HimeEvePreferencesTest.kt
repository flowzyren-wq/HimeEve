package com.himeeve.app.utils

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class HimeEvePreferencesTest {

    @Test
    fun dataStorePersistsAllSettingsScreenPreferences() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        HimeEvePreferences.setDefaultVideoQuality(context, "1080p")
        HimeEvePreferences.setAutoNextEpisode(context, false)
        HimeEvePreferences.setAutoPipEnabled(context, false)
        HimeEvePreferences.setSubtitleSize(context, "Besar")
        HimeEvePreferences.setDownloadWifiOnly(context, true)
        HimeEvePreferences.setNewReleaseNotifEnabled(context, false)

        val snap = HimeEvePreferences.observeSettings(context).first()
        assertEquals("1080p", snap.defaultVideoQuality)
        assertFalse(snap.autoNextEpisode)
        assertFalse(snap.autoPipEnabled)
        assertEquals("Besar", snap.subtitleSize)
        assertTrue(snap.downloadWifiOnly)
        assertFalse(snap.newReleaseNotifEnabled)
        assertEquals(22f, HimeEvePreferences.subtitleSizeSp(snap.subtitleSize), 0.01f)
        assertEquals("0 MB", HimeEvePreferences.formatCacheMb(0L))

        // Restore defaults cleanly
        HimeEvePreferences.setDefaultVideoQuality(context, "Otomatis")
        HimeEvePreferences.setAutoNextEpisode(context, true)
        HimeEvePreferences.setAutoPipEnabled(context, true)
        HimeEvePreferences.setSubtitleSize(context, "Sedang")
        HimeEvePreferences.setDownloadWifiOnly(context, false)
        HimeEvePreferences.setNewReleaseNotifEnabled(context, true)
    }
}
