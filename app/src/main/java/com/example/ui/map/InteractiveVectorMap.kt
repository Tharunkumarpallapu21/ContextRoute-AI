package com.example.ui.map

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.ui.report.HazardBadgeIcon
import com.example.ui.report.ReportCategory
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

data class MapPinMarker(
    val id: String,
    val title: String,
    val point: GeoPoint,
    val isEmergency: Boolean = false
)

@Composable
fun InteractiveVectorMap(
    centerPoint: GeoPoint,
    zoomLevel: Float,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    modifier: Modifier = Modifier,
    userGpsLocation: GeoPoint? = null,
    startLocation: GeoPoint? = null,
    destinationLocation: GeoPoint? = null,
    routes: List<RouteAlternative> = emptyList(),
    selectedRouteIndex: Int = 0,
    hazards: List<HazardReport> = emptyList(),
    extraMarkers: List<MapPinMarker> = emptyList(),
    isPickerMode: Boolean = false,
    showOsmTiles: Boolean = true,
    allowNetworkTiles: Boolean = true,
    onTileLoadStatusChanged: ((Boolean) -> Unit)? = null,
    attributionBottomPaddingDp: Int = 10
) {
    val context = LocalContext.current
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }

    val loadedTiles = remember { mutableStateMapOf<String, Bitmap?>() }
    var tileFetchGeneration by remember { mutableIntStateOf(0) }
    var hadAnyTileFailure by remember { mutableStateOf(false) }

    val tileSizePx = 256.0
    val clampedZoom = zoomLevel.coerceIn(4.0f, 17.5f)
    val intZoom = floor(clampedZoom).toInt().coerceIn(4, 17)
    val scaleFactor = 2.0.pow((clampedZoom - intZoom).toDouble())
    val scaledTilePx = tileSizePx * scaleFactor

    // Fetch visible OSM tiles whenever viewport settles
    LaunchedEffect(
        centerPoint.latitude,
        centerPoint.longitude,
        intZoom,
        canvasWidthPx,
        canvasHeightPx,
        showOsmTiles,
        allowNetworkTiles
    ) {
        if (!showOsmTiles || canvasWidthPx <= 0f || canvasHeightPx <= 0f) {
            onTileLoadStatusChanged?.invoke(true)
            return@LaunchedEffect
        }

        val numTiles = 1 shl intZoom
        val centerTileX = lonToWorldX(centerPoint.longitude, intZoom)
        val centerTileY = latToWorldY(centerPoint.latitude, intZoom)

        val halfTilesX = ((canvasWidthPx / 2.0) / scaledTilePx).toInt() + 1
        val halfTilesY = ((canvasHeightPx / 2.0) / scaledTilePx).toInt() + 1

        val minTx = (floor(centerTileX).toInt() - halfTilesX).coerceIn(0, numTiles - 1)
        val maxTx = (floor(centerTileX).toInt() + halfTilesX).coerceIn(0, numTiles - 1)
        val minTy = (floor(centerTileY).toInt() - halfTilesY).coerceIn(0, numTiles - 1)
        val maxTy = (floor(centerTileY).toInt() + halfTilesY).coerceIn(0, numTiles - 1)

        var anyRequested = false
        var anyFailed = false

        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val key = "$intZoom/$tx/$ty"
                if (loadedTiles.containsKey(key)) continue
                anyRequested = true
                launch {
                    val bmp = OsmTileCache.getTile(
                        context = context,
                        zoom = intZoom,
                        x = tx,
                        y = ty,
                        allowNetwork = allowNetworkTiles
                    )
                    loadedTiles[key] = bmp
                    if (bmp == null && allowNetworkTiles) {
                        anyFailed = true
                        hadAnyTileFailure = true
                    } else if (bmp != null) {
                        hadAnyTileFailure = false
                    }
                    tileFetchGeneration++
                }
            }
        }
        if (anyRequested && !allowNetworkTiles) {
            onTileLoadStatusChanged?.invoke(false)
        } else if (!anyFailed) {
            onTileLoadStatusChanged?.invoke(true)
        }
    }

    LaunchedEffect(hadAnyTileFailure) {
        onTileLoadStatusChanged?.invoke(!hadAnyTileFailure)
    }

    val landFill = MaterialTheme.colorScheme.surface
    val waterFill = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val routePrimaryColor = MaterialTheme.colorScheme.primary
    val routeSecondaryColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val routeCasingColor = MaterialTheme.colorScheme.surface
    val warningColor = MaterialTheme.colorScheme.error
    val pinOuterColor = MaterialTheme.colorScheme.primary
    val pinInnerColor = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(waterFill)
            .onSizeChanged { size ->
                canvasWidthPx = size.width.toFloat()
                canvasHeightPx = size.height.toFloat()
            }
            .pointerInput(centerPoint, clampedZoom, canvasWidthPx, canvasHeightPx) {
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val nextZoom = (clampedZoom + (ln(zoomChange.toDouble()) / ln(2.0)).toFloat())
                        .coerceIn(4.0f, 17.5f)
                    val curWorldScale = tileSizePx * 2.0.pow(clampedZoom.toDouble())
                    val centerWorldPxX = lonToNormalizedX(centerPoint.longitude) * curWorldScale - pan.x
                    val centerWorldPxY = latToNormalizedY(centerPoint.latitude) * curWorldScale - pan.y

                    val newLat = normalizedYToLat((centerWorldPxY / curWorldScale).coerceIn(0.05, 0.95))
                    val newLon = normalizedXToLon((centerWorldPxX / curWorldScale).coerceIn(0.05, 0.95))
                    onViewportChanged(GeoPoint(newLat, newLon), nextZoom)
                }
            }
            .pointerInput(centerPoint, clampedZoom) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (canvasWidthPx > 0f && canvasHeightPx > 0f) {
                            val curWorldScale = tileSizePx * 2.0.pow(clampedZoom.toDouble())
                            val centerX = lonToNormalizedX(centerPoint.longitude) * curWorldScale
                            val centerY = latToNormalizedY(centerPoint.latitude) * curWorldScale
                            val targetX = centerX + (tapOffset.x - canvasWidthPx / 2f)
                            val targetY = centerY + (tapOffset.y - canvasHeightPx / 2f)
                            val nextLat = normalizedYToLat((targetY / curWorldScale).coerceIn(0.05, 0.95))
                            val nextLon = normalizedXToLon((targetX / curWorldScale).coerceIn(0.05, 0.95))
                            onViewportChanged(GeoPoint(nextLat, nextLon), (clampedZoom + 1.2f).coerceIn(4.0f, 17.5f))
                        }
                    }
                )
            }
            .testTag("interactive_vector_map")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Observe tileFetchGeneration so canvas redraws cleanly as tiles arrive
            val _tick = tileFetchGeneration

            val totalWorldPx = tileSizePx * 2.0.pow(clampedZoom.toDouble())
            val centerPxX = lonToNormalizedX(centerPoint.longitude) * totalWorldPx
            val centerPxY = latToNormalizedY(centerPoint.latitude) * totalWorldPx

            fun toScreen(point: GeoPoint): Offset {
                val px = lonToNormalizedX(point.longitude) * totalWorldPx
                val py = latToNormalizedY(point.latitude) * totalWorldPx
                return Offset(
                    x = (size.width / 2f) + (px - centerPxX).toFloat(),
                    y = (size.height / 2f) + (py - centerPxY).toFloat()
                )
            }

            // 1. Vector Geographic Base (India subcontinent coastline polygon + grid)
            val indiaLandPath = Path().apply {
                INDIA_COASTLINE_POLYGON.forEachIndexed { idx, pt ->
                    val offset = toScreen(pt)
                    if (idx == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                }
                close()
            }
            drawPath(path = indiaLandPath, color = landFill)
            drawPath(
                path = indiaLandPath,
                color = gridLineColor,
                style = Stroke(width = 2.5f)
            )

            // Lat/Lon vector graticule
            val latStep = if (clampedZoom < 7f) 4.0 else if (clampedZoom < 11f) 1.0 else 0.1
            val lonStep = latStep
            val topLeftLat = normalizedYToLat(((centerPxY - size.height / 2f) / totalWorldPx).coerceIn(0.01, 0.99))
            val botRightLat = normalizedYToLat(((centerPxY + size.height / 2f) / totalWorldPx).coerceIn(0.01, 0.99))
            val topLeftLon = normalizedXToLon(((centerPxX - size.width / 2f) / totalWorldPx).coerceIn(0.01, 0.99))
            val botRightLon = normalizedXToLon(((centerPxX + size.width / 2f) / totalWorldPx).coerceIn(0.01, 0.99))

            val minLat = minOf(topLeftLat, botRightLat)
            val maxLat = maxOf(topLeftLat, botRightLat)
            var latLine = floor(minLat / latStep) * latStep
            var safety = 0
            while (latLine <= maxLat && safety++ < 40) {
                val y = toScreen(GeoPoint(latLine, centerPoint.longitude)).y
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                latLine += latStep
            }

            val minLon = minOf(topLeftLon, botRightLon)
            val maxLon = maxOf(topLeftLon, botRightLon)
            var lonLine = floor(minLon / lonStep) * lonStep
            safety = 0
            while (lonLine <= maxLon && safety++ < 40) {
                val x = toScreen(GeoPoint(centerPoint.latitude, lonLine)).x
                drawLine(
                    color = gridLineColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                lonLine += lonStep
            }

            // Major Indian corridor reference lines on vector layer
            INDIA_ARTERIAL_LINKS.forEach { (a, b) ->
                drawLine(
                    color = gridLineColor.copy(alpha = 0.65f),
                    start = toScreen(a),
                    end = toScreen(b),
                    strokeWidth = 2f
                )
            }

            // 2. Render OSM Slippy Tiles if enabled and loaded
            if (showOsmTiles) {
                val numTiles = 1 shl intZoom
                val centerTileX = lonToWorldX(centerPoint.longitude, intZoom)
                val centerTileY = latToWorldY(centerPoint.latitude, intZoom)
                val halfTilesX = ((size.width / 2.0) / scaledTilePx).toInt() + 1
                val halfTilesY = ((size.height / 2.0) / scaledTilePx).toInt() + 1

                val minTx = (floor(centerTileX).toInt() - halfTilesX).coerceIn(0, numTiles - 1)
                val maxTx = (floor(centerTileX).toInt() + halfTilesX).coerceIn(0, numTiles - 1)
                val minTy = (floor(centerTileY).toInt() - halfTilesY).coerceIn(0, numTiles - 1)
                val maxTy = (floor(centerTileY).toInt() + halfTilesY).coerceIn(0, numTiles - 1)

                for (ty in minTy..maxTy) {
                    for (tx in minTx..maxTx) {
                        val bmp = loadedTiles["$intZoom/$tx/$ty"] ?: continue
                        val left = ((size.width / 2.0) + (tx - centerTileX) * scaledTilePx).roundToInt()
                        val top = ((size.height / 2.0) + (ty - centerTileY) * scaledTilePx).roundToInt()
                        val tileDim = scaledTilePx.roundToInt() + 1
                        drawImage(
                            image = bmp.asImageBitmap(),
                            dstOffset = IntOffset(left, top),
                            dstSize = IntSize(tileDim, tileDim)
                        )
                    }
                }
            }

            // 3. Draw Route Polylines (secondary first, active on top)
            routes.forEachIndexed { index, route ->
                if (index != selectedRouteIndex && route.geometry.size >= 2) {
                    val path = Path().apply {
                        route.geometry.forEachIndexed { pIdx, pt ->
                            val o = toScreen(pt)
                            if (pIdx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = routeSecondaryColor,
                        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            routes.getOrNull(selectedRouteIndex)?.let { activeRoute ->
                if (activeRoute.geometry.size >= 2) {
                    val path = Path().apply {
                        activeRoute.geometry.forEachIndexed { pIdx, pt ->
                            val o = toScreen(pt)
                            if (pIdx == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = routeCasingColor,
                        style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = routePrimaryColor,
                        style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 4. Extra Facility Markers
            extraMarkers.forEach { marker ->
                val o = toScreen(marker.point)
                drawCircle(color = routeCasingColor, radius = 13f, center = o)
                drawCircle(
                    color = if (marker.isEmergency) warningColor else pinOuterColor,
                    radius = 9f,
                    center = o
                )
            }

            // 6. Start Location Marker
            startLocation?.let { start ->
                val o = toScreen(start)
                drawCircle(color = routeCasingColor, radius = 16f, center = o)
                drawCircle(color = Color(0xFF1E8E3E), radius = 11f, center = o)
            }

            // 7. Destination Marker
            destinationLocation?.let { dest ->
                val o = toScreen(dest)
                drawCircle(color = routeCasingColor, radius = 18f, center = o)
                drawCircle(color = warningColor, radius = 12f, center = o)
                drawCircle(color = pinInnerColor, radius = 4f, center = o)
            }

            // 8. User GPS Marker (blue pulse ring + solid center)
            userGpsLocation?.let { gps ->
                val o = toScreen(gps)
                drawCircle(color = pinOuterColor.copy(alpha = 0.22f), radius = 28f, center = o)
                drawCircle(color = routeCasingColor, radius = 14f, center = o)
                drawCircle(color = pinOuterColor, radius = 10f, center = o)
            }
        }

        val markerSizePx = with(LocalDensity.current) { 36.dp.toPx() }
        val worldSizePx = tileSizePx * 2.0.pow(clampedZoom.toDouble())
        val centerWorldX = lonToNormalizedX(centerPoint.longitude) * worldSizePx
        val centerWorldY = latToNormalizedY(centerPoint.latitude) * worldSizePx
        hazards.forEach { hazard ->
            val lat = hazard.latitude
            val lon = hazard.longitude
            if (lat != null && lon != null && canvasWidthPx > 0f && canvasHeightPx > 0f) {
                val x = canvasWidthPx / 2f +
                    (lonToNormalizedX(lon) * worldSizePx - centerWorldX).toFloat()
                val y = canvasHeightPx / 2f +
                    (latToNormalizedY(lat) * worldSizePx - centerWorldY).toFloat()
                if (x >= -markerSizePx && x <= canvasWidthPx + markerSizePx &&
                    y >= -markerSizePx && y <= canvasHeightPx + markerSizePx
                ) {
                    HazardBadgeIcon(
                        category = ReportCategory.from(hazard.hazardType),
                        size = 36.dp,
                        modifier = Modifier.offset {
                            IntOffset(
                                (x - markerSizePx / 2f).roundToInt(),
                                (y - markerSizePx / 2f).roundToInt()
                            )
                        }
                    )
                }
            }
        }

        // Fixed Center Crosshair Pin in Picker Mode
        if (isPickerMode) {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Selected map center",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 28.dp)
                    .size(44.dp)
                    .testTag("map_picker_center_pin")
            )
        }

        // Required OpenStreetMap Attribution
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = attributionBottomPaddingDp.dp)
                .testTag("map_osm_attribution"),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
        ) {
            Text(
                text = stringResource(R.string.osm_attribution),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

private fun lonToNormalizedX(lon: Double): Double = (lon + 180.0) / 360.0

private fun latToNormalizedY(lat: Double): Double {
    val rad = Math.toRadians(lat.coerceIn(-85.0, 85.0))
    return (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0
}

private fun normalizedXToLon(normX: Double): Double = (normX * 360.0 - 180.0).coerceIn(-180.0, 180.0)

private fun normalizedYToLat(normY: Double): Double {
    val n = PI - 2.0 * PI * normY
    return Math.toDegrees(atan(sinh(n))).coerceIn(-85.0, 85.0)
}

private fun lonToWorldX(lon: Double, zoom: Int): Double = lonToNormalizedX(lon) * (1 shl zoom)

private fun latToWorldY(lat: Double, zoom: Int): Double = latToNormalizedY(lat) * (1 shl zoom)

private val INDIA_COASTLINE_POLYGON = listOf(
    GeoPoint(35.5, 74.0),
    GeoPoint(34.5, 77.5),
    GeoPoint(32.0, 79.0),
    GeoPoint(30.0, 80.5),
    GeoPoint(28.0, 83.5),
    GeoPoint(27.5, 88.2),
    GeoPoint(28.5, 94.0),
    GeoPoint(27.0, 97.0),
    GeoPoint(23.5, 94.0),
    GeoPoint(22.0, 92.5),
    GeoPoint(22.0, 89.0),
    GeoPoint(20.5, 86.8),
    GeoPoint(17.7, 83.3),
    GeoPoint(15.8, 80.3),
    GeoPoint(13.1, 80.3),
    GeoPoint(10.3, 79.8),
    GeoPoint(8.1, 77.5),
    GeoPoint(10.0, 76.2),
    GeoPoint(12.9, 74.8),
    GeoPoint(15.5, 73.8),
    GeoPoint(19.1, 72.8),
    GeoPoint(21.2, 72.5),
    GeoPoint(20.7, 70.4),
    GeoPoint(22.5, 69.0),
    GeoPoint(23.8, 68.5),
    GeoPoint(24.7, 71.0),
    GeoPoint(27.0, 70.0),
    GeoPoint(30.0, 73.8),
    GeoPoint(33.5, 74.2)
)

private val INDIA_ARTERIAL_LINKS = listOf(
    GeoPoint(28.6139, 77.2090) to GeoPoint(27.1767, 78.0081),
    GeoPoint(28.6139, 77.2090) to GeoPoint(26.9124, 75.7873),
    GeoPoint(26.9124, 75.7873) to GeoPoint(19.0760, 72.8777),
    GeoPoint(19.0760, 72.8777) to GeoPoint(12.9716, 77.5946),
    GeoPoint(12.9716, 77.5946) to GeoPoint(13.0827, 80.2707),
    GeoPoint(13.0827, 80.2707) to GeoPoint(17.3850, 78.4867),
    GeoPoint(17.3850, 78.4867) to GeoPoint(28.6139, 77.2090),
    GeoPoint(27.1767, 78.0081) to GeoPoint(25.3176, 82.9739),
    GeoPoint(25.3176, 82.9739) to GeoPoint(22.5726, 88.3639),
    GeoPoint(12.9716, 77.5946) to GeoPoint(9.9312, 76.2673)
)
