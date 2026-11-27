package com.example.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.ui.report.HazardBadgeIcon
import com.example.ui.report.ReportCategory
import com.example.diagnostics.StartupDiagnostics
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circlePitchAlignment
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException

private const val HOME_PUCK_SOURCE_ID = "home-puck-source"
private const val HOME_HALO_SOURCE_ID = "home-halo-source"
private const val HOME_PUCK_IMAGE_ID = "home-puck-image"
private const val HOME_PUCK_HALO_LAYER_ID = "home-puck-halo"
private const val HOME_PUCK_LAYER_ID = "home-puck"

private const val START_PIN_SOURCE_ID = "home-start-pin-source"
private const val START_PIN_IMAGE_ID = "home-start-pin-image"
private const val START_PIN_LAYER_ID = "home-start-pin-layer"

private const val DEST_PIN_SOURCE_ID = "home-dest-pin-source"
private const val DEST_PIN_IMAGE_ID = "home-dest-pin-image"
private const val DEST_PIN_LAYER_ID = "home-dest-pin-layer"

private const val EMPTY_GEOJSON = """{"type":"FeatureCollection","features":[]}"""



@Composable
fun HomeMapLibre(
    centerPoint: GeoPoint,
    zoomLevel: Float,
    modifier: Modifier = Modifier,
    userGpsLocation: GeoPoint? = null,
    startLocation: GeoPoint? = null,
    destinationLocation: GeoPoint? = null,
    hazards: List<HazardReport> = emptyList(),
    isPickerMode: Boolean = false,
    zoomInTrigger: Int = 0,
    zoomOutTrigger: Int = 0,
    recenterTrigger: Int = 0,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    mapInitializer: (Context) -> Unit = { MapLibreNetworkConfig.initializeMapLibre(it) },
    mapViewFactory: (Context) -> MapView = { MapView(it) }
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val markerHalfSizePx = with(LocalDensity.current) { 18.dp.roundToPx() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPickerMode by rememberUpdatedState(isPickerMode)

    // MapLibre is deliberately initialized after Compose has had a frame to draw
    // the Home chrome. A map SDK failure must not take down the whole Home screen.
    var mapView by remember(appContext) { mutableStateOf<MapView?>(null) }
    var mapInitializationError by remember(appContext) { mutableStateOf<String?>(null) }
    var mapInitializationAttempt by remember(appContext) { mutableIntStateOf(0) }

    LaunchedEffect(appContext, mapInitializationAttempt) {
        mapInitializationError = null
        StartupDiagnostics.recordStage(appContext, "home_map_initialization")
        withFrameNanos { }
        try {
            mapInitializer(appContext)
            val candidate = mapViewFactory(context)
            try {
                candidate.onCreate(null)
                mapView = candidate
                StartupDiagnostics.recordStage(appContext, "home_map_view_created")
            } catch (failure: Exception) {
                candidate.onDestroy()
                throw failure
            } catch (failure: LinkageError) {
                candidate.onDestroy()
                throw failure
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            StartupDiagnostics.recordFailure(appContext, "map_view_initialization_failed", failure)
            Log.e("ContextRouteMap", "MapView initialization failed", failure)
            mapInitializationError = "The map could not be initialized. You can retry."
        } catch (failure: LinkageError) {
            StartupDiagnostics.recordFailure(appContext, "maplibre_native_initialization_failed", failure)
            Log.e("ContextRouteMap", "MapLibre native library initialization failed", failure)
            mapInitializationError = "Map components are unavailable on this device. You can retry."
        }
    }

    val activeMapView = mapView
    if (activeMapView == null) {
        Box(
            modifier = modifier.fillMaxSize().testTag(
                if (mapInitializationError == null) "home_map_initializing" else "home_map_unavailable"
            ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (mapInitializationError == null) {
                    CircularProgressIndicator()
                    Text("Preparing map…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        mapInitializationError.orEmpty(),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = { mapInitializationAttempt++ }) {
                        Text("Retry map")
                    }
                }
            }
        }
        return
    }

    var mapLibreMap by remember(activeMapView) { mutableStateOf<MapLibreMap?>(null) }
    var styleIsReady by remember { mutableStateOf(false) }
    var cameraRevision by remember { mutableIntStateOf(0) }
    var markerPositions by remember { mutableStateOf(emptyList<Pair<HazardReport, IntOffset>>()) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { activeMapView },
            modifier = Modifier.fillMaxSize().testTag("home_map_view"),
            update = {}
        )

        if (mapInitializationError != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            mapInitializationError.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = {
                            mapLibreMap = null
                            styleIsReady = false
                            mapView = null
                            mapInitializationAttempt++
                        }) {
                            Text("Retry map")
                        }
                    }
                }
            }
        }

        // Overlay hazard markers aligned with MapLibre camera projections
        markerPositions.forEach { (hazard, position) ->
            HazardBadgeIcon(
                category = ReportCategory.from(hazard.hazardType),
                size = 36.dp,
                modifier = Modifier.offset { position }
            )
        }

        // Center Pin overlay in Picker Mode
        if (isPickerMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 36.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Pinned location target",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }
    }

    DisposableEffect(activeMapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> activeMapView.onStart()
                Lifecycle.Event.ON_RESUME -> activeMapView.onResume()
                Lifecycle.Event.ON_PAUSE -> activeMapView.onPause()
                Lifecycle.Event.ON_STOP -> activeMapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val currentState = lifecycleOwner.lifecycle.currentState
            if (currentState.isAtLeast(Lifecycle.State.RESUMED)) activeMapView.onPause()
            if (currentState.isAtLeast(Lifecycle.State.STARTED)) activeMapView.onStop()
            activeMapView.onDestroy()
        }
    }

    // Map initialization & hardware accelerated style setup
    LaunchedEffect(activeMapView) {
        activeMapView.getMapAsync { map ->
            try {
            mapLibreMap = map
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = true
                isZoomGesturesEnabled = true
                isScrollGesturesEnabled = true
                isRotateGesturesEnabled = true
                isTiltGesturesEnabled = true
                isDoubleTapGesturesEnabled = true
            }

            // Set initial camera position smoothly
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(centerPoint.latitude, centerPoint.longitude))
                .zoom(zoomLevel.toDouble().coerceIn(4.0, 18.0))
                .build()

            // Viewport update callback fired ONLY when camera motion finishes (idle)
            map.addOnCameraIdleListener {
                cameraRevision++
                val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                onViewportChanged(
                    GeoPoint(target.latitude, target.longitude),
                    map.cameraPosition.zoom.toFloat()
                )
            }

            // Tap on map in picker mode animates camera target to tapped location
            map.addOnMapClickListener { point ->
                if (currentPickerMode) {
                    map.animateCamera(CameraUpdateFactory.newLatLng(point), 300)
                }
                true
            }

            map.setStyle(org.maplibre.android.maps.Style.Builder().fromUri(MapProviderConfig.VECTOR_STYLE_URL)) { style ->
                try {
                // User GPS Puck Sources & Layers
                val puckSource = GeoJsonSource(HOME_PUCK_SOURCE_ID, Feature.fromGeometry(Point.fromLngLat(0.0, 0.0)))
                val haloSource = GeoJsonSource(HOME_HALO_SOURCE_ID, Feature.fromGeometry(Point.fromLngLat(0.0, 0.0)))
                style.addSource(puckSource)
                style.addSource(haloSource)

                style.addLayer(
                    CircleLayer(HOME_PUCK_HALO_LAYER_ID, HOME_HALO_SOURCE_ID).withProperties(
                        circleColor(0xFF1E88E5.toInt()),
                        circleOpacity(0.22f),
                        circleRadius(24f),
                        circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP)
                    )
                )

                style.addImage(HOME_PUCK_IMAGE_ID, createHomePuckBitmap())
                style.addLayer(
                    SymbolLayer(HOME_PUCK_LAYER_ID, HOME_PUCK_SOURCE_ID).withProperties(
                        iconImage(HOME_PUCK_IMAGE_ID),
                        iconSize(0.75f),
                        iconAllowOverlap(true),
                        iconIgnorePlacement(true)
                    )
                )

                // Start Location Pin Source & Layer
                val startPinSource = GeoJsonSource(START_PIN_SOURCE_ID, EMPTY_GEOJSON)
                style.addSource(startPinSource)
                style.addImage(START_PIN_IMAGE_ID, createMarkerPinBitmap(0xFF4CAF50.toInt())) // Green start pin
                style.addLayer(
                    SymbolLayer(START_PIN_LAYER_ID, START_PIN_SOURCE_ID).withProperties(
                        iconImage(START_PIN_IMAGE_ID),
                        iconSize(0.85f),
                        iconAllowOverlap(true),
                        iconIgnorePlacement(true)
                    )
                )

                // Destination Location Pin Source & Layer
                val destPinSource = GeoJsonSource(DEST_PIN_SOURCE_ID, EMPTY_GEOJSON)
                style.addSource(destPinSource)
                style.addImage(DEST_PIN_IMAGE_ID, createMarkerPinBitmap(0xFF1976D2.toInt())) // Blue dest pin
                style.addLayer(
                    SymbolLayer(DEST_PIN_LAYER_ID, DEST_PIN_SOURCE_ID).withProperties(
                        iconImage(DEST_PIN_IMAGE_ID),
                        iconSize(0.85f),
                        iconAllowOverlap(true),
                        iconIgnorePlacement(true)
                    )
                )

                styleIsReady = true
                } catch (failure: Exception) {
                    StartupDiagnostics.recordFailure(appContext, "map_style_configuration_failed", failure)
                    Log.e("ContextRouteMap", "MapLibre style configuration failed", failure)
                    mapInitializationError = "The map style could not be loaded. You can retry."
                } catch (failure: LinkageError) {
                    StartupDiagnostics.recordFailure(appContext, "map_native_style_configuration_failed", failure)
                    Log.e("ContextRouteMap", "MapLibre native style configuration failed", failure)
                    mapInitializationError = "Map rendering is unavailable on this device. You can retry."
                }
            }
            } catch (failure: Exception) {
                StartupDiagnostics.recordFailure(appContext, "map_async_setup_failed", failure)
                Log.e("ContextRouteMap", "MapLibre map/style setup failed", failure)
                mapInitializationError = "The map could not be prepared. You can retry."
            } catch (failure: LinkageError) {
                StartupDiagnostics.recordFailure(appContext, "map_native_setup_failed", failure)
                Log.e("ContextRouteMap", "MapLibre native map setup failed", failure)
                mapInitializationError = "Map rendering is unavailable on this device. You can retry."
            }
        }
    }

    // Update GPS puck location
    LaunchedEffect(mapLibreMap, styleIsReady, userGpsLocation) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady || userGpsLocation == null) return@LaunchedEffect
        val point = Point.fromLngLat(userGpsLocation.longitude, userGpsLocation.latitude)
        (style.getSource(HOME_PUCK_SOURCE_ID) as? GeoJsonSource)?.setGeoJson(Feature.fromGeometry(point))
        (style.getSource(HOME_HALO_SOURCE_ID) as? GeoJsonSource)?.setGeoJson(Feature.fromGeometry(point))
    }

    // Update Start Pin location
    LaunchedEffect(mapLibreMap, styleIsReady, startLocation) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
        val source = style.getSource(START_PIN_SOURCE_ID) as? GeoJsonSource ?: return@LaunchedEffect
        if (startLocation != null) {
            source.setGeoJson(Feature.fromGeometry(Point.fromLngLat(startLocation.longitude, startLocation.latitude)))
        } else {
            source.setGeoJson(EMPTY_GEOJSON)
        }
    }

    // Update Destination Pin location
    LaunchedEffect(mapLibreMap, styleIsReady, destinationLocation) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
        val source = style.getSource(DEST_PIN_SOURCE_ID) as? GeoJsonSource ?: return@LaunchedEffect
        if (destinationLocation != null) {
            source.setGeoJson(Feature.fromGeometry(Point.fromLngLat(destinationLocation.longitude, destinationLocation.latitude)))
        } else {
            source.setGeoJson(EMPTY_GEOJSON)
        }
    }

    // Project hazard markers on camera movement with width/height guards
    LaunchedEffect(mapLibreMap, styleIsReady, hazards, cameraRevision) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
        if (activeMapView.width <= 0 || activeMapView.height <= 0) {
            markerPositions = emptyList()
            return@LaunchedEffect
        }
        markerPositions = hazards.mapNotNull { hazard ->
            val latitude = hazard.latitude ?: return@mapNotNull null
            val longitude = hazard.longitude ?: return@mapNotNull null
            val point = map.projection.toScreenLocation(LatLng(latitude, longitude))
            if (point.x !in -36f..(activeMapView.width + 36).toFloat() ||
                point.y !in -36f..(activeMapView.height + 36).toFloat()
            ) {
                null
            } else {
                hazard to IntOffset(
                    point.x.roundToInt() - markerHalfSizePx,
                    point.y.roundToInt() - markerHalfSizePx
                )
            }
        }
    }

    // Animated Zoom In
    LaunchedEffect(zoomInTrigger) {
        if (zoomInTrigger > 0) {
            mapLibreMap?.animateCamera(CameraUpdateFactory.zoomIn(), 300)
        }
    }

    // Animated Zoom Out
    LaunchedEffect(zoomOutTrigger) {
        if (zoomOutTrigger > 0) {
            mapLibreMap?.animateCamera(CameraUpdateFactory.zoomOut(), 300)
        }
    }

    // Animated Recenter to GPS location or centerPoint
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) {
            val target = userGpsLocation ?: centerPoint
            val cameraUpdate = CameraUpdateFactory.newLatLngZoom(
                LatLng(target.latitude, target.longitude),
                15.5
            )
            mapLibreMap?.animateCamera(cameraUpdate, 800)
        }
    }
}

private fun createHomePuckBitmap(): Bitmap {
    val bitmap = createBitmap(80, 80, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        setShadowLayer(6f, 0f, 2f, 0x44000000)
    }
    canvas.drawCircle(40f, 40f, 32f, outerPaint)

    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1976D2.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(40f, 40f, 22f, innerPaint)

    val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(40f, 40f, 8f, centerDotPaint)
    return bitmap
}

private fun createMarkerPinBitmap(colorInt: Int): Bitmap {
    val bitmap = createBitmap(72, 72, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x44000000
    }
    canvas.drawCircle(36f, 36f, 30f, shadowPaint)

    val whiteBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(36f, 36f, 26f, whiteBorderPaint)

    val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorInt
        style = Paint.Style.FILL
    }
    canvas.drawCircle(36f, 36f, 20f, pinPaint)
    return bitmap
}
