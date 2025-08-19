package com.bazzi.map.ui

import org.neshan.common.model.LatLng

object CsvExporter {
    fun buildCsv(points: List<LatLng>): String {
        val sb = StringBuilder("lat,lng\n")
        for (p in points) {
            sb.append(p.latitude).append(',').append(p.longitude).append('\n')
        }
        return sb.toString()
    }
}
