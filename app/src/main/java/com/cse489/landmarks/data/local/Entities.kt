package com.cse489.landmarks.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Cached copy of an active landmark from get_landmarks. */
@Entity(tableName = "landmarks")
data class LandmarkEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val lat: Double,
    val lon: Double,
    val imageUrl: String?,
    val score: Double,
    val visitCount: Int,
    val avgDistance: Double,
)

/** Landmarks the user soft-deleted from this app, so they can be restored. */
@Entity(tableName = "deleted_landmarks")
data class DeletedLandmarkEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val imageUrl: String?,
    val deletedAt: Long,
)

/**
 * One visit made in the app. It moves through:
 * QUEUED (saved locally, not sent yet, e.g. offline)
 *   -> PENDING (sent, server returned a job_id, waiting for get_job_status)
 *   -> DONE (distance known) or FAILED (error).
 */
@Entity(tableName = "visits", indices = [Index("status")])
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val landmarkId: Int,
    val landmarkTitle: String,
    val userLat: Double,
    val userLon: Double,
    val createdAt: Long,
    val status: String,
    val jobId: Long? = null,
    val distance: Double? = null,
    val error: String? = null,
    val completedAt: Long? = null,
    /** True once the user has been shown the success/failure message. */
    val notified: Boolean = false,
)

object VisitState {
    const val QUEUED = "QUEUED"
    const val PENDING = "PENDING"
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}
