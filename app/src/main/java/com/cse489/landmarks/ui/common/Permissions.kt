package com.cse489.landmarks.ui.common

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.cse489.landmarks.location.LocationProvider

/**
 * Returns a function that runs [onGranted] once location permission is available,
 * asking the user first if needed. [onDenied] runs if the user refuses.
 */
@Composable
fun rememberLocationPermissionGate(onDenied: () -> Unit): (onGranted: () -> Unit) -> Unit {
    val context = LocalContext.current
    val currentOnDenied by rememberUpdatedState(onDenied)
    // Holds the action to run once the permission dialog returns.
    val holder = remember { arrayOfNulls<() -> Unit>(1) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val action = holder[0]
        holder[0] = null
        if (results.values.any { it }) action?.invoke() else currentOnDenied()
    }

    return remember(launcher) {
        { onGranted ->
            if (LocationProvider.hasLocationPermission(context)) {
                onGranted()
            } else {
                holder[0] = onGranted
                launcher.launch(LocationProvider.PERMISSIONS)
            }
        }
    }
}
