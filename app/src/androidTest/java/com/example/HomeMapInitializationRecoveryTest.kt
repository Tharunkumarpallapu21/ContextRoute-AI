package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.maps.MapView

/**
 * Verifies MapLibre initialization failure/retry and MapView retention through
 * ordinary Compose recomposition. The successful retry uses the real SDK.
 */
@RunWith(AndroidJUnit4::class)
class HomeMapInitializationRecoveryTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initializationFailureShowsRetryAndRetryCreatesOneReusableMapView() {
        val initializationAttempts = AtomicInteger(0)
        val mapViewCreations = AtomicInteger(0)

        composeRule.setContent {
            MaterialTheme {
                var zoomTrigger by remember { mutableIntStateOf(0) }
                Box(Modifier.fillMaxSize()) {
                    HomeMapLibre(
                        centerPoint = GeoPoint(17.3850, 78.4867),
                        zoomLevel = 10f,
                        zoomInTrigger = zoomTrigger,
                        onViewportChanged = { _, _ -> },
                        mapInitializer = { context ->
                            if (initializationAttempts.incrementAndGet() == 1) {
                                throw IllegalStateException("Injected initialization failure for test")
                            }
                            MapLibreNetworkConfig.initializeMapLibre(context)
                        },
                        mapViewFactory = { context ->
                            mapViewCreations.incrementAndGet()
                            MapView(context)
                        }
                    )
                    Button(
                        modifier = Modifier.align(Alignment.TopEnd),
                        onClick = { zoomTrigger++ }
                    ) {
                        Text("Force recomposition")
                    }
                }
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
        assertTrue(initializationAttempts.get() >= 2)
        assertEquals(1, mapViewCreations.get())

        composeRule.onNodeWithText("Force recomposition").performClick()
        composeRule.waitForIdle()

        assertEquals(
            "Ordinary recomposition must retain the existing MapView instance",
            1,
            mapViewCreations.get()
        )
    }
}
