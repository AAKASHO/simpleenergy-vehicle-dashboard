package com.simpleenergy.vehicledashboard.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehicleDetailsUseCase
import com.simpleenergy.vehicledashboard.domain.usecase.RefreshVehicleDetailsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class VehicleDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getVehicleDetails: GetVehicleDetailsUseCase,
    private val refreshVehicleDetails: RefreshVehicleDetailsUseCase,
) : ViewModel() {

    /** How the latest request went. The vehicle itself comes from the cache. */
    private data class Request(val isRunning: Boolean = false, val error: DataError? = null)

    // SavedStateHandle is filled from the navigation arguments and survives process death.
    private val vehicleId: String = checkNotNull(savedStateHandle[ARG_VEHICLE_ID])

    private val request = MutableStateFlow(Request())

    val uiState: StateFlow<VehicleDetailsUiState> =
        combine(getVehicleDetails(vehicleId), request, ::toUiState).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            VehicleDetailsUiState.Loading,
        )

    private var requestJob: Job? = null

    init {
        refresh()
    }

    /** First load, Retry and the Refresh button. */
    fun refresh() {
        if (requestJob?.isActive == true) return
        request.value = Request(isRunning = true)
        requestJob = viewModelScope.launch {
            val result = refreshVehicleDetails(vehicleId)
            request.value = Request(error = (result as? DataResult.Error)?.error)
        }
    }

    private fun toUiState(cached: Vehicle?, request: Request): VehicleDetailsUiState = when {
        cached != null ->
            VehicleDetailsUiState.Success(cached, request.isRunning, request.error)
        request.error == DataError.NOT_FOUND -> VehicleDetailsUiState.Empty
        request.error != null -> VehicleDetailsUiState.Error(request.error)
        else -> VehicleDetailsUiState.Loading
    }

    companion object {
        const val ARG_VEHICLE_ID = "vehicleId"
    }
}
