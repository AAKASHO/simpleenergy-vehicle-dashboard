package com.simpleenergy.vehicledashboard.data.repository

import com.simpleenergy.vehicledashboard.data.local.VehicleDao
import com.simpleenergy.vehicledashboard.data.local.toDomain
import com.simpleenergy.vehicledashboard.data.local.toEntity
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The database is the single source of truth: screens only ever read from it, and the
 * server's answers are written into it. So saved data shows at once and survives a restart,
 * and a failed refresh leaves it untouched.
 */
class VehicleRepositoryImpl @Inject constructor(
    private val remote: VehicleRemoteDataSource,
    private val dao: VehicleDao,
) : VehicleRepository {

    override fun observeVehicles(): Flow<List<Vehicle>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeVehicle(id: String): Flow<Vehicle?> =
        dao.observeById(id).map { it?.toDomain() }

    override suspend fun refreshVehicles(): DataResult<Int> = safeRequest {
        // The list screen uses the id as its item key, and Compose crashes on a repeated key.
        val records = remote.fetchVehicles()
        val vehicles = records.mapNotNull { it.toDomain() }.distinctBy { it.id }
        // Records but none usable means a broken response, not "no vehicles": keep the cache.
        if (records.isNotEmpty() && vehicles.isEmpty()) {
            DataResult.Error(DataError.UNKNOWN)
        } else {
            dao.replaceAll(vehicles.mapIndexed { position, vehicle -> vehicle.toEntity(position) })
            DataResult.Success(vehicles.size)
        }
    }

    override suspend fun refreshVehicle(id: String): DataResult<Unit> = safeRequest {
        val dto = remote.fetchVehicle(id)
        val vehicle = dto?.toDomain()
        when {
            dto == null -> {
                dao.delete(id)
                DataResult.Error(DataError.NOT_FOUND)
            }
            vehicle == null -> DataResult.Error(DataError.UNKNOWN)
            else -> {
                dao.upsert(vehicle.toEntity(position = dao.positionOf(id) ?: Int.MAX_VALUE))
                DataResult.Success(Unit)
            }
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
