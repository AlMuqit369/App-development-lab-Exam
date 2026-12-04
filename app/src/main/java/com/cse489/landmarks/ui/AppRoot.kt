package com.cse489.landmarks.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.ui.common.rememberLocationPermissionGate
import com.cse489.landmarks.ui.landmarks.LandmarksScreen
import com.cse489.landmarks.ui.map.MapScreen
import kotlinx.coroutines.launch

enum class Tab(val route: String, val label: String, val icon: ImageVector) {
    MAP("map", "Map", Icons.Filled.Place),
    LANDMARKS("landmarks", "Landmarks", Icons.AutoMirrored.Filled.List),
    ACTIVITY("activity", "Activity", Icons.Filled.DateRange),
    ADD("add", "Add/View", Icons.Filled.Add),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentTab = Tab.entries.firstOrNull { it.route == backStack?.destination?.route } ?: Tab.MAP

    val isRefreshing by vm.isRefreshing.collectAsStateWithLifecycle()
    val isOffline by vm.isOffline.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var errorDialog by remember { mutableStateOf<UiEvent.Error?>(null) }

    // Success/info -> Snackbar, errors -> dialog (Requirement 9).
    LaunchedEffect(vm) {
        vm.uiEvents.collect { event ->
            when (event) {
                is UiEvent.Message -> launch {
                    val result = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = event.actionLabel,
                        withDismissAction = event.actionLabel == null,
                        duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short,
                    )
                    if (result == SnackbarResult.ActionPerformed) event.onAction?.invoke()
                }
                is UiEvent.Error -> errorDialog = event
            }
        }
    }

    // Visiting needs GPS, so ask for location permission first.
    val requireLocation = rememberLocationPermissionGate(
        onDenied = {
            vm.showError("Location permission needed", "Allow location access so the app can send your position for the visit.")
        }
    )
    val onVisit: (LandmarkEntity) -> Unit = { landmark -> requireLocation { vm.visit(landmark) } }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(currentTab.label) },
                    actions = {
                        if (isOffline) {
                            AssistChip(onClick = { vm.refresh(userInitiated = true) }, label = { Text("Offline") })
                        }
                        IconButton(onClick = { vm.refresh(userInitiated = true) }, enabled = !isRefreshing) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh landmarks")
                        }
                    },
                )
                if (isRefreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = tab == currentTab,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.MAP.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(Tab.MAP.route) { MapScreen(vm, onVisit) }
            composable(Tab.LANDMARKS.route) { LandmarksScreen(vm, onVisit) }
            composable(Tab.ACTIVITY.route) { Placeholder("Activity") }
            composable(Tab.ADD.route) { Placeholder("Add/View") }
        }
    }

    errorDialog?.let { error ->
        AlertDialog(
            onDismissRequest = { errorDialog = null },
            title = { Text(error.title) },
            text = { Text(error.text) },
            confirmButton = { TextButton(onClick = { errorDialog = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun Placeholder(name: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("$name screen") }
}
