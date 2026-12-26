package com.simpleenergy.vehicledashboard.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

/** The REST endpoints of the vehicle server. */
interface VehicleApi {
    @GET("vehicles")
    suspend fun getVehicles(): List<VehicleDto>

    @GET("vehicles/{id}")
    suspend fun getVehicle(@Path("id") id: String): VehicleDto
}

/** A reserved domain that never resolves: [MockVehicleServerInterceptor] answers instead. */
private const val BASE_URL = "https://api.example.invalid/"

fun createVehicleApi(client: OkHttpClient): VehicleApi {
    // New fields added by the server must not break an installed app.
    val json = Json { ignoreUnknownKeys = true }
    return Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(VehicleApi::class.java)
}
