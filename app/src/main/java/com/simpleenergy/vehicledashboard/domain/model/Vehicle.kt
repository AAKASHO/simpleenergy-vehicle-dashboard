package com.simpleenergy.vehicledashboard.domain.model

import java.time.Instant

/**
 * A vehicle as the app understands it.
 *
 * A null reading means "the server did not send a value we can trust".
 * The UI shows a dash for it instead of a made-up number such as 0.
 */
data class Vehicle(
    val id: String,
    val name: String,
    val model: String,
    val batteryPercent: Int?,
    val rangeKm: Int?,
    val speedKmh: Int?,
    val odometerKm: Int?,
    val connectivity: ConnectivityStatus,
    val lastUpdated: Instant?,
)

enum class ConnectivityStatus { ONLINE, OFFLINE, UNKNOWN }
