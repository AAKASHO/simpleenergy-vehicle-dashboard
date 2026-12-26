package com.simpleenergy.vehicledashboard.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.simpleenergy.vehicledashboard.data.local.VehicleDatabase
import com.simpleenergy.vehicledashboard.data.remote.VehicleDto
import com.simpleenergy.vehicledashboard.data.remote.VehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class VehicleRepositoryImplTest {

    private val dto = VehicleDto("v1", "Simple One", "Gen 1.5", 76, 160, 0, 10, "online", "2026-12-24T11:30:00Z")
    private val second = dto.copy(id = "v2", name = "Simple OneS")

    /** A server whose answer, or failure, each test chooses. */
    private class StubRemote : VehicleRemoteDataSource {
        var vehicles = emptyList<VehicleDto>()
        var failure: Exception? = null

        override suspend fun fetchVehicles(): List<VehicleDto> {
            failure?.let { throw it }
            return vehicles
        }

        override suspend fun fetchVehicle(id: String) = fetchVehicles().firstOrNull { it.id == id }
    }

    private val remote = StubRemote()
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        VehicleDatabase::class.java,
    ).build()
    private val repository = VehicleRepositoryImpl(remote, database.vehicleDao())

    @After
    fun closeDatabase() = database.close()

    private suspend fun savedNames() = repository.observeVehicles().first().map { it.name }

    private suspend fun seed(vararg dtos: VehicleDto) {
        remote.vehicles = dtos.toList()
        repository.refreshVehicles()
    }

    @Test
    fun `saves vehicles in server order and skips records without an id`() = runTest {
        remote.vehicles = listOf(second, dto.copy(id = null), dto)

        val result = repository.refreshVehicles()

        assertEquals(DataResult.Success(2), result)
        assertEquals(listOf("Simple OneS", "Simple One"), savedNames())
    }

    @Test
    fun `keeps only the first record when ids repeat`() = runTest {
        seed(dto, dto.copy(name = "Copy"))

        assertEquals(listOf("Simple One"), savedNames())
    }

    @Test
    fun `removes vehicles the server no longer has`() = runTest {
        seed(dto, second)
        seed(second)

        assertEquals(listOf("Simple OneS"), savedNames())
    }

    @Test
    fun `keeps saved vehicles when a refresh fails`() = runTest {
        seed(dto)
        remote.failure = IOException()

        val result = repository.refreshVehicles()

        assertEquals(DataResult.Error(DataError.NO_NETWORK), result)
        assertEquals(listOf("Simple One"), savedNames())
    }

    @Test
    fun `refreshing one vehicle updates it in place`() = runTest {
        seed(dto, second)
        remote.vehicles = listOf(dto.copy(name = "Renamed"), second)

        repository.refreshVehicle("v1")

        assertEquals(listOf("Renamed", "Simple OneS"), savedNames())
    }

    @Test
    fun `forgets a vehicle the server reports as gone`() = runTest {
        seed(dto)
        remote.vehicles = emptyList()

        val result = repository.refreshVehicle("v1")

        assertEquals(DataResult.Error(DataError.NOT_FOUND), result)
        assertNull(repository.observeVehicle("v1").first())
    }

    @Test
    fun `maps a timeout to TIMEOUT`() = runTest {
        remote.failure = SocketTimeoutException()

        assertEquals(DataResult.Error(DataError.TIMEOUT), repository.refreshVehicles())
    }

    @Test
    fun `maps an unexpected exception to UNKNOWN`() = runTest {
        remote.failure = IllegalStateException()

        assertEquals(DataResult.Error(DataError.UNKNOWN), repository.refreshVehicle("v1"))
    }

    @Test(expected = CancellationException::class)
    fun `lets coroutine cancellation through`() = runTest {
        remote.failure = CancellationException()

        repository.refreshVehicles()
    }

    @Test
    fun `keeps saved vehicles when no record in a response is usable`() = runTest {
        seed(dto)
        remote.vehicles = listOf(dto.copy(id = null), dto.copy(id = " "))

        val result = repository.refreshVehicles()

        assertEquals(DataResult.Error(DataError.UNKNOWN), result)
        assertEquals(listOf("Simple One"), savedNames())
    }
}
