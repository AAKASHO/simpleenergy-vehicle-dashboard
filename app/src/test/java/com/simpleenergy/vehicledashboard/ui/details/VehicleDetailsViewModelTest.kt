package com.simpleenergy.vehicledashboard.ui.details

import androidx.lifecycle.SavedStateHandle
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehicleDetailsUseCase
import com.simpleenergy.vehicledashboard.testing.FakeVehicleRepository
import com.simpleenergy.vehicledashboard.testing.MainDispatcherRule
import com.simpleenergy.vehicledashboard.testing.vehicle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleDetailsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    private fun createViewModel() = VehicleDetailsViewModel(
        SavedStateHandle(mapOf(VehicleDetailsViewModel.ARG_VEHICLE_ID to "v7")),
        GetVehicleDetailsUseCase(repository),
    )

    @Test
    fun `loads the vehicle named in the navigation argument`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("v7", repository.requestedId)
        assertEquals(VehicleDetailsUiState.Success(vehicle()), viewModel.uiState.value)
    }

    @Test
    fun `shows an error when the first load fails`() = runTest(mainDispatcher.dispatcher) {
        repository.failEverything(DataError.TIMEOUT)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(VehicleDetailsUiState.Error(DataError.TIMEOUT), viewModel.uiState.value)
    }

    @Test
    fun `shows empty when the vehicle does not exist`() = runTest(mainDispatcher.dispatcher) {
        repository.failEverything(DataError.NOT_FOUND)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(VehicleDetailsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `keeps old data on screen while refreshing and replaces it on success`() =
        runTest(mainDispatcher.dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()
            repository.details = DataResult.Success(vehicle(batteryPercent = 55))

            viewModel.refresh()
            assertEquals(
                VehicleDetailsUiState.Success(vehicle(), isRefreshing = true),
                viewModel.uiState.value,
            )
            advanceUntilIdle()

            assertEquals(
                VehicleDetailsUiState.Success(vehicle(batteryPercent = 55)),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `keeps old data and reports the error when a refresh fails`() =
        runTest(mainDispatcher.dispatcher) {
            val viewModel = createViewModel()
            advanceUntilIdle()
            repository.failEverything(DataError.NO_NETWORK)

            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(
                VehicleDetailsUiState.Success(vehicle(), refreshError = DataError.NO_NETWORK),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `ignores a refresh while a request is running`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, repository.requestCount)
    }
}
