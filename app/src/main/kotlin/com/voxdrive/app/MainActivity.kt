package com.voxdrive.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.voxdrive.app.ui.DashboardScreen
import com.voxdrive.app.ui.DiagnosticScreen
import com.voxdrive.app.ui.SettingsScreen
import com.voxdrive.core.designsystem.VoxTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoxTheme {
                VoxApp()
            }
        }
    }
}

private data class VoxDestination(val route: String, val label: String, val icon: @Composable () -> Unit)

@Composable
fun VoxApp() {
    val navController = rememberNavController()
    val destinations = listOf(
        VoxDestination("dashboard", "Accueil") { Icon(Icons.Filled.Home, contentDescription = null) },
        VoxDestination("diagnostic", "Diagnostic") { Icon(Icons.Filled.Shield, contentDescription = null) },
        VoxDestination("settings", "Réglages") { Icon(Icons.Filled.Settings, contentDescription = null) },
    )
    Scaffold(
        bottomBar = {
            NavigationBar {
                val backStack by navController.currentBackStackEntryAsState()
                val current = backStack?.destination?.route
                destinations.forEach { dest ->
                    NavigationBarItem(
                        selected = current == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo("dashboard") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = dest.icon,
                        label = { Text(dest.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding),
        ) {
            composable("dashboard") { DashboardScreen() }
            composable("diagnostic") { DiagnosticScreen() }
            composable("settings") { SettingsScreen() }
        }
    }
}
