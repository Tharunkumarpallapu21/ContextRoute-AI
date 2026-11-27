package com.example.ui.map

import android.graphics.Color
import com.example.data.model.GeoPoint
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

object RouteRenderer {

    fun computeBounds(points: List<GeoPoint>): LatLngBounds? {
        if (points.isEmpty()) return null
        if (points.size == 1) {
            val pt = LatLng(points.first().latitude, points.first().longitude)
            return LatLngBounds.Builder().include(pt).include(pt).build()
        }
        val builder = LatLngBounds.Builder()
        for (pt in points) {
            builder.include(LatLng(pt.latitude, pt.longitude))
        }
        return builder.build()
    }

    fun renderRoute(
        map: MapLibreMap,
        style: Style,
        geometry: List<GeoPoint>,
        origin: GeoPoint,
        destination: GeoPoint,
        routeLayerId: String = "cached-route-line",
        originLayerId: String = "cached-origin-marker",
        destLayerId: String = "cached-dest-marker"
    ) {
        if (geometry.isEmpty()) return

        val sourceId = "$routeLayerId-source"
        val coords = geometry.map { Point.fromLngLat(it.longitude, it.latitude) }
        val lineString = LineString.fromLngLats(coords)

        val existingSource = style.getSource(sourceId) as? GeoJsonSource
        if (existingSource != null) {
            existingSource.setGeoJson(lineString)
        } else {
            val source = GeoJsonSource(sourceId, lineString, GeoJsonOptions())
            style.addSource(source)
            val layer = LineLayer(routeLayerId, sourceId).withProperties(
                lineColor(Color.parseColor("#1976D2")),
                lineWidth(6f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
            style.addLayer(layer)
        }
    }

    fun fitCameraToRoute(map: MapLibreMap, geometry: List<GeoPoint>, paddingPx: Int = 80) {
        val bounds = computeBounds(geometry) ?: return
        if (geometry.size == 1) {
            val pt = LatLng(geometry.first().latitude, geometry.first().longitude)
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(pt, 14.0), 600)
        } else {
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, paddingPx), 600)
        }
    }
}
