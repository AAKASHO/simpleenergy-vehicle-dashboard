package com.simpleenergy.vehicledashboard.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.simpleenergy.vehicledashboard.R
import com.simpleenergy.vehicledashboard.domain.model.Vehicle
import com.simpleenergy.vehicledashboard.ui.common.LoadingView
import com.simpleenergy.vehicledashboard.ui.common.MessageView
import com.simpleenergy.vehicledashboard.ui.common.RefreshFailedMessage
import com.simpleenergy.vehicledashboard.ui.common.formatKilometres
import com.simpleenergy.vehicledashboard.ui.common.formatPercent
import com.simpleenergy.vehicledashboard.ui.common.labelRes
import com.simpleenergy.vehicledashboard.ui.common.messageRes

/** Connects the ViewModel to the screen. */
@Composable
fun VehicleListRoute(
    onVehicleClick: (String) -> Unit,
    viewModel: VehicleListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    VehicleListScreen(uiState, onVehicleClick, onRefresh = viewModel::refresh)
}

/** Stateless: renders [uiState] and reports events upwards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleListScreen(
    uiState: VehicleListUiState,
    onVehicleClick: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.vehicles_title)) },
                actions = {
                    if (uiState is VehicleListUiState.Success) {
                        RefreshAction(uiState.isRefreshing, onRefresh)
                    }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (uiState) {
            VehicleListUiState.Loading -> LoadingView(modifier)
            VehicleListUiState.Empty ->
                MessageView(stringResource(R.string.empty_vehicles), onRefresh, modifier)
            is VehicleListUiState.Error ->
                MessageView(stringResource(uiState.error.messageRes()), onRefresh, modifier)
            is VehicleListUiState.Success ->
                Column(modifier) {
                    uiState.refreshError?.let { RefreshFailedMessage(it, Modifier.padding(16.dp, 8.dp)) }
                    VehicleList(uiState.vehicles, onVehicleClick)
                }
        }
    }
}

@Composable
private fun RefreshAction(isRefreshing: Boolean, onRefresh: () -> Unit) {
    TextButton(onClick = onRefresh, enabled = !isRefreshing) {
        val label = if (isRefreshing) R.string.refreshing else R.string.refresh
        Text(stringResource(label))
    }
}

@Composable
private fun VehicleList(
    vehicles: List<Vehicle>,
    onVehicleClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(vehicles, key = { it.id }) { vehicle ->
            VehicleCard(vehicle, onClick = { onVehicleClick(vehicle.id) })
        }
    }
}

@Composable
private fun VehicleCard(vehicle: Vehicle, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(vehicle.name, style = MaterialTheme.typography.titleMedium)
            Text(vehicle.model, style = MaterialTheme.typography.bodyMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(stringResource(R.string.list_battery, formatPercent(vehicle.batteryPercent)))
                Text(stringResource(R.string.list_range, formatKilometres(vehicle.rangeKm)))
                Text(stringResource(vehicle.connectivity.labelRes()))
            }
        }
    }
}
