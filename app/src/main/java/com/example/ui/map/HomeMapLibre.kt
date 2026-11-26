package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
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
import org.maplibre.android.MapLibre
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
    hazards: List<HazardReport> = emptyList(),
    isPickerMode: Boolean = false,
    zoomInTrigger: Int = 0,
    zoomOutTrigger: Int = 0,
    recenterTrigger: Int = 0,
    onViewportChanged: (GeoPoint, Float) -> Unit
) {
    val context = LocalContext.current
    val markerHalfSizePx = with(LocalDensity.current) { 18.dp.roundToPx() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentPickerMode by rememberUpdatedState(isPickerMode)

    val mapView = remember(context) {
        MapLibre.getInstance(context)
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
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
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
