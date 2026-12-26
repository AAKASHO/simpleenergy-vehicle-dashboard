package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Clock
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json

/** How badly the fake server behaves. Rates are probabilities from 0.0 to 1.0. */
data class FakeApiConfig(
    val delayMillis: Long = 800,
    val failureRate: Double = 0.2,
    // Off by default: an empty answer rightly clears the cache, which in a demo looks like lost data.
    val emptyListRate: Double = 0.0,
)

class FakeVehicleRemoteDataSource(
    private val config: FakeApiConfig,
    private val random: Random,
    private val clock: Clock,
    private val isOnline: () -> Boolean,
) : VehicleRemoteDataSource {

    override suspend fun fetchVehicles(): List<VehicleDto> {
        simulateNetwork()
        if (random.nextDouble() < config.emptyListRate) return emptyList()
        return serverVehicles().map(::withLiveReadings)
    }

    override suspend fun fetchVehicle(id: String): VehicleDto? {
        simulateNetwork()
        return serverVehicles().firstOrNull { it.id == id }?.let(::withLiveReadings)
    }

    /** Waits like a real request would, then fails some of the time. */
    private suspend fun simulateNetwork() {
        delay(config.delayMillis)
        if (!isOnline()) throw IOException("No network connection")
        if (random.nextDouble() >= config.failureRate) return
        if (random.nextBoolean()) throw SocketTimeoutException("Simulated timeout")
        throw IOException("Simulated loss of network")
    }

    /** Parses the response body, as an HTTP client would. */
    private fun serverVehicles(): List<VehicleDto> = json.decodeFromString(RESPONSE_BODY)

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

        /** New fields added by the server must not break an installed app. */
        val json = Json { ignoreUnknownKeys = true }

        /** v3 has fields missing and v4 an impossible speed, to show how the app copes. */
        val RESPONSE_BODY = """
            [
              {"id":"v1","name":"Simple One","model":"Gen 1.5","batteryPercent":82,"rangeKm":172,
               "speedKmh":34,"odometerKm":1240,"status":"online"},
              {"id":"v2","name":"Simple OneS","model":"Standard","batteryPercent":45,"rangeKm":81,
               "speedKmh":0,"odometerKm":3875,"status":"offline","lastUpdated":"2026-12-23T18:42:00Z"},
              {"id":"v3","name":"Simple One","model":"Gen 1","speedKmh":21,"odometerKm":9021,
               "status":"online"},
              {"id":"v4","name":"Simple Dot One","model":"Base","batteryPercent":12,"rangeKm":18,
               "speedKmh":-1,"odometerKm":560,"status":"online"}
            ]
        """.trimIndent()
    }
}
