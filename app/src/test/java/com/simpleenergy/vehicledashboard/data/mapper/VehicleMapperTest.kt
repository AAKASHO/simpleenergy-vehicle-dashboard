package com.simpleenergy.vehicledashboard.data.mapper

import com.simpleenergy.vehicledashboard.data.remote.VehicleDto
import com.simpleenergy.vehicledashboard.domain.model.ConnectivityStatus
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleMapperTest {

    private val validDto = VehicleDto(
        id = "v1",
        name = "Simple One",
        model = "Gen 1.5",
        batteryPercent = 76,
        rangeKm = 160,
        speedKmh = 32,
        odometerKm = 1240,
        status = "online",
        lastUpdated = "2026-12-24T11:30:00Z",
    )

    @Test
    fun `maps every field of a valid response`() {
        val expected = Vehicle(
            id = "v1",
            name = "Simple One",
            model = "Gen 1.5",
            batteryPercent = 76,
            rangeKm = 160,
            speedKmh = 32,
            odometerKm = 1240,
            connectivity = ConnectivityStatus.ONLINE,
            lastUpdated = Instant.parse("2026-12-24T11:30:00Z"),
        )

        assertEquals(expected, validDto.toDomain())
    }

    @Test
    fun `drops a vehicle that has no usable id`() {
        assertNull(validDto.copy(id = null).toDomain())
        assertNull(validDto.copy(id = "  ").toDomain())
    }

    @Test
    fun `uses placeholders for a missing name and model`() {
        val vehicle = validDto.copy(name = null, model = " ").toDomain()!!

        assertEquals("Unknown vehicle", vehicle.name)
        assertEquals("Unknown model", vehicle.model)
    }

    @Test
    fun `keeps missing readings as null`() {
        val vehicle = validDto.copy(
            batteryPercent = null,
            rangeKm = null,
            speedKmh = null,
            odometerKm = null,
            lastUpdated = null,
        ).toDomain()!!

        assertNull(vehicle.batteryPercent)
        assertNull(vehicle.rangeKm)
        assertNull(vehicle.speedKmh)
        assertNull(vehicle.odometerKm)
        assertNull(vehicle.lastUpdated)
    }

    @Test
    fun `rejects impossible numbers`() {
        val vehicle = validDto.copy(
            batteryPercent = 140,
            rangeKm = -5,
            speedKmh = -12,
            odometerKm = -1,
        ).toDomain()!!

        assertNull(vehicle.batteryPercent)
        assertNull(vehicle.rangeKm)
        assertNull(vehicle.speedKmh)
        assertNull(vehicle.odometerKm)
    }

    @Test
    fun `accepts the battery boundaries`() {
        assertEquals(0, validDto.copy(batteryPercent = 0).toDomain()!!.batteryPercent)
        assertEquals(100, validDto.copy(batteryPercent = 100).toDomain()!!.batteryPercent)
        assertNull(validDto.copy(batteryPercent = -1).toDomain()!!.batteryPercent)
    }

    @Test
    fun `reads status ignoring case and treats anything else as unknown`() {
        fun statusOf(raw: String?) = validDto.copy(status = raw).toDomain()!!.connectivity

        assertEquals(ConnectivityStatus.OFFLINE, statusOf("OFFLINE"))
        assertEquals(ConnectivityStatus.UNKNOWN, statusOf("sleeping"))
        assertEquals(ConnectivityStatus.UNKNOWN, statusOf(null))
    }

    @Test
    fun `ignores an unreadable timestamp`() {
        assertNull(validDto.copy(lastUpdated = "yesterday").toDomain()!!.lastUpdated)
    }
}
