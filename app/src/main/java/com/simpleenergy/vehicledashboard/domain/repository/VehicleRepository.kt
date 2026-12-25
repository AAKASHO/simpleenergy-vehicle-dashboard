package com.simpleenergy.vehicledashboard.domain.repository

import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle

/** Implementations never throw for data failures; they return [DataResult.Error]. */
interface VehicleRepository {
    suspend fun getVehicles(): DataResult<List<Vehicle>>
    suspend fun getVehicle(id: String): DataResult<Vehicle>
}
