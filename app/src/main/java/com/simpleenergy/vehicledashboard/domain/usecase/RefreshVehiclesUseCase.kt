package com.simpleenergy.vehicledashboard.domain.usecase

import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.repository.VehicleRepository
import javax.inject.Inject

class RefreshVehiclesUseCase @Inject constructor(private val repository: VehicleRepository) {
    suspend operator fun invoke(): DataResult<Int> = repository.refreshVehicles()
}
