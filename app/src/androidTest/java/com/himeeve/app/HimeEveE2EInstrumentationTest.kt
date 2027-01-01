package com.himeeve.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HimeEveE2EInstrumentationTest {

    private val grantNotifRule = object : org.junit.rules.TestWatcher() {
        override fun starting(description: org.junit.runner.Description) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                val inst = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
                inst.uiAutomation.grantRuntimePermission(
                    inst.targetContext.packageName,
                    android.Manifest.permission.POST_NOTIFICATIONS
                )
            }
        }
    }

    val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val ruleChain: org.junit.rules.RuleChain = org.junit.rules.RuleChain
        .outerRule(grantNotifRule)
        .around(composeRule)

    @Test
    fun coldStartToHomeAndNavigationSmokeTest() {
        val inst = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val shotDir = java.io.File(inst.targetContext.getExternalFilesDir(null), "qa_screenshots").apply { mkdirs() }

        fun captureScreen(filename: String) {
            composeRule.waitForIdle()
            val bmp = inst.uiAutomation.takeScreenshot() ?: return
            java.io.File(shotDir, filename).outputStream().use { out ->
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, out)
            }
            bmp.recycle()
        }

        // 1. 1x Android 12+ SplashScreen -> langsung masuk Home tanpa multi-splash/banner hop (360dp safe)
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                composeRule.onAllNodesWithContentDescription("HimeEve logo").fetchSemanticsNodes().isNotEmpty() &&
                    composeRule.onAllNodesWithTag("home_cat_0").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        org.junit.Assert.assertTrue(
            "Cold start must go directly to Home without showing Banner Screen",
            composeRule.onAllNodesWithText("Mulai menjelajah").fetchSemanticsNodes().isEmpty()
        )
        // Wait briefly for initial posters to settle before taking 360dp Home screenshot
        composeRule.waitUntil(timeoutMillis = 12_000L) {
            runCatching {
                composeRule.onAllNodesWithTag("quick_access_Rilis Baru").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        android.os.SystemClock.sleep(1_500L)
        captureScreen("01_home_360dp.png")

        // 1b. Verify top navbar category chips switch cleanly and return to Semua
        composeRule.onNodeWithTag("home_cat_101").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Katalog Anime").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_cat_0").performClick()
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            composeRule.onAllNodesWithTag("quick_access_Rilis Baru").fetchSemanticsNodes().isNotEmpty()
        }

        // 2. Verify Quick Access "Rilis Baru" opens CatalogScreen and Back preserves Home state
        composeRule.onNodeWithTag("quick_access_Rilis Baru").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Rilis Terbaru").fetchSemanticsNodes().isNotEmpty()
        }
        android.os.SystemClock.sleep(1_500L)
        captureScreen("02_catalog_360dp.png")
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("home_cat_0").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("quick_access_Anime").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Verify Quick Access "Anime" opens CatalogScreen and Back preserves Home
        composeRule.onNodeWithTag("quick_access_Anime").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Rekomendasi").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("home_cat_0").fetchSemanticsNodes().isNotEmpty()
        }

        // 4. Navigate to Cari, run real search via chip, capture screenshot, and open DetailsScreen
        composeRule.onNodeWithText("Cari").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pencarian Populer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Kimi no Na wa").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithTag("search_result_card").fetchSemanticsNodes().isNotEmpty()
        }
        android.os.SystemClock.sleep(1_200L)
        captureScreen("03_search_360dp.png")
        composeRule.onAllNodesWithTag("search_result_card").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Komentar").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Video").fetchSemanticsNodes().isNotEmpty()
        }
        // Wait for stream readiness on DetailsScreen and capture screenshot
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Memuat").fetchSemanticsNodes().isEmpty()
        }
        android.os.SystemClock.sleep(1_000L)
        captureScreen("04_details_360dp.png")
        composeRule.onNodeWithText("Komentar").performClick()
        composeRule.onNodeWithText("Video").performClick()
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Cari").fetchSemanticsNodes().isNotEmpty()
        }

        // 5. Navigate to Koleksi tab
        composeRule.onNodeWithText("Koleksi").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Daftar Tonton").fetchSemanticsNodes().isNotEmpty()
        }

        // 6. Navigate to Saya -> Verify no duplicate "Koleksi Saya" -> Masuk / Daftar -> Unduhan Saya -> Pengingat Episode -> Pengaturan Aplikasi
        composeRule.onNodeWithText("Saya").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Masuk / Daftar").fetchSemanticsNodes().isNotEmpty()
        }
        org.junit.Assert.assertTrue(
            "ProfileScreen must NOT contain duplicate 'Koleksi Saya' menu",
            composeRule.onAllNodesWithText("Koleksi Saya").fetchSemanticsNodes().isEmpty()
        )
        captureScreen("05_profile_360dp.png")
        composeRule.onNodeWithText("Masuk / Daftar").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan Aplikasi").fetchSemanticsNodes().isEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Cek Pembaruan & Tentang HimeEve").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cek Pembaruan & Tentang HimeEve").performScrollTo()
        composeRule.onNodeWithText("Unduhan Saya").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan Aplikasi").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("Unduhan").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengingat Episode").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cek Pembaruan & Tentang HimeEve").performScrollTo()
        composeRule.onNodeWithText("Pengingat Episode").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan Aplikasi").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithText("Pengingat Episode").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan Aplikasi").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Cek Pembaruan & Tentang HimeEve").performScrollTo()
        composeRule.onNodeWithText("Pengaturan Aplikasi").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Notifikasi Rilisan Baru").fetchSemanticsNodes().isNotEmpty()
        }
        captureScreen("06_settings_360dp.png")
        composeRule.onNodeWithText("Notifikasi Rilisan Baru").performScrollTo().performClick()
        androidx.test.espresso.Espresso.pressBack()

        // 7. Rapid tab switching stress loop (Home -> Cari -> Koleksi -> Saya -> Home x2)
        repeat(2) {
            composeRule.onNodeWithText("Beranda").performClick()
            composeRule.onNodeWithText("Cari").performClick()
            composeRule.onNodeWithText("Koleksi").performClick()
            composeRule.onNodeWithText("Saya").performClick()
        }
        composeRule.onNodeWithText("Beranda").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("home_cat_0").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
