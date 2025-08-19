package com.bazzi.map.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface RouteDao {

    @Insert
    suspend fun insertRoute(route: RouteEntity): Long

    @Insert
    suspend fun insertPoints(points: List<RoutePointEntity>)

    @Update
    suspend fun updateRoute(route: RouteEntity)

    @Query("SELECT * FROM route_points WHERE routeId = :routeId ORDER BY id ASC")
    suspend fun getPoints(routeId: Long): List<RoutePointEntity>
}
