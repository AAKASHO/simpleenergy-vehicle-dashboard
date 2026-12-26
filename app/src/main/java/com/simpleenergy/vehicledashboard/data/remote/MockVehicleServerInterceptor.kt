package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Clock
import kotlin.random.Random
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** How badly the mock server behaves. Rates are probabilities from 0.0 to 1.0. */
data class MockApiConfig(
    val delayMillis: Long = 800,
    val failureRate: Double = 0.2,
    // Off by default: an empty answer rightly clears the cache, which in a demo looks like lost data.
    val emptyListRate: Double = 0.0,
)

/**
 * The mock server. It answers inside OkHttp, so requests never leave the phone while
 * Retrofit, status codes and JSON parsing work as they would against a real server.
 */
class MockVehicleServerInterceptor(
    private val config: MockApiConfig,
    private val random: Random,
    private val clock: Clock,
    private val isOnline: () -> Boolean,
    private val sleep: (Long) -> Unit = Thread::sleep,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        simulateNetwork()
        val request = chain.request()
        // "/vehicles" or "/vehicles/{id}"
        val path = request.url.pathSegments
        return when {
            path == listOf("vehicles") -> vehicleList(request)
            path.size == 2 && path[0] == "vehicles" -> vehicle(request, id = path[1])
            else -> notFound(request)
        }
    }

    /** Waits like a real request would, then fails some of the time. */
    private fun simulateNetwork() {
        // Blocking is fine here: interceptors run on OkHttp's own threads.
        sleep(config.delayMillis)
        if (!isOnline()) throw IOException("No network connection")
        if (random.nextDouble() >= config.failureRate) return
        if (random.nextBoolean()) throw SocketTimeoutException("Simulated timeout")
        throw IOException("Simulated loss of network")
    }

    private fun vehicleList(request: Request): Response {
        val isEmpty = random.nextDouble() < config.emptyListRate
        val vehicles = if (isEmpty) emptyList() else seedVehicles().map(::withLiveReadings)
        return jsonResponse(request, code = 200, body = Json.encodeToString(vehicles))
    }

    private fun vehicle(request: Request, id: String): Response {
        val vehicle = seedVehicles().firstOrNull { it.id == id } ?: return notFound(request)
        return jsonResponse(request, code = 200, body = Json.encodeToString(withLiveReadings(vehicle)))
    }

    private fun notFound(request: Request) =
        jsonResponse(request, code = 404, body = """{"message":"Not found"}""")

    private fun seedVehicles(): List<VehicleDto> = Json.decodeFromString(SEED_VEHICLES)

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

        /** v3 has fields missing and v4 an impossible speed, to show how the app copes. */
        val SEED_VEHICLES = """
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

internal fun jsonResponse(request: Request, code: Int, body: String): Response =
    Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message(if (code == 200) "OK" else "Error")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()
