package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.model.GeoPoint
import com.example.data.model.LocationSearchTarget
import com.example.ui.home.InteractiveMapPickerView
import com.example.ui.navigation.RoutePlannerUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapPickerUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testOriginMapPickerHeaderAndConfirm() {
        var confirmed = false

        val uiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.STARTING_LOCATION,
            pickerCenter = GeoPoint(13.0827, 80.2707),
            pickerResolvedName = "Chennai, Tamil Nadu"
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.STARTING_LOCATION,
                uiState = uiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onConfirmClick = { confirmed = true }
            )
        }

        composeTestRule.onNodeWithText("Select Starting Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chennai, Tamil Nadu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_map_picker_button").performClick()

        assertTrue(confirmed)
    }

    @Test
    fun testDestinationMapPickerHeader() {
        val uiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.DESTINATION,
            pickerCenter = GeoPoint(12.9716, 77.5946),
            pickerResolvedName = "Bengaluru, Karnataka"
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.DESTINATION,
                uiState = uiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onConfirmClick = {}
            )
        }

        composeTestRule.onNodeWithText("Select Destination").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bengaluru, Karnataka").assertIsDisplayed()
    }
}
