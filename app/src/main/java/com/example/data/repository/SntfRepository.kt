package com.example.data.repository

import com.example.data.local.FavoriteRouteDao
import com.example.data.local.FavoriteRouteEntity
import com.example.data.model.DayFilter
import com.example.data.model.JourneyOption
import com.example.data.model.Station
import com.example.data.model.TrainService
import com.example.data.model.TransitLine
import com.example.data.schedule.SntfScheduleData
import kotlinx.coroutines.flow.Flow

class SntfRepository(
    private val favoriteDao: FavoriteRouteDao
) {
    val allStations: List<Station>
        get() = SntfScheduleData.stations
    val allLines: List<TransitLine>
        get() = SntfScheduleData.lines

    fun observeFavorites(): Flow<List<FavoriteRouteEntity>> = favoriteDao.observeAll()

    suspend fun toggleFavorite(fromId: String, toId: String): Boolean {
        val id = FavoriteRouteEntity.makeId(fromId, toId)
        return if (favoriteDao.exists(id)) {
            favoriteDao.deleteById(id)
            false
        } else {
            favoriteDao.insert(
                FavoriteRouteEntity(
                    id = id,
                    fromStationId = fromId,
                    toStationId = toId
                )
            )
            true
        }
    }

    suspend fun removeFavorite(id: String) {
        favoriteDao.deleteById(id)
    }

    fun findJourneys(
        fromId: String,
        toId: String,
        dayFilter: DayFilter,
        includeTransfers: Boolean
    ): List<JourneyOption> = SntfScheduleData.findJourneys(
        fromId = fromId,
        toId = toId,
        dayFilter = dayFilter,
        includeTransfers = includeTransfers
    )

    fun trainsForLine(lineId: String, dayFilter: DayFilter): List<TrainService> =
        SntfScheduleData.trainsForLine(lineId, dayFilter)

    fun stationsForLine(lineId: String): List<Station> =
        SntfScheduleData.stationsForLine(lineId)

    fun nextDeparture(
        fromId: String,
        toId: String,
        currentMinutes: Int,
        dayFilter: DayFilter
    ): JourneyOption? = SntfScheduleData.nextDepartureForRoute(
        fromId = fromId,
        toId = toId,
        currentMinutes = currentMinutes,
        todayFilter = dayFilter
    )
}
