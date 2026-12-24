package com.example.ui.route

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.IndiaFormatters
import com.example.data.local.LocationHelper
import com.example.data.model.AppSettingsState
import com.example.data.model.GeoPoint
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.ui.map.HomeMapLibre
import com.example.ui.map.InteractiveVectorMap
import com.example.ui.map.TrafficLegend
import com.example.ui.navigation.RoutePlannerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteAlternativesScreen(
    uiState: RoutePlannerUiState,
    settings: AppSettingsState,
    onBackClick: () -> Unit,
    onSelectRoute: (Int) -> Unit,
    onOpenRouteDetails: (Int) -> Unit,
    onOpenRoutePreview: (Int) -> Unit,
    onRetryFindRoutes: () -> Unit,
    onEditLocations: () -> Unit,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val routes = (uiState.routingResult as? RoutingResult.Success)?.routes.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier.fillMaxWidth().background(
                    Brush.horizontalGradient(listOf(Color(0xFF092C64), Color(0xFF005BDB))))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_desc),
                            tint = Color.White)
                    }
                    Text("Route Alternatives", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = Color.White)
                }
                Box(Modifier.fillMaxWidth().height(92.dp)) {
                    Image(painter = painterResource(R.drawable.journey_priority_approved),
                        contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.46f).height(92.dp))
                    Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.46f).height(92.dp)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF10458F), Color.Transparent))))
                    Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.57f)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Choose your route", style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${uiState.startingLocation.ifBlank { "GPS Location" }} → ${uiState.destinationLocation}",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFFEAF3FF),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Interactive map preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.28f)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    HomeMapLibre(
                        centerPoint = uiState.mapCenter,
                        zoomLevel = uiState.mapZoom,
                        onViewportChanged = onViewportChanged,
                        userGpsLocation = uiState.userGpsLocation,
                        startLocation = uiState.startSelection.coordinates,
                        destinationLocation = uiState.destinationSelection.coordinates,
                        routes = routes,
                        selectedRouteIndex = uiState.selectedRouteIndex,
                        hazards = uiState.localHazards,
                        showLiveTraffic = uiState.showLiveTraffic,
                        trafficRefreshEpoch = uiState.trafficRefreshEpoch
                    )

                    // Persistent Traffic Legend Overlay on Alternative Routes screen
                    if (uiState.showLiveTraffic) {
                        TrafficLegend(
                            status = uiState.trafficStatus,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 12.dp, bottom = 12.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.72f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp
                ) {
                    when {
                        uiState.isLoadingRoutes -> {
                            RouteRequestState(
                                loading = true, offline = !uiState.isNetworkAvailable,
                                title = if (uiState.isNetworkAvailable) "Finding your routes" else "Checking saved routes",
                                message = if (uiState.isNetworkAvailable) "Checking available routes and saved route data."
                                    else "Looking for a saved route for this journey.",
                                onEditLocations = onEditLocations, onRetry = onRetryFindRoutes
                            )
                        }

                        uiState.routingResult is RoutingResult.Unavailable -> {
                            val unavailable = uiState.routingResult
                            RouteRequestState(
                                loading = false,
                                offline = !uiState.isNetworkAvailable ||
                                    unavailable.title.contains("offline", ignoreCase = true) ||
                                    unavailable.title.contains("connection", ignoreCase = true),
                                title = unavailable.title, message = unavailable.reason,
                                onEditLocations = onEditLocations, onRetry = onRetryFindRoutes
                            )
                        }

                        routes.isNotEmpty() -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("route_alternatives_list"),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item(key = "provider_note") {
                                    val success = uiState.routingResult as RoutingResult.Success
                                    Text(
                                        text = "${routes.size} route(s) from ${success.providerName} (${success.profileUsed} profile)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }

                                if (uiState.cacheStatusMessage != null) {
                                    item(key = "cache_status_banner") {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Info,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = uiState.cacheStatusMessage,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(
                                                    onClick = onRetryFindRoutes,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .testTag("refresh_routes_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Refresh,
                                                        contentDescription = "Force Refresh Routes",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(routes, key = { _, route -> route.routeId }) { index, route ->
                                    var shown by remember(route.routeId) { mutableStateOf(false) }
                                    LaunchedEffect(route.routeId) { shown = true }
                                    val opacity by animateFloatAsState(
                                        targetValue = if (shown) 1f else 0f,
                                        animationSpec = tween(220, delayMillis = (index * 35).coerceAtMost(140)),
                                        label = "route_card_appearance")
                                    Box(Modifier.alpha(opacity)) {
                                    RouteAlternativeCard(
                                        route = route,
                                        index = index,
                                        isSelected = index == uiState.selectedRouteIndex,
                                        onSelect = { onSelectRoute(index) },
                                        onViewDetails = { onOpenRouteDetails(index) },
                                        onPreview = { onOpenRoutePreview(index) }
                                    )
                                    }
                                }
                            }
                        }

                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(onClick = onEditLocations, shape = RoundedCornerShape(10.dp)) {
                                    Text("Choose locations to find routes")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteAlternativeCard(
    route: RouteAlternative,
    index: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onViewDetails: () -> Unit,
    onPreview: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)).clickable(onClick = onSelect)
            .testTag("route_alternative_${index + 1}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp,
            if (isSelected) colors.primary else colors.outlineVariant),
        shadowElevation = if (isSelected) 2.dp else 0.dp
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(shape = RoundedCornerShape(9.dp), color = colors.primary, contentColor = colors.onPrimary) {
                    Text("${index + 1}", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(route.routeLabel, style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface, fontWeight = FontWeight.Bold)
                    Text("${IndiaFormatters.formatEtaMinutes(route.durationMinutes)} • ${LocationHelper.formatDistanceKm(route.distanceKm)}",
                        style = MaterialTheme.typography.bodyMedium, color = colors.primary,
                        fontWeight = FontWeight.SemiBold)
                    Text(route.provenance.badgeLabel, style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant)
                }
                if (route.geometry.size > 1) {
                    RouteGeometryThumbnail(route.geometry, Modifier.size(width = 86.dp, height = 68.dp))
                }
            }
            if (route.characteristics.isNotEmpty()) {
                Text(route.characteristics.joinToString(" • "), style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant)
            }
            if (isSelected) {
                route.suitabilityReasons.forEach { reason ->
                    Text("• $reason", style = MaterialTheme.typography.bodySmall, color = colors.onSurface)
                }
                if (route.preferenceCaveats.isNotEmpty()) {
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.surface) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.Info, contentDescription = null,
                                tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(route.preferenceCaveats.joinToString(" "), style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onViewDetails, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)) { Text("Route Details") }
                    Button(onClick = onPreview, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)) { Text("Preview") }
                }
            }
        }
    }
}

/** Schematic thumbnail of the actual provider geometry; not a road photograph. */
@Composable
private fun RouteGeometryThumbnail(points: List<GeoPoint>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier.clip(RoundedCornerShape(10.dp)).background(colors.surfaceVariant)) {
        if (points.size < 2) return@Canvas
        val minLat = points.minOf { it.latitude }
        val maxLat = points.maxOf { it.latitude }
        val minLon = points.minOf { it.longitude }
        val maxLon = points.maxOf { it.longitude }
        val latSpan = (maxLat - minLat).coerceAtLeast(0.000001)
        val lonSpan = (maxLon - minLon).coerceAtLeast(0.000001)
        val pad = 9.dp.toPx()
        val scale = minOf((size.width - 2 * pad) / lonSpan, (size.height - 2 * pad) / latSpan)
        fun pos(point: GeoPoint): Offset = Offset(
            ((size.width - lonSpan * scale) / 2 + (point.longitude - minLon) * scale).toFloat(),
            ((size.height - latSpan * scale) / 2 + (maxLat - point.latitude) * scale).toFloat()
        )
        val path = Path().apply {
            val start = pos(points.first())
            moveTo(start.x, start.y)
            points.drop(1).forEach { val p = pos(it); lineTo(p.x, p.y) }
        }
        drawPath(path, color = colors.surface, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, color = colors.primary, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(colors.surface, 5.dp.toPx(), pos(points.first()))
        drawCircle(colors.primary, 3.dp.toPx(), pos(points.first()))
        drawCircle(colors.primary, 5.dp.toPx(), pos(points.last()))
        drawCircle(colors.surface, 2.dp.toPx(), pos(points.last()))
    }
}

/** UI-only animation. It never changes routing state, delays results or invents a route. */
@Composable
private fun RouteRequestState(
    loading: Boolean,
    offline: Boolean,
    title: String,
    message: String,
    onEditLocations: () -> Unit,
    onRetry: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(if (loading) "route_loading_state" else "route_unavailable_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = if (loading) Color(0xFF092C64) else colors.surfaceContainerLow,
            border = if (loading) null else BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (loading) {
                    RouteSearchMotion()
                } else {
                    RouteUnavailableMotion(offline)
                }
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    color = if (loading) Color.White else colors.onSurface, textAlign = TextAlign.Center)
                Text(message, style = MaterialTheme.typography.bodyMedium,
                    color = if (loading) Color(0xFFEAF3FF) else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center)
                if (!loading) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditLocations,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Edit Locations", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        }
                        Button(onClick = onRetry, shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteSearchMotion() {
    val transition = rememberInfiniteTransition(label = "route_search_motion")
    val phase by transition.animateFloat(0f, 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "route_search_phase")
    Canvas(Modifier.fillMaxWidth().height(108.dp)) {
        val w = size.width
        val h = size.height
        for (index in 0..5) {
            val x = w * index / 5f
            drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x + w * 0.24f, h), 1.dp.toPx())
            val y = h * index / 5f
            drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), 1.dp.toPx())
        }
        val points = listOf(Offset(w*.10f,h*.78f), Offset(w*.25f,h*.78f),
            Offset(w*.38f,h*.34f), Offset(w*.57f,h*.62f), Offset(w*.74f,h*.25f), Offset(w*.90f,h*.25f))
        val track = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(track, Color(0xFF438FFF), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val segment = (phase * (points.size - 1)).coerceIn(0f, points.size - 1.0001f)
        val index = segment.toInt().coerceIn(0, points.lastIndex - 1)
        val fraction = segment - index
        val dot = points[index] + (points[index + 1] - points[index]) * fraction
        drawCircle(Color(0xFF9CCAFF).copy(alpha = 0.35f), 11.dp.toPx(), dot)
        drawCircle(Color.White, 4.5.dp.toPx(), dot)
        drawCircle(Color(0xFF9CCAFF), 6.dp.toPx(), points.first())
        drawCircle(Color.White, 7.dp.toPx(), points.last())
        drawCircle(Color(0xFF005BDB), 3.dp.toPx(), points.last())
    }
}

@Composable
private fun RouteUnavailableMotion(offline: Boolean) {
    val colors = MaterialTheme.colorScheme
    val pulse = rememberInfiniteTransition(label = "unavailable_ambient")
    val scale by pulse.animateFloat(0.82f, 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "ambient_ring")
    Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(colors.primary.copy(alpha = 0.10f), radius = size.minDimension * 0.47f * scale)
            drawCircle(colors.primary.copy(alpha = 0.13f), radius = size.minDimension * 0.35f)
        }
        Surface(shape = CircleShape, color = colors.surface, modifier = Modifier.size(50.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(if (offline) Icons.Outlined.WifiOff else Icons.Outlined.WarningAmber,
                    contentDescription = null, tint = colors.primary, modifier = Modifier.size(25.dp))
            }
        }
    }
}
