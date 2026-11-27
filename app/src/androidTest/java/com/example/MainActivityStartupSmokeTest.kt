package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real launcher Activity and its initial Home destination.
 *
 * Unlike isolated composable tests, this creates the production ViewModels,
 * navigation graph, MapLibre view and Android Activity lifecycle together.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityStartupSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launcherActivityReachesHomeAndShowsPrimaryNavigation() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_explore").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_report").assertIsDisplayed()
    }
}
