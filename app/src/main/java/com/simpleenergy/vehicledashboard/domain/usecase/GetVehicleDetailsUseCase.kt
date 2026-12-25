package com.simpleenergy.vehicledashboard.domain.usecase

import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import javax.inject.Inject

class GetVehicleDetailsUseCase @Inject constructor(private val repository: VehicleRepository) {
    suspend operator fun invoke(id: String): DataResult<Vehicle> = repository.getVehicle(id)
}
