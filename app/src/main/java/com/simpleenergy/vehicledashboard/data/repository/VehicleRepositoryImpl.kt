package com.simpleenergy.vehicledashboard.data.repository

import com.simpleenergy.vehicledashboard.data.mapper.toDomain
import com.simpleenergy.vehicledashboard.data.remote.VehicleRemoteDataSource
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class VehicleRepositoryImpl @Inject constructor(
    private val remote: VehicleRemoteDataSource,
) : VehicleRepository {

    override suspend fun getVehicles(): DataResult<List<Vehicle>> = safeRequest {
        // The list screen uses the id as its item key, and Compose crashes on a repeated key.
        val vehicles = remote.fetchVehicles().mapNotNull { it.toDomain() }.distinctBy { it.id }
        DataResult.Success(vehicles)
    }

    override suspend fun getVehicle(id: String): DataResult<Vehicle> = safeRequest {
        val dto = remote.fetchVehicle(id)
        val vehicle = dto?.toDomain()
        when {
            dto == null -> DataResult.Error(DataError.NOT_FOUND)
            vehicle == null -> DataResult.Error(DataError.UNKNOWN)
            else -> DataResult.Success(vehicle)
        }
    }

    /** The one place exceptions become [DataResult.Error], so ViewModels never see them. */
    private suspend fun <T> safeRequest(request: suspend () -> DataResult<T>): DataResult<T> =
        try {
            request()
        } catch (e: CancellationException) {
            // Cancellation is how coroutines stop; swallowing it would break that.
            throw e
        } catch (e: SocketTimeoutException) {
            // Must come before IOException, which it extends.
            DataResult.Error(DataError.TIMEOUT)
        } catch (e: IOException) {
            DataResult.Error(DataError.NO_NETWORK)
        } catch (e: Exception) {
            DataResult.Error(DataError.UNKNOWN)
        }
}
