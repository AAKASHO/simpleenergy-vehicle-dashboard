package com.simpleenergy.vehicledashboard.ui.list

import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.Vehicle

sealed interface VehicleListUiState {
    data object Loading : VehicleListUiState

    /** [refreshError] is set when a refresh failed and [vehicles] is the saved data. */
    data class Success(
        val vehicles: List<Vehicle>,
        val isRefreshing: Boolean = false,
        val refreshError: DataError? = null,
    ) : VehicleListUiState

    data object Empty : VehicleListUiState
    data class Error(val error: DataError) : VehicleListUiState
}
