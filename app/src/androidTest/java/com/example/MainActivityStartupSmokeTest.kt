package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real launcher Activity, Home destination, native MapLibre
 * host, primary navigation, offline/permission-denied startup and recreation.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityStartupSmokeTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun closeActivity() {
        scenario?.close()
        scenario = null
    }

    @Test
    fun launcherActivityReachesHomeAndCreatesNativeMapHost() {
        launchActivity()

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
        launchActivity()

        composeRule.onNodeWithTag("bottom_nav_explore").performClick()
        composeRule.onNodeWithTag("bottom_nav_explore").assertIsSelected()

        composeRule.onNodeWithTag("bottom_nav_report").performClick()
        composeRule.onNodeWithTag("bottom_nav_report").assertIsSelected()

        composeRule.onNodeWithTag("bottom_nav_home").performClick()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsSelected()
        composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
    }

    @Test
    fun mapViewIsNotRecreatedByOrdinaryHomeRecomposition() {
        launchActivity()
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("home_map_view")
                .fetchSemanticsNodes().isNotEmpty()
        }

        repeat(3) {
            composeRule.onNodeWithTag("map_zoom_in_button").performClick()
        }
        composeRule.waitForIdle()

        assert(
            composeRule.onAllNodesWithTag("home_map_view")
                .fetchSemanticsNodes().size == 1
        )
    }

    @Test
    fun coldActivityStartupRemainsUsableOfflineWithoutLocationPermissionOrGps() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val appId = BuildConfig.APPLICATION_ID
        val hadFinePermission =
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val hadCoarsePermission =
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val previousAirplaneMode =
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0)
        val previousLocationMode =
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE, 3)

        try {
            runShell("pm revoke $appId android.permission.ACCESS_FINE_LOCATION")
            runShell("pm revoke $appId android.permission.ACCESS_COARSE_LOCATION")
            runShell("settings put secure location_mode 0")
            runShell("settings put global airplane_mode_on 1")
            runShell("am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true")

            launchActivity()

            composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
            composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed()
        } finally {
            closeActivity()
            runShell("settings put secure location_mode $previousLocationMode")
            runShell("settings put global airplane_mode_on $previousAirplaneMode")
            runShell(
                "am broadcast -a android.intent.action.AIRPLANE_MODE --ez state " +
                    (previousAirplaneMode == 1)
            )
            if (hadFinePermission) {
                runShell("pm grant $appId android.permission.ACCESS_FINE_LOCATION")
            }
            if (hadCoarsePermission) {
                runShell("pm grant $appId android.permission.ACCESS_COARSE_LOCATION")
            }
        }
    }

    @Test
    fun homeRemainsAvailableAfterActivityRecreation() {
        launchActivity()
        scenario?.recreate()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_home").assertIsDisplayed()
    }

    private fun launchActivity() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        composeRule.waitForIdle()
    }

    private fun runShell(command: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand(command)
            .close()
    }
}
