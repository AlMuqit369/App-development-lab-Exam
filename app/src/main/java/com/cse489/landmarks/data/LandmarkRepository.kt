package com.cse489.landmarks.data

import com.cse489.landmarks.data.local.DeletedLandmarkDao
import com.cse489.landmarks.data.local.DeletedLandmarkEntity
import com.cse489.landmarks.data.local.LandmarkDao
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.data.remote.ApiClient
import com.cse489.landmarks.data.remote.LandmarkApi
import com.cse489.landmarks.data.remote.LandmarkDto
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Room is the single source of truth: the UI only observes the database,
 * and network calls write into it.
 */
class LandmarkRepository(
    private val api: LandmarkApi,
    private val landmarkDao: LandmarkDao,
    private val deletedDao: DeletedLandmarkDao,
) {
    val landmarks: Flow<List<LandmarkEntity>> = landmarkDao.observeAll()
    val deletedLandmarks: Flow<List<DeletedLandmarkEntity>> = deletedDao.observeAll()

    /** Fetches the server list and replaces the cache. On failure the cache is kept. */
    suspend fun refresh(): Result<Int> = runCatching {
        val items = api.getLandmarks().mapNotNull { it.toEntityOrNull() }
        landmarkDao.replaceAll(items)
        items.size
    }

    suspend fun getById(id: Int): LandmarkEntity? = landmarkDao.getById(id)

    suspend fun delete(landmark: LandmarkEntity): Result<Unit> = runCatching {
        api.deleteLandmark(landmark.id)
        deletedDao.insert(
            DeletedLandmarkEntity(landmark.id, landmark.title, landmark.imageUrl, System.currentTimeMillis())
        )
        landmarkDao.deleteById(landmark.id)
    }

    suspend fun restore(id: Int): Result<Unit> = runCatching {
        api.restoreLandmark(id)
        deletedDao.deleteById(id)
        refresh()
        Unit
    }

    /** Sends multipart/form-data (title, lat, lon, optional image). Returns the new id. */
    suspend fun create(title: String, lat: Double, lon: Double, jpeg: ByteArray?): Result<String> = runCatching {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("title", title)
            .addFormDataPart("lat", lat.toString())
            .addFormDataPart("lon", lon.toString())
            .apply {
                if (jpeg != null) {
                    addFormDataPart(
                        "image",
                        "landmark_${System.currentTimeMillis()}.jpg",
                        jpeg.toRequestBody("image/jpeg".toMediaType()),
                    )
                }
            }
            .build()
        val response = api.createLandmark(body)
        if (response.id.isNullOrBlank()) error(response.error ?: "Server did not return an id")
        refresh()
        response.id
    }
}

/** Drops rows the app cannot show (no id / coordinates, or inactive). */
private fun LandmarkDto.toEntityOrNull(): LandmarkEntity? {
    val id = id ?: return null
    val lat = lat ?: return null
    val lon = lon ?: return null
    if (isActive == 0) return null
    return LandmarkEntity(
        id = id,
        title = title?.takeIf { it.isNotBlank() } ?: "Landmark #$id",
        lat = lat,
        lon = lon,
        imageUrl = ApiClient.imageUrl(image),
        score = score ?: 0.0,
        visitCount = visitCount ?: 0,
        avgDistance = avgDistance ?: 0.0,
    )
}
