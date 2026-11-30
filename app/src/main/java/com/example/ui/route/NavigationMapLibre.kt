package com.example.ui.route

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
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.ui.report.HazardBadgeIcon
import com.example.ui.report.ReportCategory
import com.example.ui.map.MapLibreNetworkConfig
import com.example.ui.map.MapProviderConfig
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circlePitchAlignment
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconRotate
import org.maplibre.android.style.layers.PropertyFactory.iconRotationAlignment
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.roundToInt

private const val ROUTE_SOURCE_ID = "navigation-route-source"
private const val ALTERNATE_ROUTES_SOURCE_ID = "navigation-alternate-routes-source"
private const val ALTERNATE_ROUTES_LAYER_ID = "navigation-alternate-routes-layer"
private const val PUCK_SOURCE_ID = "navigation-puck-source"
private const val HALO_SOURCE_ID = "navigation-halo-source"
private const val PUCK_IMAGE_ID = "navigation-puck-image"
private const val ROUTE_CASING_LAYER_ID = "navigation-route-casing"
private const val ROUTE_CORE_LAYER_ID = "navigation-route-core"
private const val PUCK_HALO_LAYER_ID = "navigation-puck-halo"
private const val PUCK_LAYER_ID = "navigation-puck"

@Composable
internal fun NavigationMapLibre(
    route: List<GeoPoint>,
    alternativeRoutes: List<List<GeoPoint>> = emptyList(),
    location: GeoPoint?,
    puckBearingDegrees: Double,
    isFollowingUser: Boolean,
    routeOverviewRequest: Int,
    hazards: List<HazardReport>,
    routeColor: Color,
    routeCasingColor: Color,
    puckColor: Color,
    puckSurfaceColor: Color,
    onGestureDetected: () -> Unit,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val markerHalfSizePx = with(LocalDensity.current) { 18.dp.roundToPx() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember(context) {
        MapLibreNetworkConfig.initialize(context)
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

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.uiSettings.isCompassEnabled = false
            map.uiSettings.isAttributionEnabled = true
            map.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    onGestureDetected()
                }
            }
            map.addOnCameraIdleListener {
                cameraRevision++
                val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
                onViewportChanged(
                    GeoPoint(target.latitude, target.longitude),
                    map.cameraPosition.zoom.toFloat()
                )
            }
            map.setStyle(org.maplibre.android.maps.Style.Builder().fromUri(MapProviderConfig.VECTOR_STYLE_URL)) { style ->
                val alternateRoutesSource = GeoJsonSource(ALTERNATE_ROUTES_SOURCE_ID, GeoJsonOptions())
                val routeSource = GeoJsonSource(ROUTE_SOURCE_ID, GeoJsonOptions())
                val puckSource = GeoJsonSource(PUCK_SOURCE_ID, Feature.fromGeometry(Point.fromLngLat(0.0, 0.0)))
                val haloSource = GeoJsonSource(HALO_SOURCE_ID, Feature.fromGeometry(Point.fromLngLat(0.0, 0.0)))
                style.addSource(alternateRoutesSource)
                style.addSource(routeSource)
                style.addSource(puckSource)
                style.addSource(haloSource)
                style.addLayer(
                    LineLayer(ALTERNATE_ROUTES_LAYER_ID, ALTERNATE_ROUTES_SOURCE_ID).withProperties(
                        lineColor("#91A4B8"),
                        lineWidth(5f),
                        lineCap(Property.LINE_CAP_ROUND),
                        lineJoin(Property.LINE_JOIN_ROUND)
                    )
                )
                style.addLayer(
                    LineLayer(ROUTE_CASING_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                        lineColor(routeCasingColor.toMapLibreHex()),
                        lineWidth(11f),
                        lineCap(Property.LINE_CAP_ROUND),
                        lineJoin(Property.LINE_JOIN_ROUND)
                    )
                )
                style.addLayer(
                    LineLayer(ROUTE_CORE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                        lineColor(routeColor.toMapLibreHex()),
                        lineWidth(7.5f),
                        lineCap(Property.LINE_CAP_ROUND),
                        lineJoin(Property.LINE_JOIN_ROUND)
                    )
                )
                style.addLayer(
                    CircleLayer(PUCK_HALO_LAYER_ID, HALO_SOURCE_ID).withProperties(
                        circleColor(routeColor.toMapLibreHex()),
                        circleOpacity(0.18f),
                        circleRadius(21f),
                        circlePitchAlignment(Property.CIRCLE_PITCH_ALIGNMENT_MAP)
                    )
                )
                style.addImage(PUCK_IMAGE_ID, createNavigationPuckBitmap(puckSurfaceColor, puckColor))
                style.addLayer(
                    SymbolLayer(PUCK_LAYER_ID, PUCK_SOURCE_ID).withProperties(
                        iconImage(PUCK_IMAGE_ID),
                        iconRotate(Expression.get("bearing")),
                        iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                        iconSize(0.72f),
                        iconAllowOverlap(true),
                        iconIgnorePlacement(true)
                    )
                )
                styleIsReady = true
            }
        }
    }

    LaunchedEffect(mapLibreMap, styleIsReady, alternativeRoutes) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
        val features = alternativeRoutes.mapNotNull { points ->
            if (points.size < 2) return@mapNotNull null
            Feature.fromGeometry(
                LineString.fromLngLats(points.map { Point.fromLngLat(it.longitude, it.latitude) })
            )
        }
        (style.getSource(ALTERNATE_ROUTES_SOURCE_ID) as? GeoJsonSource)
            ?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    LaunchedEffect(mapLibreMap, styleIsReady, route) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady) return@LaunchedEffect
        val coordinates = route.map { Point.fromLngLat(it.longitude, it.latitude) }
        val source = style.getSource(ROUTE_SOURCE_ID) as? GeoJsonSource ?: return@LaunchedEffect
        if (coordinates.size > 1) {
            source.setGeoJson(LineString.fromLngLats(coordinates))
        } else {
            source.setGeoJson("""{"type":"FeatureCollection","features":[]}""")
        }
    }

    LaunchedEffect(mapLibreMap, styleIsReady, location, puckBearingDegrees) {
        val style = mapLibreMap?.style ?: return@LaunchedEffect
        if (!styleIsReady || location == null) return@LaunchedEffect
        val point = Point.fromLngLat(location.longitude, location.latitude)
        val feature = Feature.fromGeometry(point).apply {
            addNumberProperty("bearing", puckBearingDegrees)
        }
        (style.getSource(PUCK_SOURCE_ID) as? GeoJsonSource)?.setGeoJson(feature)
        (style.getSource(HALO_SOURCE_ID) as? GeoJsonSource)?.setGeoJson(Feature.fromGeometry(point))
    }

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

    LaunchedEffect(mapLibreMap, styleIsReady, isFollowingUser, location, puckBearingDegrees) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleIsReady || !isFollowingUser || location == null) return@LaunchedEffect
        val density = context.resources.displayMetrics.density
        map.setPadding(0, (220 * density).toInt(), 0, (280 * density).toInt())
        val camera = CameraPosition.Builder()
            .target(LatLng(location.latitude, location.longitude))
            .zoom(17.5)
            .tilt(50.0)
            .bearing(puckBearingDegrees)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(camera), 800)
    }

    LaunchedEffect(mapLibreMap, styleIsReady, isFollowingUser, location, route) {
        val map = mapLibreMap ?: return@LaunchedEffect
        if (!styleIsReady || !isFollowingUser || location != null || route.isEmpty()) return@LaunchedEffect
        animateRouteOverview(map, route, context.resources.displayMetrics.density)
    }

    LaunchedEffect(mapLibreMap, styleIsReady, routeOverviewRequest, route, alternativeRoutes) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val overviewPoints = (listOf(route) + alternativeRoutes).flatten()
        if (!styleIsReady || routeOverviewRequest == 0 || overviewPoints.isEmpty()) return@LaunchedEffect
        animateRouteOverview(map, overviewPoints, context.resources.displayMetrics.density)
    }
}

private fun animateRouteOverview(
    map: MapLibreMap,
    route: List<GeoPoint>,
    density: Float
) {
    val bounds = LatLngBounds.Builder().includes(
        route.map { LatLng(it.latitude, it.longitude) }
    ).build()
    map.setPadding(0, 0, 0, 0)
    map.cameraPosition = CameraPosition.Builder(map.cameraPosition)
        .bearing(0.0)
        .tilt(0.0)
        .build()
    map.animateCamera(
        CameraUpdateFactory.newLatLngBounds(
            bounds,
            (32 * density).toInt(),
            (180 * density).toInt(),
            (32 * density).toInt(),
            (260 * density).toInt()
        ),
        800
    )
}

private fun createNavigationPuckBitmap(surfaceColor: Color, puckColor: Color): Bitmap {
    val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = surfaceColor.toArgb()
        setShadowLayer(5f, 0f, 2f, 0x55000000)
    }
    canvas.drawCircle(48f, 48f, 37f, circlePaint)
    val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = puckColor.toArgb()
        style = Paint.Style.FILL
    }
    val arrow = Path().apply {
        moveTo(48f, 15f)
        lineTo(72f, 70f)
        lineTo(48f, 58f)
        lineTo(24f, 70f)
        close()
    }
    canvas.drawPath(arrow, arrowPaint)
    return bitmap
}

private fun Color.toMapLibreHex(): String = String.format("#%06X", 0xFFFFFF and toArgb())
