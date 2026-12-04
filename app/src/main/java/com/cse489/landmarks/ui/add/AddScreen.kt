package com.cse489.landmarks.ui.add

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cse489.landmarks.location.LocationProvider
import com.cse489.landmarks.ui.AppViewModel
import com.cse489.landmarks.ui.common.LandmarkImage
import com.cse489.landmarks.ui.common.rememberLocationPermissionGate
import com.cse489.landmarks.util.formatCoord
import com.cse489.landmarks.util.formatTime
import kotlinx.coroutines.launch

/** Add a landmark (Requirement 6) and view/restore soft-deleted ones. */
@Composable
fun AddScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isCreating by vm.isCreating.collectAsStateWithLifecycle()
    val deleted by vm.deletedLandmarks.collectAsStateWithLifecycle()

    var title by rememberSaveable { mutableStateOf("") }
    var lat by rememberSaveable { mutableStateOf("") }
    var lon by rememberSaveable { mutableStateOf("") }
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var locating by rememberSaveable { mutableStateOf(false) }
    var autoFilled by rememberSaveable { mutableStateOf(false) }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    val requireLocation = rememberLocationPermissionGate(
        onDenied = { vm.showError("Location permission needed", "Allow location access to fill in your coordinates, or type them manually.") }
    )

    fun fillLocation() {
        requireLocation {
            scope.launch {
                locating = true
                val fix = vm.currentLocation()
                locating = false
                if (fix != null) {
                    lat = formatCoord(fix.latitude)
                    lon = formatCoord(fix.longitude)
                } else {
                    vm.showError("Location unavailable", "Couldn't get your GPS location. Turn on location or type the coordinates.")
                }
            }
        }
    }

    // Auto-fetch GPS for a new entry when the tab opens.
    LaunchedEffect(Unit) {
        if (!autoFilled && lat.isBlank() && lon.isBlank() && LocationProvider.hasLocationPermission(context)) {
            autoFilled = true
            fillLocation()
        }
    }

    val latValue = lat.trim().toDoubleOrNull()
    val lonValue = lon.trim().toDoubleOrNull()
    val titleError = title.isBlank()
    val latError = latValue == null || latValue !in -90.0..90.0
    val lonError = lonValue == null || lonValue !in -180.0..180.0

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Add a landmark", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            singleLine = true,
            isError = showErrors && titleError,
            supportingText = { if (showErrors && titleError) Text("Title is required") },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = lat,
                onValueChange = { lat = it },
                label = { Text("Latitude") },
                singleLine = true,
                isError = showErrors && latError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = lon,
                onValueChange = { lon = it },
                label = { Text("Longitude") },
                singleLine = true,
                isError = showErrors && lonError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedButton(onClick = { fillLocation() }, enabled = !locating, modifier = Modifier.fillMaxWidth()) {
            if (locating) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Getting GPS location…")
            } else {
                Text("Use my current location")
            }
        }

        if (imageUri != null) {
            LandmarkImage(imageUri.toString(), Modifier.fillMaxWidth().height(200.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.weight(1f),
            ) { Text(if (imageUri == null) "Choose image" else "Change image") }
            if (imageUri != null) {
                TextButton(onClick = { imageUri = null }) { Text("Remove") }
            }
        }

        Button(
            onClick = {
                showErrors = true
                if (!titleError && !latError && !lonError) {
                    vm.createLandmark(title.trim(), latValue!!, lonValue!!, imageUri) {
                        title = ""
                        imageUri = null
                        showErrors = false
                    }
                }
            },
            enabled = !isCreating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isCreating) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Uploading…")
            } else {
                Text("Create landmark")
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        Text("Deleted landmarks", style = MaterialTheme.typography.titleLarge)
        if (deleted.isEmpty()) {
            Text(
                "Landmarks you delete from the Landmarks tab appear here so you can restore them.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        deleted.forEach { item ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LandmarkImage(item.imageUrl, Modifier.size(56.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Deleted ${formatTime(item.deletedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { vm.restore(item.id, item.title) }) { Text("Restore") }
                }
            }
        }
    }
}
