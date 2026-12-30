package com.himeeve.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HimeEveE2EInstrumentationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldStartToHomeAndNavigationSmokeTest() {
        composeRule.waitUntil(timeoutMillis = 15_000L) {
            composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Mulai Nonton").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Lewati").fetchSemanticsNodes().isNotEmpty()
        }

        if (composeRule.onAllNodesWithText("Lewati").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Lewati").performClick()
        } else if (composeRule.onAllNodesWithText("Mulai Nonton").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Mulai Nonton").performClick()
        }

        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithText("HIMEEVE").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Search tab
        composeRule.onNodeWithText("Cari").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pencarian Populer").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Saya (Profile) -> Pengaturan
        composeRule.onNodeWithText("Saya").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Pengaturan").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("Pengaturan").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
