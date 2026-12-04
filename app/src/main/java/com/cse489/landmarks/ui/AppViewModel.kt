package com.cse489.landmarks.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cse489.landmarks.LandmarksApp
import com.cse489.landmarks.data.local.DeletedLandmarkEntity
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.data.local.VisitEntity
import com.cse489.landmarks.data.local.VisitState
import com.cse489.landmarks.data.remote.isNetworkError
import com.cse489.landmarks.data.remote.userMessage
import com.cse489.landmarks.util.ImageUtils
import com.cse489.landmarks.util.NetworkStatus
import com.cse489.landmarks.util.formatDistance
import com.cse489.landmarks.work.WorkScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** One-off messages for the UI: snackbars for success/info, dialogs for errors. */
sealed interface UiEvent {
    data class Message(
        val text: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null,
    ) : UiEvent

    data class Error(val title: String, val text: String) : UiEvent
}

/** Shared by the four tabs. Screens only observe Room-backed flows exposed here. */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as LandmarksApp).container
    private val landmarkRepo = container.landmarkRepository
    private val visitRepo = container.visitRepository
    private val location = container.locationProvider

    val landmarks: StateFlow<List<LandmarkEntity>> = landmarkRepo.landmarks.eager(emptyList())
    val deletedLandmarks: StateFlow<List<DeletedLandmarkEntity>> = landmarkRepo.deletedLandmarks.eager(emptyList())
    val visits: StateFlow<List<VisitEntity>> = visitRepo.recentVisits.eager(emptyList())

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline = _isOffline.asStateFlow()

    /** Landmarks for which a GPS fix is being taken right now. */
    private val _visiting = MutableStateFlow<Set<Int>>(emptySet())
    val visiting = _visiting.asStateFlow()

    private val _isCreating = MutableStateFlow(false)
    val isCreating = _isCreating.asStateFlow()

    private val events = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents: Flow<UiEvent> = events.receiveAsFlow()

    private val notifiedVisitIds = mutableSetOf<Long>()

    init {
        refresh()
        // Resume any visit that was queued/pending when the app was closed.
        WorkScheduler.enqueueVisitSync(app)
        observeFinishedVisits()
        observeConnectivity()
    }

    /** Shows the Offline badge immediately, and reloads fresh data when the connection comes back. */
    private fun observeConnectivity() {
        viewModelScope.launch {
            var wasOffline = false
            NetworkStatus.observe(getApplication()).collect { online ->
                if (!online) {
                    _isOffline.value = true
                    wasOffline = true
                } else if (wasOffline) {
                    wasOffline = false
                    refresh()
                }
            }
        }
    }

    fun refresh(userInitiated: Boolean = false) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            landmarkRepo.refresh()
                .onSuccess { count ->
                    _isOffline.value = false
                    if (userInitiated) send(UiEvent.Message("Loaded $count landmarks"))
                }
                .onFailure { e ->
                    if (e.isNetworkError) {
                        _isOffline.value = true
                        send(UiEvent.Message("You're offline. Showing saved landmarks."))
                    } else {
                        send(UiEvent.Error("Couldn't load landmarks", e.userMessage()))
                    }
                }
            _isRefreshing.value = false
        }
    }

    /** Called after location permission is granted. */
    fun visit(landmark: LandmarkEntity) {
        if (landmark.id in _visiting.value) return
        viewModelScope.launch {
            _visiting.update { it + landmark.id }
            try {
                val fix = location.currentLocation()
                if (fix == null) {
                    send(
                        UiEvent.Error(
                            "Location unavailable",
                            "Couldn't get your GPS location. Turn on location services and try again.",
                        )
                    )
                    return@launch
                }
                visitRepo.queueVisit(landmark, fix.latitude, fix.longitude)
                val text = if (NetworkStatus.isOnline(getApplication())) {
                    "Visit to ${landmark.title} sent. Waiting for the server…"
                } else {
                    "You're offline. Visit to ${landmark.title} is queued and will sync automatically."
                }
                send(UiEvent.Message(text))
            } finally {
                _visiting.update { it - landmark.id }
            }
        }
    }

    fun delete(landmark: LandmarkEntity) {
        viewModelScope.launch {
            landmarkRepo.delete(landmark)
                .onSuccess {
                    send(UiEvent.Message("Deleted ${landmark.title}", "Undo") { restore(landmark.id, landmark.title) })
                }
                .onFailure { send(UiEvent.Error("Couldn't delete landmark", it.userMessage())) }
        }
    }

    fun restore(id: Int, title: String) {
        viewModelScope.launch {
            landmarkRepo.restore(id)
                .onSuccess { send(UiEvent.Message("Restored $title")) }
                .onFailure { send(UiEvent.Error("Couldn't restore landmark", it.userMessage())) }
        }
    }

    suspend fun currentLocation() = location.currentLocation()

    fun createLandmark(title: String, lat: Double, lon: Double, image: Uri?, onSuccess: () -> Unit) {
        if (_isCreating.value) return
        viewModelScope.launch {
            _isCreating.value = true
            val result = runCatching {
                withContext(Dispatchers.IO) { image?.let { ImageUtils.toUploadJpeg(getApplication(), it) } }
            }.mapCatching { jpeg -> landmarkRepo.create(title, lat, lon, jpeg).getOrThrow() }
            _isCreating.value = false

            result
                .onSuccess { id ->
                    send(UiEvent.Message("Landmark \"$title\" created (id $id)"))
                    onSuccess()
                }
                .onFailure { send(UiEvent.Error("Couldn't create landmark", it.userMessage())) }
        }
    }

    fun showError(title: String, text: String) = send(UiEvent.Error(title, text))

    /** Shows the result of each background visit job exactly once. */
    private fun observeFinishedVisits() {
        viewModelScope.launch {
            visitRepo.finishedUnnotified.collect { finished ->
                for (visit in finished) {
                    if (!notifiedVisitIds.add(visit.localId)) continue
                    if (visit.status == VisitState.DONE) {
                        send(UiEvent.Message("Visited ${visit.landmarkTitle}: you were ${formatDistance(visit.distance)} away"))
                    } else {
                        send(UiEvent.Error("Visit to ${visit.landmarkTitle} failed", visit.error ?: "Unknown error"))
                    }
                    visitRepo.markNotified(visit.localId)
                }
            }
        }
    }

    private fun send(event: UiEvent) {
        events.trySend(event)
    }

    private fun <T> Flow<T>.eager(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.Eagerly, initial)
}
