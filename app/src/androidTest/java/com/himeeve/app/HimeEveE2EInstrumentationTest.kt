package com.himeeve.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
        // 1. 1x Android 12+ SplashScreen -> langsung masuk Home tanpa multi-splash/banner hop
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        org.junit.Assert.assertTrue(
            "Cold start must go directly to Home without showing Banner Screen",
            composeRule.onAllNodesWithText("Mulai menjelajah").fetchSemanticsNodes().isEmpty()
        )

        // 2. Verify Quick Access "Rilis Baru" opens CatalogScreen and Back preserves Home state
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                composeRule.onAllNodesWithTag("quick_access_Rilis Baru").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("quick_access_Rilis Baru").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Rilis Terbaru").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithTag("quick_access_Anime").fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Verify Quick Access "Anime" opens CatalogScreen and Back preserves Home
        composeRule.onNodeWithTag("quick_access_Anime").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Rekomendasi").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty()
        }

        // 4. Navigate to Cari, run real search via chip, and open DetailsScreen
        composeRule.onNodeWithText("Cari").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pencarian Populer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Kimi no Na wa").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("SIAP TONTON").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("SIAP TONTON").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("Komentar").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Video").fetchSemanticsNodes().isNotEmpty()
        }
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

        // 6. Navigate to Saya -> Masuk / Daftar (Login) -> Back -> Unduh -> Back -> Pengingat -> Back -> Pengaturan
        composeRule.onNodeWithText("Saya").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Masuk / Daftar").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Masuk / Daftar").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("0 Telah Mengikuti · 0 Fans").fetchSemanticsNodes().isEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Unduh").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Unduh").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Video tersimpan untuk offline").fetchSemanticsNodes().isEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengingat").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pengingat").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengingat Episode").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pengaturan").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Notifikasi Rilisan Baru").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Notifikasi Rilisan Baru").performScrollTo().performClick()
    }
}
