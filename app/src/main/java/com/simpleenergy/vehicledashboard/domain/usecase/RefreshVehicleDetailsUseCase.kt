package com.simpleenergy.vehicledashboard.domain.usecase

import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import javax.inject.Inject

class RefreshVehicleDetailsUseCase @Inject constructor(private val repository: VehicleRepository) {
    suspend operator fun invoke(id: String): DataResult<Unit> = repository.refreshVehicle(id)
}
