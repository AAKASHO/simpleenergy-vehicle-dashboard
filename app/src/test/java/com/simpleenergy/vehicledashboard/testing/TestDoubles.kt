package com.simpleenergy.vehicledashboard.testing

import com.simpleenergy.vehicledashboard.domain.model.ConnectivityStatus
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/** Replaces Dispatchers.Main, which viewModelScope uses and plain JVM tests lack. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    val dispatcher = StandardTestDispatcher()

    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

fun vehicle(id: String = "v1", batteryPercent: Int? = 80) = Vehicle(
    id = id,
    name = "Simple One",
    model = "Gen 1.5",
    batteryPercent = batteryPercent,
    rangeKm = 150,
    speedKmh = 0,
    odometerKm = 1000,
    connectivity = ConnectivityStatus.ONLINE,
    lastUpdated = null,
)

/**
 * [cache] stands for the database and [server] for the backend. A successful refresh
 * copies the server into the cache; a failed one leaves the cache alone.
 */
class FakeVehicleRepository : VehicleRepository {
    val cache = MutableStateFlow<List<Vehicle>>(emptyList())
    var server = listOf(vehicle())
    var error: DataError? = null
    var requestCount = 0
        private set
    var requestedId: String? = null
        private set

    override fun observeVehicles(): Flow<List<Vehicle>> = cache

    override fun observeVehicle(id: String): Flow<Vehicle?> =
        cache.map { vehicles -> vehicles.firstOrNull { it.id == id } }

    override suspend fun refreshVehicles(): DataResult<Int> {
        requestCount++
        delay(100)
        error?.let { return DataResult.Error(it) }
        cache.value = server
        return DataResult.Success(server.size)
    }

    override suspend fun refreshVehicle(id: String): DataResult<Unit> {
        requestCount++
        requestedId = id
        delay(100)
        error?.let { return DataResult.Error(it) }
        cache.value = server
        return DataResult.Success(Unit)
    }
}
