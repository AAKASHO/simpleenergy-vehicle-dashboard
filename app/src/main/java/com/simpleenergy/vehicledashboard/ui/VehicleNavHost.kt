package com.simpleenergy.vehicledashboard.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.simpleenergy.vehicledashboard.ui.details.VehicleDetailsRoute
import com.simpleenergy.vehicledashboard.ui.details.VehicleDetailsViewModel.Companion.ARG_VEHICLE_ID
import com.simpleenergy.vehicledashboard.ui.list.VehicleListRoute

private const val LIST_ROUTE = "vehicles"
private const val DETAILS_ROUTE = "vehicle"

@Composable
fun VehicleNavHost() {
    val navController = rememberNavController()
    NavHost(navController, startDestination = LIST_ROUTE) {
        composable(LIST_ROUTE) {
            VehicleListRoute(
                onVehicleClick = { id ->
                    // singleTop stops a double tap from opening the screen twice.
                    navController.navigate("$DETAILS_ROUTE/${Uri.encode(id)}") {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable("$DETAILS_ROUTE/{$ARG_VEHICLE_ID}") {
            // dropUnlessResumed stops a double tap on Back from popping the list too.
            VehicleDetailsRoute(onBack = dropUnlessResumed { navController.popBackStack() })
        }
    }
}
