package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakeVehicleRemoteDataSourceTest {

    private val now = Instant.parse("2026-12-24T11:30:00Z")

    private fun source(failureRate: Double = 0.0, emptyListRate: Double = 0.0, online: Boolean = true) =
        FakeVehicleRemoteDataSource(
            config = FakeApiConfig(delayMillis = 800, failureRate = failureRate, emptyListRate = emptyListRate),
            random = Random(seed = 1),
            clock = Clock.fixed(now, ZoneOffset.UTC),
            isOnline = { online },
        )

    @Test
    fun `returns vehicles after the configured delay`() = runTest {
        val vehicles = source().fetchVehicles()

        assertTrue(vehicles.isNotEmpty())
        assertEquals(800, testScheduler.currentTime)
    }

    @Test(expected = IOException::class)
    fun `throws when a request is set to fail`() = runTest {
        source(failureRate = 1.0).fetchVehicles()
    }

    @Test(expected = IOException::class)
    fun `fails when the phone is offline`() = runTest {
        source(online = false).fetchVehicles()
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
    fun `returns null for an unknown id`() = runTest {
        assertNull(source().fetchVehicle("missing"))
    }
}
