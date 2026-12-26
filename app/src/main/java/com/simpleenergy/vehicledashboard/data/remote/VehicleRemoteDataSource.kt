package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException

/** What the repository needs from the server, without any HTTP types. */
interface VehicleRemoteDataSource {
    /** @throws IOException when the request fails. */
    suspend fun fetchVehicles(): List<VehicleDto>

    /** Returns null when no vehicle has this id. @throws IOException when the request fails. */
    suspend fun fetchVehicle(id: String): VehicleDto?
}
