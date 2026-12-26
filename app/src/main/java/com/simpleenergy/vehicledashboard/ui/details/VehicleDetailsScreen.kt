package com.simpleenergy.vehicledashboard.ui.details

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import com.simpleenergy.vehicledashboard.ui.common.formatKilometres
import com.simpleenergy.vehicledashboard.ui.common.formatLastUpdated
import com.simpleenergy.vehicledashboard.ui.common.formatPercent
import com.simpleenergy.vehicledashboard.ui.common.formatSpeed
import com.simpleenergy.vehicledashboard.ui.common.labelRes
import com.simpleenergy.vehicledashboard.ui.common.messageRes

/** Connects the ViewModel to the screen. */
@Composable
fun VehicleDetailsRoute(
    onBack: () -> Unit,
    viewModel: VehicleDetailsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    VehicleDetailsScreen(uiState, onBack, onRefresh = viewModel::refresh)
}

/** Stateless: renders [uiState] and reports events upwards. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailsScreen(
    uiState: VehicleDetailsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.details_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (uiState) {
            VehicleDetailsUiState.Loading -> LoadingView(modifier)
            VehicleDetailsUiState.Empty ->
                MessageView(stringResource(R.string.empty_vehicle), onRefresh, modifier)
            is VehicleDetailsUiState.Error ->
                MessageView(stringResource(uiState.error.messageRes()), onRefresh, modifier)
            is VehicleDetailsUiState.Success -> VehicleDetails(uiState, onRefresh, modifier)
        }
    }
}

@Composable
private fun VehicleDetails(
    state: VehicleDetailsUiState.Success,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        // Scrollable so that nothing is cut off in landscape.
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(state.vehicle.name, style = MaterialTheme.typography.headlineSmall)
        Text(state.vehicle.model, style = MaterialTheme.typography.bodyLarge)
        VehicleReadings(state.vehicle)
        state.refreshError?.let { error ->
            Text(
                text = stringResource(R.string.refresh_failed, stringResource(error.messageRes())),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Button(
            onClick = onRefresh,
            enabled = !state.isRefreshing,
            modifier = Modifier.fillMaxWidth(),
        ) {
            val label = if (state.isRefreshing) R.string.refreshing else R.string.refresh
            Text(stringResource(label))
        }
    }
}

@Composable
private fun VehicleReadings(vehicle: Vehicle) {
    ReadingRow(R.string.battery, formatPercent(vehicle.batteryPercent))
    ReadingRow(R.string.range, formatKilometres(vehicle.rangeKm))
    ReadingRow(R.string.speed, formatSpeed(vehicle.speedKmh))
    ReadingRow(R.string.odometer, formatKilometres(vehicle.odometerKm))
    ReadingRow(R.string.connectivity, stringResource(vehicle.connectivity.labelRes()))
    ReadingRow(R.string.last_updated, formatLastUpdated(vehicle.lastUpdated))
}

@Composable
private fun ReadingRow(@StringRes label: Int, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}
