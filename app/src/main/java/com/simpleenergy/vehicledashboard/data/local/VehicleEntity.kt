package com.simpleenergy.vehicledashboard.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.simpleenergy.vehicledashboard.domain.model.ConnectivityStatus
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import java.time.Instant

/** One cached vehicle. It holds already-cleaned values, so reading it needs no validation. */
@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String,
    /** Keeps the server's list order; a table has no order of its own. */
    val position: Int,
    val name: String,
    val model: String,
    val batteryPercent: Int?,
    val rangeKm: Int?,
    val speedKmh: Int?,
    val odometerKm: Int?,
    val connectivity: ConnectivityStatus,
    val lastUpdatedMillis: Long?,
)

fun Vehicle.toEntity(position: Int) = VehicleEntity(
    id = id,
    position = position,
    name = name,
    model = model,
    batteryPercent = batteryPercent,
    rangeKm = rangeKm,
    speedKmh = speedKmh,
    odometerKm = odometerKm,
    connectivity = connectivity,
    lastUpdatedMillis = lastUpdated?.toEpochMilli(),
)

fun VehicleEntity.toDomain() = Vehicle(
    id = id,
    name = name,
    model = model,
    batteryPercent = batteryPercent,
    rangeKm = rangeKm,
    speedKmh = speedKmh,
    odometerKm = odometerKm,
    connectivity = connectivity,
    lastUpdated = lastUpdatedMillis?.let(Instant::ofEpochMilli),
)
