package com.simpleenergy.vehicledashboard.ui.list

import com.simpleenergy.vehicledashboard.domain.model.DataError
import com.simpleenergy.vehicledashboard.domain.model.DataResult
import com.simpleenergy.vehicledashboard.domain.usecase.GetVehiclesUseCase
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
class VehicleListViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeVehicleRepository()

    private fun createViewModel() = VehicleListViewModel(GetVehiclesUseCase(repository))

    @Test
    fun `shows loading and then the vehicles`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()
        assertEquals(VehicleListUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        assertEquals(VehicleListUiState.Success(listOf(vehicle())), viewModel.uiState.value)
    }

    @Test
    fun `shows empty when there are no vehicles`() = runTest(mainDispatcher.dispatcher) {
        repository.vehicles = DataResult.Success(emptyList())

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(VehicleListUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `shows the error and recovers on retry`() = runTest(mainDispatcher.dispatcher) {
        repository.failEverything(DataError.NO_NETWORK)
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(VehicleListUiState.Error(DataError.NO_NETWORK), viewModel.uiState.value)

        repository.vehicles = DataResult.Success(listOf(vehicle()))
        viewModel.load()
        assertEquals(VehicleListUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        assertEquals(VehicleListUiState.Success(listOf(vehicle())), viewModel.uiState.value)
    }

    @Test
    fun `does not start a second request while one is running`() = runTest(mainDispatcher.dispatcher) {
        val viewModel = createViewModel()

        viewModel.load()
        advanceUntilIdle()

        assertEquals(1, repository.requestCount)
    }
}
