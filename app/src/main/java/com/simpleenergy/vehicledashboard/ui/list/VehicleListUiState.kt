package com.simpleenergy.vehicledashboard.ui.list

import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.Vehicle

sealed interface VehicleListUiState {
    data object Loading : VehicleListUiState
    data class Success(val vehicles: List<Vehicle>) : VehicleListUiState
    data object Empty : VehicleListUiState
    data class Error(val error: DataError) : VehicleListUiState
}
