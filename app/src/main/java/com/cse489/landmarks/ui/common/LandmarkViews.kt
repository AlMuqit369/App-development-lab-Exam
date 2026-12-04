package com.cse489.landmarks.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.util.formatCoord
import com.cse489.landmarks.util.formatDistance
import com.cse489.landmarks.util.formatScore

@Composable
fun LandmarkImage(url: String?, modifier: Modifier = Modifier, corner: Dp = 12.dp) {
    val placeholder = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        placeholder = placeholder,
        error = placeholder,
        fallback = placeholder,
        modifier = modifier.clip(RoundedCornerShape(corner)),
    )
}

@Composable
fun ScoreBadge(score: Double, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            "Score ${formatScore(score)}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Detail content used in the bottom sheet on both the map and the list. */
@Composable
fun LandmarkDetails(
    landmark: LandmarkEntity,
    scoreColor: Color,
    isVisiting: Boolean,
    onVisit: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LandmarkImage(landmark.imageUrl, Modifier.fillMaxWidth().height(200.dp))
        Text(landmark.title, style = MaterialTheme.typography.headlineSmall)
        ScoreBadge(landmark.score, scoreColor)
        Text(
            "${landmark.visitCount} visits · average distance ${formatDistance(landmark.avgDistance)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "Location: ${formatCoord(landmark.lat)}, ${formatCoord(landmark.lon)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onVisit, enabled = !isVisiting, modifier = Modifier.fillMaxWidth()) {
            if (isVisiting) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Getting your location…")
            } else {
                Text("Visit this landmark")
            }
        }
    }
}
