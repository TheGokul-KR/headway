package com.smartwheelchair.control.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.smartwheelchair.control.dashboard.DashboardViewModel
import com.smartwheelchair.control.ui.screens.DashboardScreen
import com.smartwheelchair.control.ui.screens.DeviceCheckScreen
import com.smartwheelchair.control.ui.screens.PiSetupScreen
import com.smartwheelchair.control.ui.screens.SplashScreen

private const val SPLASH = "splash"
private const val DEVICE_CHECK = "device_check"
private const val DASHBOARD = "dashboard"
private const val PI_SETUP = "pi_setup"

@Composable
fun AppNavGraph(model: DashboardViewModel = viewModel()) {
    val navigation = rememberNavController()
    NavHost(navController = navigation, startDestination = SPLASH) {
        composable(SPLASH) {
            SplashScreen {
                navigation.navigate(DEVICE_CHECK) { popUpTo(SPLASH) { inclusive = true } }
            }
        }
        composable(DEVICE_CHECK) {
            DeviceCheckScreen(model) {
                navigation.navigate(DASHBOARD) { launchSingleTop = true }
            }
        }
        composable(DASHBOARD) {
            DashboardScreen(model, onSetup = { navigation.navigate(PI_SETUP) })
        }
        composable(PI_SETUP) {
            PiSetupScreen(model, onBack = { navigation.popBackStack() })
        }
    }
}
