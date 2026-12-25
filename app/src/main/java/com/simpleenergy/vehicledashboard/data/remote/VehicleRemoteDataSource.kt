package com.simpleenergy.vehicledashboard.data.remote

import java.io.IOException

/** The "server". A Retrofit-backed implementation could replace the fake one. */
interface VehicleRemoteDataSource {
    /** @throws IOException when the request fails. */
    suspend fun fetchVehicles(): List<VehicleDto>

    /** Returns null when no vehicle has this id. @throws IOException when the request fails. */
    suspend fun fetchVehicle(id: String): VehicleDto?
}
