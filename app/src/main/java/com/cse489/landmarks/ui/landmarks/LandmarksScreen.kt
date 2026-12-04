package com.cse489.landmarks.ui.landmarks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.ui.AppViewModel
import com.cse489.landmarks.ui.common.LandmarkDetails
import com.cse489.landmarks.ui.common.LandmarkImage
import com.cse489.landmarks.ui.common.ScoreBadge
import com.cse489.landmarks.ui.common.ScoreScale
import com.cse489.landmarks.util.formatDistance
import com.cse489.landmarks.util.formatScore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandmarksScreen(vm: AppViewModel, onVisit: (LandmarkEntity) -> Unit) {
    val landmarks by vm.landmarks.collectAsStateWithLifecycle()
    val visiting by vm.visiting.collectAsStateWithLifecycle()

    var highestFirst by rememberSaveable { mutableStateOf(true) }
    // Position of the minimum-score slider, 0..1 across the current score range.
    // 0 = no filter. Scores can be negative or huge depending on the key, so the
    // slider spans the real min..max instead of starting at 0.
    var filterPos by rememberSaveable { mutableFloatStateOf(0f) }
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }
    var confirmDelete by remember { mutableStateOf<LandmarkEntity?>(null) }

    val scale = remember(landmarks) { ScoreScale(landmarks.map { it.score }) }
    val minScore = scale.min + (scale.max - scale.min) * filterPos
    val shown = landmarks
        .filter { filterPos <= 0f || it.score >= minScore }
        .let { list -> if (highestFirst) list.sortedByDescending { it.score } else list.sortedBy { it.score } }

    Column(Modifier.fillMaxSize()) {
        // Sorting and filtering controls (Requirement 4)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = true,
                    onClick = { highestFirst = !highestFirst },
                    label = { Text(if (highestFirst) "Score: high → low" else "Score: low → high") },
                    leadingIcon = {
                        Icon(
                            if (highestFirst) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                            contentDescription = null,
                        )
                    },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${shown.size} of ${landmarks.size}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                if (filterPos <= 0f) "Minimum score: any (${formatScore(scale.min)} to ${formatScore(scale.max)})"
                else "Minimum score: ${formatScore(minScore)}",
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = filterPos,
                onValueChange = { filterPos = it },
                valueRange = 0f..1f,
                enabled = landmarks.size > 1,
            )
        }

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (landmarks.isEmpty()) "No landmarks yet. Tap the refresh button at the top to load them."
                    else "No landmarks match the minimum score.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(shown, key = { it.id }) { landmark ->
                    LandmarkRow(
                        landmark = landmark,
                        color = scale.color(landmark.score),
                        isVisiting = landmark.id in visiting,
                        onClick = { selectedId = landmark.id },
                        onVisit = { onVisit(landmark) },
                        onDelete = { confirmDelete = landmark },
                    )
                }
            }
        }
    }

    val selected = landmarks.firstOrNull { it.id == selectedId }
    if (selected != null) {
        ModalBottomSheet(onDismissRequest = { selectedId = null }) {
            LandmarkDetails(
                landmark = selected,
                scoreColor = scale.color(selected.score),
                isVisiting = selected.id in visiting,
                onVisit = { onVisit(selected) },
            )
        }
    }

    confirmDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete landmark?") },
            text = { Text("\"${target.title}\" will be hidden (soft delete). You can restore it from the Add/View tab.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(target); confirmDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun LandmarkRow(
    landmark: LandmarkEntity,
    color: androidx.compose.ui.graphics.Color,
    isVisiting: Boolean,
    onClick: () -> Unit,
    onVisit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LandmarkImage(landmark.imageUrl, Modifier.size(84.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    landmark.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                ScoreBadge(landmark.score, color)
                Text(
                    "${landmark.visitCount} visits · avg ${formatDistance(landmark.avgDistance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = onVisit, enabled = !isVisiting) {
                    Text(if (isVisiting) "…" else "Visit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete ${landmark.title}")
                }
            }
        }
    }
}
