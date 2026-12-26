package com.simpleenergy.vehicledashboard.data.remote

import kotlinx.serialization.Serializable

/**
 * Shape of one vehicle in the API response. Every field is nullable because a
 * server can omit anything; [com.simpleenergy.vehicledashboard.data.mapper.toDomain] decides what is usable.
 */
@Serializable
data class VehicleDto(
    val id: String? = null,
    val name: String? = null,
    val model: String? = null,
    val batteryPercent: Int? = null,
    val rangeKm: Int? = null,
    val speedKmh: Int? = null,
    val odometerKm: Int? = null,
    val status: String? = null,
    /** ISO-8601, e.g. "2026-12-24T11:30:00Z". */
    val lastUpdated: String? = null,
)
