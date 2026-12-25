package com.simpleenergy.vehicledashboard.data.mapper

import com.simpleenergy.vehicledashboard.data.remote.VehicleDto
import com.simpleenergy.vehicledashboard.domain.model.ConnectivityStatus
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import java.time.Instant
import java.time.format.DateTimeParseException

private const val UNKNOWN_NAME = "Unknown vehicle"
private const val UNKNOWN_MODEL = "Unknown model"

/**
 * Cleans up one API record. Returns null when there is no id, because such a
 * vehicle could be listed but never opened.
 */
fun VehicleDto.toDomain(): Vehicle? {
    val validId = id?.takeIf { it.isNotBlank() } ?: return null
    return Vehicle(
        id = validId,
        name = name?.takeIf { it.isNotBlank() } ?: UNKNOWN_NAME,
        model = model?.takeIf { it.isNotBlank() } ?: UNKNOWN_MODEL,
        // Impossible values are discarded rather than clamped: showing "0 km/h"
        // for a reading of -12 would present a guess as a fact.
        batteryPercent = batteryPercent?.takeIf { it in 0..100 },
        rangeKm = rangeKm?.takeIf { it >= 0 },
        speedKmh = speedKmh?.takeIf { it >= 0 },
        odometerKm = odometerKm?.takeIf { it >= 0 },
        connectivity = status.toConnectivityStatus(),
        lastUpdated = lastUpdated.toInstantOrNull(),
    )
}

private fun String?.toConnectivityStatus(): ConnectivityStatus =
    ConnectivityStatus.entries.firstOrNull { it.name.equals(this, ignoreCase = true) }
        ?: ConnectivityStatus.UNKNOWN

private fun String?.toInstantOrNull(): Instant? {
    if (this == null) return null
    return try {
        Instant.parse(this)
    } catch (e: DateTimeParseException) {
        null
    }
}
