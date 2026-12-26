package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException
import java.net.SocketTimeoutException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException

/** Real Retrofit and OkHttp; only the server at the end of the chain is a mock. */
class RetrofitVehicleRemoteDataSourceTest {

    private val now = Instant.parse("2026-12-24T11:30:00Z")
    private val waits = mutableListOf<Long>()
    private val requests = mutableListOf<String>()

    private fun source(failureRate: Double = 0.0, emptyListRate: Double = 0.0, online: Boolean = true) =
        sourceWith(
            Interceptor { chain ->
                requests += "${chain.request().method} ${chain.request().url.encodedPath}"
                chain.proceed(chain.request())
            },
            MockVehicleServerInterceptor(
                config = MockApiConfig(delayMillis = 800, failureRate = failureRate, emptyListRate = emptyListRate),
                random = Random(seed = 1),
                clock = Clock.fixed(now, ZoneOffset.UTC),
                isOnline = { online },
                sleep = { waits += it },
            ),
        )

    private fun sourceWith(vararg interceptors: Interceptor): RetrofitVehicleRemoteDataSource {
        val client = OkHttpClient.Builder()
        interceptors.forEach { client.addInterceptor(it) }
        return RetrofitVehicleRemoteDataSource(createVehicleApi(client.build()))
    }

    @Test
    fun `requests the REST endpoints`() = runTest {
        val source = source()

        source.fetchVehicles()
        source.fetchVehicle("v1")

        assertEquals(listOf("GET /vehicles", "GET /vehicles/v1"), requests)
    }

    @Test
    fun `answers after the configured delay`() = runTest {
        assertTrue(source().fetchVehicles().isNotEmpty())
        assertEquals(listOf(800L), waits)
    }

    @Test
    fun `throws when a request is set to fail`() = runTest {
        val error = runCatching { source(failureRate = 1.0).fetchVehicles() }.exceptionOrNull()

        assertTrue(error is IOException)
    }

    @Test
    fun `throws a plain IOException when the phone is offline`() = runTest {
        val error = runCatching { source(online = false).fetchVehicles() }.exceptionOrNull()

        assertTrue(error is IOException)
        assertTrue(error !is SocketTimeoutException)
    }

    @Test
    fun `parses the JSON, leaving absent fields null`() = runTest {
        val vehicle = source().fetchVehicle("v3")!!

        assertEquals("Gen 1", vehicle.model)
        assertNull(vehicle.batteryPercent)
    }

    @Test
    fun `can return an empty list`() = runTest {
        assertTrue(source(emptyListRate = 1.0).fetchVehicles().isEmpty())
    }

    @Test
    fun `stamps an online vehicle with the time of the request`() = runTest {
        assertEquals(now.toString(), source().fetchVehicle("v1")?.lastUpdated)
    }

    @Test
    fun `returns null when the server answers 404`() = runTest {
        assertNull(source().fetchVehicle("missing"))
    }

    @Test
    fun `throws on any other error status`() = runTest {
        val serverError = Interceptor { chain -> jsonResponse(chain.request(), code = 500, body = "{}") }

        val error = runCatching { sourceWith(serverError).fetchVehicle("v1") }.exceptionOrNull()

        assertEquals(500, (error as HttpException).code())
    }
}
