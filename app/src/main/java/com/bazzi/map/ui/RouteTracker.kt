package com.bazzi.map.ui

import com.carto.graphics.Color
import com.carto.styles.LineStyleBuilder
import org.neshan.common.model.LatLng
import org.neshan.mapsdk.MapView
import org.neshan.mapsdk.model.Polyline

class RouteTracker(
    private val map: MapView,
    lineColor: Color = Color(0, 122, 255, 200),
    private val lineWidthPx: Float = 6f,
    private val minStepMeters: Float = 0.5f
) {
    private val points = ArrayList<LatLng>()
    private val times = ArrayList<Long>()
    private var polyline: Polyline? = null
    private var last: LatLng? = null
    var isTracking: Boolean = false
        private set

    private val style by lazy {
        LineStyleBuilder().apply { color = lineColor; width = lineWidthPx }.buildStyle()
    }

    fun start() {
        isTracking = true
        points.clear()
        times.clear()
        last = null
        polyline?.let { map.removePolyline(it) }
        polyline = null
    }

    fun stop() { isTracking = false }

    fun onLocation(latLng: LatLng, tsMillis: Long) {
        if (!isTracking) return
        val p = last
        if (p == null) {
            points.add(latLng); times.add(tsMillis); last = latLng
        } else if (distanceMeters(p, latLng) >= minStepMeters) {
            points.add(latLng); times.add(tsMillis); last = latLng
            draw()
        }
    }

    fun snapshotPoints(): List<LatLng> = ArrayList(points)
    fun snapshotTimes(): List<Long> = ArrayList(times)

    private fun draw() {
        if (points.size < 2) return
        polyline?.let { map.removePolyline(it) }
        val pl = Polyline(points, style)
        map.addPolyline(pl)
        polyline = pl
    }

    private fun distanceMeters(a: LatLng, b: LatLng): Float {
        val out = FloatArray(1)
        android.location.Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, out)
        return out[0]
    }
}
