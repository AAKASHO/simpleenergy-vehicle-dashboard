package com.simpleenergy.vehicledashboard.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehiclesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class VehicleListViewModel @Inject constructor(
    private val getVehicles: GetVehiclesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<VehicleListUiState>(VehicleListUiState.Loading)
    val uiState: StateFlow<VehicleListUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    // Loading in init, not from the screen, means a rotation does not reload:
    // the ViewModel outlives the Activity.
    init {
        load()
    }

    /** First load and Retry. */
    fun load() {
        if (loadJob?.isActive == true) return
        _uiState.value = VehicleListUiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = getVehicles().toUiState()
        }
    }

    private fun DataResult<List<Vehicle>>.toUiState(): VehicleListUiState = when (this) {
        is DataResult.Error -> VehicleListUiState.Error(error)
        is DataResult.Success ->
            if (data.isEmpty()) VehicleListUiState.Empty else VehicleListUiState.Success(data)
    }
}
