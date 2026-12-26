package com.simpleenergy.vehicledashboard.ui.list

import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehiclesUseCase
import com.simpleenergy.vehicledashboard.domain.usecase.RefreshVehiclesUseCase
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
class VehicleListViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    /** uiState only runs while something collects it, as the screen does. */
    private fun TestScope.createViewModel(): VehicleListViewModel {
        val viewModel = VehicleListViewModel(
            GetVehiclesUseCase(repository),
            RefreshVehiclesUseCase(repository),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun `shows loading and then the vehicles`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()
        assertEquals(VehicleListUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        assertEquals(VehicleListUiState.Success(listOf(vehicle())), viewModel.uiState.value)
    }

    @Test
    fun `shows saved vehicles while the refresh is still running`() = runTest(mainDispatcher.dispatcher) {
        repository.cache.value = listOf(vehicle(batteryPercent = 40))

        val viewModel = createViewModel()
        runCurrent()

        assertEquals(
            VehicleListUiState.Success(listOf(vehicle(batteryPercent = 40)), isRefreshing = true),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `keeps saved vehicles and reports a failed refresh`() = runTest(mainDispatcher.dispatcher) {
        repository.cache.value = listOf(vehicle())
        repository.error = DataError.NO_NETWORK

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(
            VehicleListUiState.Success(listOf(vehicle()), refreshError = DataError.NO_NETWORK),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `shows empty when the server has no vehicles`() = runTest(mainDispatcher.dispatcher) {
        repository.server = emptyList()

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(VehicleListUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `shows the error and recovers on retry`() = runTest(mainDispatcher.dispatcher) {
        repository.error = DataError.NO_NETWORK
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(VehicleListUiState.Error(DataError.NO_NETWORK), viewModel.uiState.value)

        repository.error = null
        viewModel.refresh()
        runCurrent()
        assertEquals(VehicleListUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(VehicleListUiState.Success(listOf(vehicle())), viewModel.uiState.value)
    }

    @Test
    fun `does not start a second request while one is running`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, repository.requestCount)
    }

    @Test
    fun `shows empty when the last saved vehicle is removed`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // What the details screen does when the server no longer has the vehicle.
        repository.cache.value = emptyList()
        advanceUntilIdle()

        assertEquals(VehicleListUiState.Empty, viewModel.uiState.value)
    }
}
