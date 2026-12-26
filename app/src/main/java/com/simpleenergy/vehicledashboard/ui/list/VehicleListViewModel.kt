package com.simpleenergy.vehicledashboard.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehiclesUseCase
import com.simpleenergy.vehicledashboard.domain.usecase.RefreshVehiclesUseCase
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
class VehicleListViewModel @Inject constructor(
    getVehicles: GetVehiclesUseCase,
    private val refreshVehicles: RefreshVehiclesUseCase,
) : ViewModel() {

    /** How the latest request went. The vehicles themselves come from the cache. */
    private data class Request(
        val isRunning: Boolean = false,
        val error: DataError? = null,
        val serverCount: Int? = null,
    )

    private val request = MutableStateFlow(Request())

    // The database is only watched while the screen is visible. The 5 second grace
    // period keeps it running through a rotation.
    val uiState: StateFlow<VehicleListUiState> =
        combine(getVehicles(), request, ::toUiState).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            VehicleListUiState.Loading,
        )

    private var requestJob: Job? = null

    // Tells "the vehicles were removed" apart from "they have not been read yet".
    private var hasShownVehicles = false

    // Refreshing in init, not from the screen, means a rotation does not fetch again.
    init {
        refresh()
    }

    /** First load, Retry and the Refresh button. */
    fun refresh() {
        if (requestJob?.isActive == true) return
        hasShownVehicles = false
        request.value = Request(isRunning = true)
        requestJob = viewModelScope.launch {
            request.value = when (val result = refreshVehicles()) {
                is DataResult.Success -> Request(serverCount = result.data)
                is DataResult.Error -> Request(error = result.error)
            }
        }
    }

    private fun toUiState(cached: List<Vehicle>, request: Request): VehicleListUiState = when {
        cached.isNotEmpty() -> {
            hasShownVehicles = true
            VehicleListUiState.Success(cached, request.isRunning, request.error)
        }
        request.error != null -> VehicleListUiState.Error(request.error)
        request.serverCount == 0 -> VehicleListUiState.Empty
        // The last one was deleted, for example by the details screen.
        hasShownVehicles && !request.isRunning -> VehicleListUiState.Empty
        // Still fetching, or the saved rows have not been emitted yet.
        else -> VehicleListUiState.Loading
    }
}
