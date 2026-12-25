package com.simpleenergy.vehicledashboard.ui.details

import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.Vehicle

sealed interface VehicleDetailsUiState {
    data object Loading : VehicleDetailsUiState

    /** [refreshError] is set when a refresh failed and [vehicle] is the older data. */
    data class Success(
        val vehicle: Vehicle,
        val isRefreshing: Boolean = false,
        val refreshError: DataError? = null,
    ) : VehicleDetailsUiState

    /** The server has no vehicle with this id. */
    data object Empty : VehicleDetailsUiState
    data class Error(val error: DataError) : VehicleDetailsUiState
}
