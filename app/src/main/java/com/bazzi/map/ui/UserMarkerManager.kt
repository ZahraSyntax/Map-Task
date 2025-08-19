package com.bazzi.map.ui

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import com.carto.styles.MarkerStyleBuilder
import com.carto.utils.BitmapUtils
import org.neshan.common.model.LatLng
import org.neshan.mapsdk.MapView
import org.neshan.mapsdk.model.Marker

class UserMarkerManager(
    private val map: MapView,
    private val res: Resources,
    @DrawableRes private val iconRes: Int,
    private val sizePx: Float = 70f
) {
    private var marker: Marker? = null
    private var last: LatLng? = null

    private val style by lazy {
        MarkerStyleBuilder().apply {
            size = sizePx
            bitmap = BitmapUtils.createBitmapFromAndroidBitmap(
                BitmapFactory.decodeResource(res, iconRes)
            )
        }.buildStyle()
    }

    fun update(latLng: LatLng, minMoveMeters: Float = 1f) {
        val prev = last
        if (marker == null) {
            marker = Marker(latLng, style)
            map.addMarker(marker)
            last = latLng
            return
        }
        if (prev == null || distanceMeters(prev, latLng) >= minMoveMeters) {
            marker?.setLatLng(latLng)
            last = latLng
        }
    }

    private fun distanceMeters(a: LatLng, b: LatLng): Float {
        val out = FloatArray(1)
        android.location.Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, out)
        return out[0]
    }
}
