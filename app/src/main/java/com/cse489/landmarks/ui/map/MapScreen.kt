package com.cse489.landmarks.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.ui.AppViewModel
import com.cse489.landmarks.ui.common.LandmarkDetails
import com.cse489.landmarks.ui.common.scoreColor
import com.cse489.landmarks.ui.common.scoreColorInt
import com.cse489.landmarks.ui.common.scoreRange
import com.cse489.landmarks.util.formatScore
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Geographic centre of Bangladesh. */
private val BANGLADESH_CENTER = GeoPoint(23.685, 90.3563)
private const val BANGLADESH_ZOOM = 7.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(vm: AppViewModel, onVisit: (LandmarkEntity) -> Unit) {
    val landmarks by vm.landmarks.collectAsStateWithLifecycle()
    val visiting by vm.visiting.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            controller.setZoom(BANGLADESH_ZOOM)
            controller.setCenter(BANGLADESH_CENTER)
        }
    }

    // Forward lifecycle events to osmdroid.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val (min, max) = scoreRange(landmarks)

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                map.overlays.removeAll { it is Marker }
                landmarks.forEach { landmark ->
                    val marker = Marker(map).apply {
                        position = GeoPoint(landmark.lat, landmark.lon)
                        title = landmark.title
                        snippet = "Score ${formatScore(landmark.score)}"
                        icon = pinDrawable(map.context, scoreColorInt(landmark.score, min, max))
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            selectedId = landmark.id
                            true
                        }
                    }
                    map.overlays.add(marker)
                }
                map.invalidate()
            },
        )

        ScoreLegend(Modifier.align(Alignment.TopStart).padding(12.dp))

        if (landmarks.isEmpty()) {
            Card(Modifier.align(Alignment.BottomCenter).padding(16.dp)) {
                Text("No landmarks to show yet.", Modifier.padding(16.dp))
            }
        }
    }

    val selected = landmarks.firstOrNull { it.id == selectedId }
    if (selected != null) {
        ModalBottomSheet(onDismissRequest = { selectedId = null }) {
            LandmarkDetails(
                landmark = selected,
                scoreColor = scoreColor(selected.score, min, max),
                isVisiting = selected.id in visiting,
                onVisit = { onVisit(selected) },
            )
        }
    }
}

@Composable
private fun ScoreLegend(modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Marker colour = score", style = MaterialTheme.typography.labelMedium)
            Box(
                Modifier
                    .width(140.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(scoreColor(0.0, 0.0, 1.0), scoreColor(0.5, 0.0, 1.0), scoreColor(1.0, 0.0, 1.0))
                        )
                    )
            )
            Row(Modifier.width(140.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Low", style = MaterialTheme.typography.labelSmall)
                Text("High", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Draws a map pin in the given colour. */
private fun pinDrawable(context: Context, color: Int): Drawable {
    val d = context.resources.displayMetrics.density
    val w = (30 * d).toInt()
    val h = (42 * d).toInt()
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val r = w / 2f - 2 * d
    val cx = w / 2f
    val cy = r + 2 * d

    paint.color = color
    paint.style = Paint.Style.FILL
    val tail = Path().apply {
        moveTo(cx - r * 0.65f, cy + r * 0.7f)
        lineTo(cx, h - 1f)
        lineTo(cx + r * 0.65f, cy + r * 0.7f)
        close()
    }
    canvas.drawPath(tail, paint)
    canvas.drawCircle(cx, cy, r, paint)

    paint.color = android.graphics.Color.WHITE
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2 * d
    canvas.drawCircle(cx, cy, r, paint)

    paint.style = Paint.Style.FILL
    canvas.drawCircle(cx, cy, r * 0.35f, paint)

    return BitmapDrawable(context.resources, bitmap)
}
