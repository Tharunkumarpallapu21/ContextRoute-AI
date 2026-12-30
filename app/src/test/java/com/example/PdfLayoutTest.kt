package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.home.HomeMapScreen
import com.example.data.model.AppSettingsState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.home.WizardStepContainer
import com.example.ui.navigation.BottomNavTab
import com.example.ui.navigation.ContextRouteBottomBar
import com.example.ui.theme.ContextRouteTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-mdpi")
class PdfLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tabsFollowSelectionAndKeepAllDestinationsReachable() {
        val active = mutableStateOf(BottomNavTab.HOME)
        compose.setContent {
            ContextRouteTheme {
                ContextRouteBottomBar(active.value, { active.value = it })
            }
        }
        BottomNavTab.entries.forEach { tab ->
            compose.onNodeWithTag(tab.testTag).assertIsDisplayed().performClick().assertIsSelected()
            compose.runOnIdle { assertEquals(tab, active.value) }
        }
    }

    @Test
    fun journeyKeepsAllFiveLabelsAndHonorsDisabledAction() {
        val enabled = mutableStateOf(false)
        var calls = 0
        compose.setContent {
            ContextRouteTheme {
                WizardStepContainer(
                    currentStep = 1,
                    title = "Plan your journey",
                    subtitle = "Choose your starting point and destination.",
                    primaryButtonText = "Next: Travel Context",
                    isPrimaryEnabled = enabled.value,
                    onPrimaryClick = { calls++ }
                ) {}
            }
        }
        listOf("Location", "Context", "Vehicle", "Road", "Route").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }
        val next = compose.onNodeWithTag("wizard_primary_button")
        next.assertIsDisplayed().assertIsNotEnabled()
        compose.runOnIdle { enabled.value = true }
        next.performClick()
        compose.runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun homeMapShortcutsDispatchIndependently() {
        var toggles = 0
        var emergencyOpens = 0
        compose.setContent {
            ContextRouteTheme {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    HomeMapScreen(
                        uiState = RoutePlannerUiState(),
                        settings = AppSettingsState(),
                        onViewportChanged = { _, _ -> },
                        onZoomIn = {},
                        onZoomOut = {},
                        onRecenter = {},
                        onOpenSearch = {},
                        onOpenProfile = {},
                        onLocationPermissionResult = {},
                        onRetryGps = {},
                        onToggleTraffic = { toggles++ },
                        onOpenEmergency = { emergencyOpens++ }
                    )
                }
            }
        }
        compose.onNodeWithTag("home_toggle_traffic").assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(1, toggles)
            assertEquals(0, emergencyOpens)
        }
        compose.onNodeWithTag("home_emergency").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, emergencyOpens) }
    }
}
