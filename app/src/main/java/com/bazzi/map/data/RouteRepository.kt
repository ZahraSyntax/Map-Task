package com.bazzi.map.data

import org.neshan.common.model.LatLng

class RouteRepository(private val dao: RouteDao) {

    suspend fun openRoute(): Long =
        dao.insertRoute(RouteEntity(startTimeMillis = System.currentTimeMillis()))

    suspend fun savePoints(routeId: Long, pts: List<LatLng>, times: List<Long>) {
        val rows = pts.indices.map { i ->
            RoutePointEntity(
                routeId = routeId,
                lat = pts[i].latitude,
                lng = pts[i].longitude,
                tsMillis = times[i]
            )
        }
        dao.insertPoints(rows)

        dao.updateRoute(
            RouteEntity(
                id = routeId,
                startTimeMillis = rows.firstOrNull()?.tsMillis ?: System.currentTimeMillis(),
                endTimeMillis   = rows.lastOrNull()?.tsMillis  ?: System.currentTimeMillis()
            )
        )
    }
}
