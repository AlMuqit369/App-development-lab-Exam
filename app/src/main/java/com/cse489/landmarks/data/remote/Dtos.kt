package com.cse489.landmarks.data.remote

import com.google.gson.annotations.SerializedName

/**
 * Raw shapes returned by api.php. Every field is nullable so that a missing or
 * changed field from the server never crashes the app (Requirement 7).
 */
data class LandmarkDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("title") val title: String?,
    @SerializedName("lat") val lat: Double?,
    @SerializedName("lon") val lon: Double?,
    @SerializedName("image") val image: String?,
    @SerializedName("is_active") val isActive: Int?,
    @SerializedName("visit_count") val visitCount: Int?,
    @SerializedName("avg_distance") val avgDistance: Double?,
    @SerializedName("score") val score: Double?,
)

data class VisitRequest(
    @SerializedName("landmark_id") val landmarkId: Int,
    @SerializedName("user_lat") val userLat: Double,
    @SerializedName("user_lon") val userLon: Double,
)

/** Response of both visit_landmark and get_job_status. */
data class JobDto(
    @SerializedName("job_id") val jobId: Long?,
    @SerializedName("status") val status: String?,
    @SerializedName("distance") val distance: Double?,
    @SerializedName("error") val error: String?,
)

/** create_landmark returns {"id":"11"} (id as a string). */
data class CreateLandmarkResponse(
    @SerializedName("id") val id: String?,
    @SerializedName("error") val error: String?,
)

data class StatusResponse(
    @SerializedName("status") val status: String?,
    @SerializedName("error") val error: String?,
)

object JobStatus {
    const val PENDING = "pending"
    const val DONE = "done"
    const val FAILED = "failed"
}
