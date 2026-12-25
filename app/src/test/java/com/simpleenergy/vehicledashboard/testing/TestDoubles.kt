package com.simpleenergy.vehicledashboard.testing

import com.simpleenergy.vehicledashboard.domain.model.ConnectivityStatus
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/** Answers with whatever the test last assigned. */
class FakeVehicleRepository : VehicleRepository {
    var vehicles: DataResult<List<Vehicle>> = DataResult.Success(listOf(vehicle()))
    var details: DataResult<Vehicle> = DataResult.Success(vehicle())
    var requestCount = 0
        private set
    var requestedId: String? = null
        private set

    override suspend fun getVehicles(): DataResult<List<Vehicle>> {
        requestCount++
        return vehicles
    }

    override suspend fun getVehicle(id: String): DataResult<Vehicle> {
        requestCount++
        requestedId = id
        return details
    }

    fun failEverything(error: DataError) {
        vehicles = DataResult.Error(error)
        details = DataResult.Error(error)
    }
}
