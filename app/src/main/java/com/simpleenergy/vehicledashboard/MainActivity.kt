package com.simpleenergy.vehicledashboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.simpleenergy.vehicledashboard.ui.VehicleNavHost
import com.simpleenergy.vehicledashboard.ui.theme.VehicleDashboardTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VehicleDashboardTheme {
                VehicleNavHost()
            }
        }
    }
}
