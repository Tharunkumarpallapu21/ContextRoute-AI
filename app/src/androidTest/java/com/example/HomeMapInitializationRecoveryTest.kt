package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.model.GeoPoint
import com.example.ui.map.HomeMapLibre
import com.example.ui.map.MapLibreNetworkConfig
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Verifies that a recoverable MapLibre initialization exception is isolated
 * from Compose and that the Retry action can initialize the real MapView.
 */
@RunWith(AndroidJUnit4::class)
class HomeMapInitializationRecoveryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initializationFailureShowsRetryAndRetryCreatesRealMapView() {
        val attempts = AtomicInteger(0)

        composeRule.setContent {
            MaterialTheme {
                HomeMapLibre(
                    centerPoint = GeoPoint(17.3850, 78.4867),
                    zoomLevel = 10f,
                    onViewportChanged = { _, _ -> },
                    mapInitializer = { context ->
                        if (attempts.incrementAndGet() == 1) {
                            throw IllegalStateException("Injected initialization failure for test")
                        }
                        MapLibreNetworkConfig.initializeMapLibre(context)
                    }
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("home_map_unavailable")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_map_unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Retry map").performClick()

        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("home_map_view")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("home_map_view").assertIsDisplayed()
        assert(attempts.get() >= 2)
    }
}
