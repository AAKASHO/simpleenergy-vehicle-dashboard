package com.simpleenergy.vehicledashboard.domain.repository

import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

/**
 * Reading and refreshing are separate. The observe functions read the local cache and
 * emit again whenever it changes; the refresh functions fetch from the server into it.
 * Refreshes never throw for data failures; they return [DataResult.Error].
 */
interface VehicleRepository {
    fun observeVehicles(): Flow<List<Vehicle>>
    fun observeVehicle(id: String): Flow<Vehicle?>

    /** On success, returns how many vehicles the server sent. */
    suspend fun refreshVehicles(): DataResult<Int>
    suspend fun refreshVehicle(id: String): DataResult<Unit>
}
