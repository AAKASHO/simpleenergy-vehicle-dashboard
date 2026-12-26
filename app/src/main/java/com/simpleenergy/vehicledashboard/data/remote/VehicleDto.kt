package com.simpleenergy.vehicledashboard.data.remote

/**
 * Shape of one vehicle in the API response. Every field is nullable because a
 * server can omit anything; [com.simpleenergy.vehicledashboard.data.mapper.toDomain] decides what is usable.
 */
data class VehicleDto(
    val id: String?,
    val name: String?,
    val model: String?,
    val batteryPercent: Int?,
    val rangeKm: Int?,
    val speedKmh: Int?,
    val odometerKm: Int?,
    val status: String?,
    /** ISO-8601, e.g. "2026-12-24T11:30:00Z". */
    val lastUpdated: String?,
)
