package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Clock
import kotlin.random.Random
import kotlinx.coroutines.delay

/** How badly the fake server behaves. Rates are probabilities from 0.0 to 1.0. */
data class FakeApiConfig(
    val delayMillis: Long = 800,
    val failureRate: Double = 0.2,
    val emptyListRate: Double = 0.1,
)

class FakeVehicleRemoteDataSource(
    private val config: FakeApiConfig,
    private val random: Random,
    private val clock: Clock,
) : VehicleRemoteDataSource {

    override suspend fun fetchVehicles(): List<VehicleDto> {
        simulateNetwork()
        if (random.nextDouble() < config.emptyListRate) return emptyList()
        return seedVehicles.map(::withLiveReadings)
    }

    override suspend fun fetchVehicle(id: String): VehicleDto? {
        simulateNetwork()
        return seedVehicles.firstOrNull { it.id == id }?.let(::withLiveReadings)
    }

    /** Waits like a real request would, then fails some of the time. */
    private suspend fun simulateNetwork() {
        delay(config.delayMillis)
        if (random.nextDouble() >= config.failureRate) return
        if (random.nextBoolean()) throw SocketTimeoutException("Simulated timeout")
        throw IOException("Simulated loss of network")
    }

    /**
     * An online vehicle reports fresh speed and time on every request, so that
     * Refresh visibly does something. An offline one keeps its last report.
     */
    private fun withLiveReadings(vehicle: VehicleDto): VehicleDto {
        if (vehicle.status != ONLINE) return vehicle
        // A negative seed speed is deliberate bad data, so leave it untouched.
        val speed = vehicle.speedKmh?.let { if (it < 0) it else random.nextInt(0, 60) }
        return vehicle.copy(speedKmh = speed, lastUpdated = clock.instant().toString())
    }

    private companion object {
        const val ONLINE = "online"

        /** v3 and v4 carry bad data on purpose, to show how the app copes. */
        val seedVehicles = listOf(
            VehicleDto("v1", "Simple One", "Gen 1.5", 82, 172, 34, 1240, ONLINE, null),
            VehicleDto("v2", "Simple OneS", "Standard", 45, 81, 0, 3875, "offline", "2026-12-23T18:42:00Z"),
            VehicleDto("v3", "Simple One", "Gen 1", null, null, 21, 9021, ONLINE, null),
            VehicleDto("v4", "Simple Dot One", "Base", 12, 18, -1, 560, ONLINE, null),
        )
    }
}
