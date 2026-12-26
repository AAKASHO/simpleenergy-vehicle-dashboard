package com.simpleenergy.vehicledashboard.ui.details

import androidx.lifecycle.SavedStateHandle
import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehicleDetailsUseCase
import com.simpleenergy.vehicledashboard.domain.usecase.RefreshVehicleDetailsUseCase
import com.simpleenergy.vehicledashboard.testing.FakeVehicleRepository
import com.simpleenergy.vehicledashboard.testing.MainDispatcherRule
import com.simpleenergy.vehicledashboard.testing.vehicle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleDetailsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    private fun TestScope.createViewModel(): VehicleDetailsViewModel {
        val viewModel = VehicleDetailsViewModel(
            SavedStateHandle(mapOf(VehicleDetailsViewModel.ARG_VEHICLE_ID to "v1")),
            GetVehicleDetailsUseCase(repository),
            RefreshVehicleDetailsUseCase(repository),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `loads the vehicle named in the navigation argument`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals("v1", repository.requestedId)
        assertEquals(VehicleDetailsUiState.Success(vehicle()), viewModel.uiState.value)
    }

    @Test
    fun `shows an error when there is nothing saved and the load fails`() = runTest(mainDispatcher.dispatcher) {
        repository.error = DataError.TIMEOUT

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(VehicleDetailsUiState.Error(DataError.TIMEOUT), viewModel.uiState.value)
    }

    @Test
    fun `shows empty when the vehicle does not exist`() = runTest(mainDispatcher.dispatcher) {
        repository.error = DataError.NOT_FOUND

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(VehicleDetailsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `shows saved data at once, then the fresh data`() = runTest(mainDispatcher.dispatcher) {
        repository.cache.value = listOf(vehicle(batteryPercent = 40))

        val viewModel = createViewModel()
        runCurrent()
        assertEquals(
            VehicleDetailsUiState.Success(vehicle(batteryPercent = 40), isRefreshing = true),
            viewModel.uiState.value,
        )
        advanceUntilIdle()

        assertEquals(VehicleDetailsUiState.Success(vehicle()), viewModel.uiState.value)
    }

    @Test
    fun `keeps old data and reports the error when a refresh fails`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repository.error = DataError.NO_NETWORK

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
