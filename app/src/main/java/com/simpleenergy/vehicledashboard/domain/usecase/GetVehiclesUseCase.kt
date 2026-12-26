package com.simpleenergy.vehicledashboard.domain.usecase

import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import javax.inject.Inject

class GetVehiclesUseCase @Inject constructor(private val repository: VehicleRepository) {
    suspend operator fun invoke(): DataResult<List<Vehicle>> = repository.getVehicles()
}
