package com.simpleenergy.vehicledashboard.data.remote

import java.net.HttpURLConnection.HTTP_NOT_FOUND
import javax.inject.Inject
import retrofit2.HttpException

class RetrofitVehicleRemoteDataSource @Inject constructor(
    private val api: VehicleApi,
) : VehicleRemoteDataSource {

    override suspend fun fetchVehicles(): List<VehicleDto> = api.getVehicles()

    override suspend fun fetchVehicle(id: String): VehicleDto? =
        try {
            api.getVehicle(id)
        } catch (e: HttpException) {
            // 404 is an answer ("no such vehicle"); every other status is a failure.
            if (e.code() != HTTP_NOT_FOUND) throw e
            null
        }
}
