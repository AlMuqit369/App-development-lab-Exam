package com.cse489.landmarks.ui.activity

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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cse489.landmarks.data.local.VisitEntity
import com.cse489.landmarks.data.local.VisitState
import com.cse489.landmarks.ui.AppViewModel
import com.cse489.landmarks.util.formatDistance
import com.cse489.landmarks.util.formatTime

/** Visit history (Requirement 5): landmark name, visit time, distance. */
@Composable
fun ActivityScreen(vm: AppViewModel) {
    val visits by vm.visits.collectAsStateWithLifecycle()

    if (visits.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "No visits yet. Open a landmark on the Map or Landmarks tab and tap Visit.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(visits, key = { it.localId }) { visit -> VisitRow(visit) }
    }
}

@Composable
private fun VisitRow(visit: VisitEntity) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(visit.landmarkTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                    formatTime(visit.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (visit.status == VisitState.FAILED && visit.error != null) {
                    Text(visit.error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.width(12.dp))
            VisitStatus(visit)
        }
    }
}

@Composable
private fun VisitStatus(visit: VisitEntity) {
    when (visit.status) {
        VisitState.DONE -> Column(horizontalAlignment = Alignment.End) {
            Text(
                formatDistance(visit.distance),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text("distance", style = MaterialTheme.typography.labelSmall)
        }
        VisitState.FAILED -> Text("Failed", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
        VisitState.PENDING -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
            Text("Processing…", style = MaterialTheme.typography.labelLarge)
        }
        else -> Text("Queued (offline)", color = Color(0xFFEF6C00), style = MaterialTheme.typography.labelLarge)
    }
}
