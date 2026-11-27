package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real launcher Activity, initial Home destination, native map
 * host, primary navigation and Activity recreation on the Android 16 emulator.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityStartupSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launcherActivityReachesHomeAndCreatesNativeMapHost() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_explore").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_report").assertIsDisplayed()

        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("home_map_view")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_map_view").assertIsDisplayed()
    }

    @Test
    fun homeExploreAndReportNavigationRemainsUsable() {
        composeRule.onNodeWithTag("bottom_nav_explore").performClick()
        composeRule.onNodeWithTag("bottom_nav_explore").assertIsSelected()

        composeRule.onNodeWithTag("bottom_nav_report").performClick()
        composeRule.onNodeWithTag("bottom_nav_report").assertIsSelected()

        composeRule.onNodeWithTag("bottom_nav_home").performClick()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsSelected()
        composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
    }

    @Test
    fun homeRemainsAvailableAfterActivityRecreation() {
        composeRule.activityRule.scenario.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed()
    }
}
