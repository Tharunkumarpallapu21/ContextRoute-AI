package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.ui.report.HazardBadgeIcon
import com.example.ui.report.ReportCategory
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.expressions.Expression.match
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.circlePitchAlignment
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.roundToInt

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

private const val TOMTOM_TRAFFIC_SOURCE_ID = "tomtom-traffic-flow-source"
private const val TOMTOM_TRAFFIC_LAYER_ID = "tomtom-traffic-flow-layer"

private const val ROUTE_SELECTED_SOURCE_ID = "route-selected-source"
private const val ROUTE_SELECTED_CASING_LAYER_ID = "route-selected-casing-layer"
private const val ROUTE_SELECTED_TRAFFIC_LAYER_ID = "route-selected-traffic-layer"

private const val ROUTE_ALT_0_SOURCE_ID = "route-alt-0-source"
private const val ROUTE_ALT_0_CASING_LAYER_ID = "route-alt-0-casing-layer"
private const val ROUTE_ALT_0_TRAFFIC_LAYER_ID = "route-alt-0-traffic-layer"

private const val ROUTE_ALT_1_SOURCE_ID = "route-alt-1-source"
private const val ROUTE_ALT_1_CASING_LAYER_ID = "route-alt-1-casing-layer"
private const val ROUTE_ALT_1_TRAFFIC_LAYER_ID = "route-alt-1-traffic-layer"

private const val EMPTY_GEOJSON = """{"type":"FeatureCollection","features":[]}"""

private const val OSM_VECTOR_STYLE = """
{
  "version": 8,
  "sources": {
    "openstreetmap": {
      "type": "raster",
      "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
      "tileSize": 256,
      "maxzoom": 19,
      "attribution": "© OpenStreetMap contributors"
    }
  },
  "layers": [
    {
      "id": "openstreetmap-raster",
      "type": "raster",
      "source": "openstreetmap",
      "minzoom": 0,
      "maxzoom": 22
    }
  ]
}
"""

@Composable
fun HomeMapLibre(
    centerPoint: GeoPoint,
    zoomLevel: Float,
    modifier: Modifier = Modifier,
    userGpsLocation: GeoPoint? = null,
    startLocation: GeoPoint? = null,
    destinationLocation: GeoPoint? = null,
    routes: List<RouteAlternative> = emptyList(),
    selectedRouteIndex: Int = 0,
    hazards: List<HazardReport> = emptyList(),
    showLiveTraffic: Boolean = false,
    trafficRefreshEpoch: Long = 0L,
    isPickerMode: Boolean = false,
    zoomInTrigger: Int = 0,
    zoomOutTrigger: Int = 0,
    recenterTrigger: Int = 0,
    onViewportChanged: (GeoPoint, Float) -> Unit
) {
    if (LocalInspectionMode.current) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                text = "Map Preview",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val context = LocalContext.current
    val markerHalfSizePx = with(LocalDensity.current) { 18.dp.roundToPx() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPickerMode by rememberUpdatedState(isPickerMode)

    val mapView = remember(context) {
        MapLibre.getInstance(context)
        runCatching {
            org.maplibre.android.offline.OfflineManager.getInstance(context)
                .setMaximumAmbientCacheSize(
                    50L * 1024L * 1024L,
                    object : org.maplibre.android.offline.OfflineManager.FileSourceCallback {
                        override fun onSuccess() {}
                        override fun onError(message: String) {}
                    }
                )
        }
        MapView(context).also { it.onCreate(null) }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleIsReady by remember { mutableStateOf(false) }
    var cameraRevision by remember { mutableIntStateOf(0) }
    var markerPositions by remember { mutableStateOf(emptyList<Pair<HazardReport, IntOffset>>()) }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = {}
        )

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

    DisposableEffect(mapView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onPause() }
            runCatching { mapView.onStop() }
            runCatching { mapView.onDestroy() }
        }
    }

    // Map initialization & hardware accelerated style setup
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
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

            // Instant first-frame camera positioning
            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(centerPoint.latitude, centerPoint.longitude),
                    zoomLevel.toDouble().coerceIn(4.0, 18.0)
                )
            )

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

            map.setStyle(org.maplibre.android.maps.Style.Builder().fromJson(OSM_VECTOR_STYLE)) { style ->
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

                val selectedTrafficColorExpr = match(
                    get("traffic_level"),
                    literal("green"), literal(0xFF1E8E3E.toInt()),
                    literal("orange"), literal(0xFFF57C00.toInt()),
                    literal("red"), literal(0xFFD32F2F.toInt()),
                    literal("dark_red"), literal(0xFF8B0000.toInt()),
                    /* fallback slate gray */ literal(0xFF78909C.toInt())
                )

                val unselectedTrafficColorExpr = match(
                    get("traffic_level"),
                    literal("green"), literal(0xFF1E8E3E.toInt()),
                    literal("orange"), literal(0xFFF57C00.toInt()),
                    literal("red"), literal(0xFFD32F2F.toInt()),
                    literal("dark_red"), literal(0xFF8B0000.toInt()),
                    /* fallback slate gray */ literal(0xFF78909C.toInt())
                )

                // Route Alternative Sources & Layers
                val routeSelectedSource = GeoJsonSource(ROUTE_SELECTED_SOURCE_ID, EMPTY_GEOJSON)
                val routeAlt0Source = GeoJsonSource(ROUTE_ALT_0_SOURCE_ID, EMPTY_GEOJSON)
                val routeAlt1Source = GeoJsonSource(ROUTE_ALT_1_SOURCE_ID, EMPTY_GEOJSON)

                style.addSource(routeAlt0Source)
                style.addSource(routeAlt1Source)
                style.addSource(routeSelectedSource)

                // Unselected Route 0 Casing & Traffic Layers
                val alt0Casing = LineLayer(ROUTE_ALT_0_CASING_LAYER_ID, ROUTE_ALT_0_SOURCE_ID).withProperties(
                    lineColor(0xFF90A4AE.toInt()),
                    lineWidth(5f),
                    lineOpacity(0.55f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND)
                )
                val alt0Traffic = LineLayer(ROUTE_ALT_0_TRAFFIC_LAYER_ID, ROUTE_ALT_0_SOURCE_ID).withProperties(
                    lineColor(unselectedTrafficColorExpr),
                    lineWidth(4f),
                    lineOpacity(0.55f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND)
                )

                // Unselected Route 1 Casing & Traffic Layers
                val alt1Casing = LineLayer(ROUTE_ALT_1_CASING_LAYER_ID, ROUTE_ALT_1_SOURCE_ID).withProperties(
                    lineColor(0xFF90A4AE.toInt()),
                    lineWidth(5f),
                    lineOpacity(0.55f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND)
                )
                val alt1Traffic = LineLayer(ROUTE_ALT_1_TRAFFIC_LAYER_ID, ROUTE_ALT_1_SOURCE_ID).withProperties(
                    lineColor(unselectedTrafficColorExpr),
                    lineWidth(4f),
                    lineOpacity(0.55f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND)
                )

                // Selected Active Route Casing & Traffic Layers
                val selectedCasing = LineLayer(ROUTE_SELECTED_CASING_LAYER_ID, ROUTE_SELECTED_SOURCE_ID).withProperties(
                    lineColor(0xFF1A73E8.toInt()),
                    lineWidth(9f),
                    lineOpacity(0.95f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND)
                )
                val selectedTraffic = LineLayer(ROUTE_SELECTED_TRAFFIC_LAYER_ID, ROUTE_SELECTED_SOURCE_ID).withProperties(
                    lineColor(selectedTrafficColorExpr),
                    lineWidth(6f),
                    lineOpacity(1.0f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND)
                )

                if (style.getLayer(HOME_PUCK_HALO_LAYER_ID) != null) {
                    style.addLayerBelow(alt0Casing, HOME_PUCK_HALO_LAYER_ID)
                    style.addLayerBelow(alt0Traffic, HOME_PUCK_HALO_LAYER_ID)
                    style.addLayerBelow(alt1Casing, HOME_PUCK_HALO_LAYER_ID)
                    style.addLayerBelow(alt1Traffic, HOME_PUCK_HALO_LAYER_ID)
                    style.addLayerBelow(selectedCasing, HOME_PUCK_HALO_LAYER_ID)
                    style.addLayerBelow(selectedTraffic, HOME_PUCK_HALO_LAYER_ID)
                } else {
                    style.addLayer(alt0Casing)
                    style.addLayer(alt0Traffic)
                    style.addLayer(alt1Casing)
                    style.addLayer(alt1Traffic)
                    style.addLayer(selectedCasing)
                    style.addLayer(selectedTraffic)
                }

                styleIsReady = true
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

    var lastAppliedEpoch by remember { mutableStateOf(-1L) }

    // Dynamic TomTom Live Traffic Flow Tile Layer
    LaunchedEffect(mapLibreMap, styleIsReady, showLiveTraffic, trafficRefreshEpoch) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect

        val apiKey = com.example.BuildConfig.TOMTOM_API_KEY
        val layerExists = style.getLayer(TOMTOM_TRAFFIC_LAYER_ID) != null
        val sourceExists = style.getSource(TOMTOM_TRAFFIC_SOURCE_ID) != null

        if (showLiveTraffic && apiKey.isNotBlank()) {
            if (lastAppliedEpoch != trafficRefreshEpoch || !layerExists || !sourceExists) {
                if (layerExists) style.removeLayer(TOMTOM_TRAFFIC_LAYER_ID)
                if (sourceExists) style.removeSource(TOMTOM_TRAFFIC_SOURCE_ID)

                val tileUrl = "https://api.tomtom.com/traffic/map/4/tile/flow/relative0/{z}/{x}/{y}.png?tileSize=256&key=$apiKey&refresh=$trafficRefreshEpoch"
                val tileSet = org.maplibre.android.style.sources.TileSet("2.1.0", tileUrl).apply {
                    minZoom = 0f
                    maxZoom = 22f
                }
                val rasterSource = org.maplibre.android.style.sources.RasterSource(TOMTOM_TRAFFIC_SOURCE_ID, tileSet, 256)
                style.addSource(rasterSource)

                val rasterLayer = org.maplibre.android.style.layers.RasterLayer(TOMTOM_TRAFFIC_LAYER_ID, TOMTOM_TRAFFIC_SOURCE_ID)
                if (style.getLayer(ROUTE_ALT_0_CASING_LAYER_ID) != null) {
                    style.addLayerBelow(rasterLayer, ROUTE_ALT_0_CASING_LAYER_ID)
                } else if (style.getLayer(HOME_PUCK_HALO_LAYER_ID) != null) {
                    style.addLayerBelow(rasterLayer, HOME_PUCK_HALO_LAYER_ID)
                } else if (style.getLayer("openstreetmap-raster") != null) {
                    style.addLayerAbove(rasterLayer, "openstreetmap-raster")
                } else {
                    style.addLayer(rasterLayer)
                }
                lastAppliedEpoch = trafficRefreshEpoch
            }
        } else {
            if (layerExists) style.removeLayer(TOMTOM_TRAFFIC_LAYER_ID)
            if (sourceExists) style.removeSource(TOMTOM_TRAFFIC_SOURCE_ID)
        }
    }

    // Update Valhalla Alternative Routes (Selected & Unselected) with Segment Traffic
    LaunchedEffect(mapLibreMap, styleIsReady, routes, selectedRouteIndex) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect

        val activeRoute = routes.getOrNull(selectedRouteIndex)
        val unselectedRoutes = routes.filterIndexed { idx, _ -> idx != selectedRouteIndex }

        // Selected active route GeoJSON
        val activeSource = style.getSource(ROUTE_SELECTED_SOURCE_ID) as? GeoJsonSource
        if (activeRoute != null && activeRoute.geometry.size >= 2) {
            val json = buildRouteSegmentFeatureCollectionJson(activeRoute, isSelected = true)
            activeSource?.setGeoJson(json)
        } else {
            activeSource?.setGeoJson(EMPTY_GEOJSON)
        }

        // Unselected route 0 GeoJSON
        val alt0Source = style.getSource(ROUTE_ALT_0_SOURCE_ID) as? GeoJsonSource
        val alt0Route = unselectedRoutes.getOrNull(0)
        if (alt0Route != null && alt0Route.geometry.size >= 2) {
            val json = buildRouteSegmentFeatureCollectionJson(alt0Route, isSelected = false)
            alt0Source?.setGeoJson(json)
        } else {
            alt0Source?.setGeoJson(EMPTY_GEOJSON)
        }

        // Unselected route 1 GeoJSON
        val alt1Source = style.getSource(ROUTE_ALT_1_SOURCE_ID) as? GeoJsonSource
        val alt1Route = unselectedRoutes.getOrNull(1)
        if (alt1Route != null && alt1Route.geometry.size >= 2) {
            val json = buildRouteSegmentFeatureCollectionJson(alt1Route, isSelected = false)
            alt1Source?.setGeoJson(json)
        } else {
            alt1Source?.setGeoJson(EMPTY_GEOJSON)
        }
    }

    // Project hazard markers on camera movement with width/height guards
    LaunchedEffect(mapLibreMap, styleIsReady, hazards, cameraRevision) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
        if (mapView.width <= 0 || mapView.height <= 0) {
            markerPositions = emptyList()
            return@LaunchedEffect
        }
        markerPositions = hazards.mapNotNull { hazard ->
            val latitude = hazard.latitude ?: return@mapNotNull null
            val longitude = hazard.longitude ?: return@mapNotNull null
            val point = map.projection.toScreenLocation(LatLng(latitude, longitude))
            if (point.x !in -36f..(mapView.width + 36).toFloat() ||
                point.y !in -36f..(mapView.height + 36).toFloat()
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

private fun buildRouteSegmentFeatureCollectionJson(route: RouteAlternative, isSelected: Boolean): String {
    if (route.geometry.size < 2) return EMPTY_GEOJSON
    val features = if (route.trafficSegments.isNotEmpty()) {
        route.trafficSegments.mapNotNull { seg ->
            if (seg.points.size < 2) null else {
                val pts = seg.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                Feature.fromGeometry(LineString.fromLngLats(pts)).apply {
                    addStringProperty("traffic_level", seg.trafficLevel)
                    addBooleanProperty("is_selected", isSelected)
                }
            }
        }
    } else {
        val pts = route.geometry.map { Point.fromLngLat(it.longitude, it.latitude) }
        listOf(
            Feature.fromGeometry(LineString.fromLngLats(pts)).apply {
                addStringProperty("traffic_level", "unavailable")
                addBooleanProperty("is_selected", isSelected)
            }
        )
    }
    return org.maplibre.geojson.FeatureCollection.fromFeatures(features).toJson()
}
