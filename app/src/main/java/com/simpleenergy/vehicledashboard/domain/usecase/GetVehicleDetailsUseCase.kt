package com.simpleenergy.vehicledashboard.domain.usecase

import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetVehicleDetailsUseCase @Inject constructor(private val repository: VehicleRepository) {
    operator fun invoke(id: String): Flow<Vehicle?> = repository.observeVehicle(id)
}
