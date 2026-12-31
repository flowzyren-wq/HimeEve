package com.himeeve.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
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
        // v1.8.2: 1x Android 12+ SplashScreen -> langsung masuk Home tanpa multi-splash/banner hop
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        org.junit.Assert.assertTrue(
            "Cold start must go directly to Home without showing Banner Screen",
            composeRule.onAllNodesWithText("Mulai menjelajah").fetchSemanticsNodes().isEmpty()
        )

        // Verify Quick Access "Rilis Baru" opens CatalogScreen 3-column grid without crash
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                composeRule.onAllNodesWithTag("quick_access_Rilis Baru").fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("quick_access_Rilis Baru").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Rilis Terbaru").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify Quick Access "Anime" opens CatalogScreen 3-column grid without crash
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithTag("quick_access_Anime").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("quick_access_Anime").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Rekomendasi").fetchSemanticsNodes().isNotEmpty()
        }
        androidx.test.espresso.Espresso.pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Search tab
        composeRule.onNodeWithText("Cari").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pencarian Populer").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Koleksi tab
        composeRule.onNodeWithText("Koleksi").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Daftar Tonton").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Saya (Profile) -> Pengingat -> Back -> Pengaturan -> Notifikasi Rilisan Baru
        composeRule.onNodeWithText("Saya").performClick()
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
