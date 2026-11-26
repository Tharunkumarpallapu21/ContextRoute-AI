package com.example.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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
import org.maplibre.android.style.expressions.Expression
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
    userGpsLocation: GeoPoint?,
    startLocation: GeoPoint?,
    destinationLocation: GeoPoint?,
    hazards: List<HazardReport>,
    zoomInTrigger: Int,
    zoomOutTrigger: Int,
    recenterTrigger: Int,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val markerHalfSizePx = with(LocalDensity.current) { 18.dp.roundToPx() }
    val lifecycleOwner = LocalLifecycleOwner.current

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

            map.setStyle(org.maplibre.android.maps.Style.Builder().fromJson(OSM_VECTOR_STYLE)) { style ->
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

    // Project hazard markers on camera movement
    LaunchedEffect(mapLibreMap, styleIsReady, hazards, cameraRevision) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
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

    // Animated Recenter to GPS location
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
    val bitmap = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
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
