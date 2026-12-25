package com.simpleenergy.vehicledashboard.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehicleDetailsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class VehicleDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getVehicleDetails: GetVehicleDetailsUseCase,
) : ViewModel() {

    // SavedStateHandle is filled from the navigation arguments and survives process death.
    private val vehicleId: String = checkNotNull(savedStateHandle[ARG_VEHICLE_ID])

    private val _uiState = MutableStateFlow<VehicleDetailsUiState>(VehicleDetailsUiState.Loading)
    val uiState: StateFlow<VehicleDetailsUiState> = _uiState.asStateFlow()

    private var requestJob: Job? = null

    init {
        refresh()
    }

    /** First load, Retry and the Refresh button. */
    fun refresh() {
        if (requestJob?.isActive == true) return
        val shown = _uiState.value as? VehicleDetailsUiState.Success
        // Only show the full-screen spinner when there is nothing to keep on screen.
        _uiState.value = shown?.copy(isRefreshing = true, refreshError = null)
            ?: VehicleDetailsUiState.Loading
        requestJob = viewModelScope.launch {
            _uiState.value = when (val result = getVehicleDetails(vehicleId)) {
                is DataResult.Success -> VehicleDetailsUiState.Success(result.data)
                is DataResult.Error -> stateAfterFailure(result.error, shown?.vehicle)
            }
        }
    }

    private fun stateAfterFailure(error: DataError, previous: Vehicle?): VehicleDetailsUiState =
        when {
            previous != null -> VehicleDetailsUiState.Success(previous, refreshError = error)
            error == DataError.NOT_FOUND -> VehicleDetailsUiState.Empty
            else -> VehicleDetailsUiState.Error(error)
        }

    companion object {
        const val ARG_VEHICLE_ID = "vehicleId"
    }
}
