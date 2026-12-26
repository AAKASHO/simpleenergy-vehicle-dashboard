package com.simpleenergy.vehicledashboard.data.repository

import com.simpleenergy.vehicledashboard.data.remote.VehicleDto
import com.simpleenergy.vehicledashboard.data.remote.VehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleRepositoryImplTest {

    private val dto = VehicleDto("v1", "Simple One", "Gen 1.5", 76, 160, 0, 10, "online", null)

    /** A server that answers with whatever the test asks for. */
    private class StubRemote(private val answer: () -> List<VehicleDto>) : VehicleRemoteDataSource {
        override suspend fun fetchVehicles() = answer()
        override suspend fun fetchVehicle(id: String) = answer().firstOrNull { it.id == id }
    }

    private fun repositoryReturning(vararg dtos: VehicleDto) =
        VehicleRepositoryImpl(StubRemote { dtos.toList() })

    private fun repositoryThrowing(exception: Exception) =
        VehicleRepositoryImpl(StubRemote { throw exception })

    @Test
    fun `returns vehicles and skips records without an id`() = runTest {
        val result = repositoryReturning(dto, dto.copy(id = null)).getVehicles()

        assertEquals(listOf("v1"), (result as DataResult.Success).data.map { it.id })
    }

    @Test
    fun `keeps only the first record when ids repeat`() = runTest {
        val result = repositoryReturning(dto, dto.copy(name = "Copy")).getVehicles()

        assertEquals(listOf("Simple One"), (result as DataResult.Success).data.map { it.name })
    }

    @Test
    fun `maps a timeout to TIMEOUT`() = runTest {
        val result = repositoryThrowing(SocketTimeoutException()).getVehicles()

        assertEquals(DataResult.Error(DataError.TIMEOUT), result)
    }

    @Test
    fun `maps a connection failure to NO_NETWORK`() = runTest {
        val result = repositoryThrowing(IOException()).getVehicle("v1")

        assertEquals(DataResult.Error(DataError.NO_NETWORK), result)
    }

    @Test
    fun `maps an unexpected exception to UNKNOWN`() = runTest {
        val result = repositoryThrowing(IllegalStateException()).getVehicles()

        assertEquals(DataResult.Error(DataError.UNKNOWN), result)
    }

    @Test
    fun `reports NOT_FOUND for an id the server does not know`() = runTest {
        val result = repositoryReturning(dto).getVehicle("missing")

        assertEquals(DataResult.Error(DataError.NOT_FOUND), result)
    }

    @Test(expected = CancellationException::class)
    fun `lets coroutine cancellation through`() = runTest {
        repositoryThrowing(CancellationException()).getVehicles()
    }
}
