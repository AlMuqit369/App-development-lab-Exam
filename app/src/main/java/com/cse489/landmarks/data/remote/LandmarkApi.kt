package com.cse489.landmarks.data.remote

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * The backend is a single script (api.php) that routes on the `action` query
 * parameter. The student `key` is added to every request by [ApiClient].
 */
interface LandmarkApi {

    @GET("api.php?action=get_landmarks")
    suspend fun getLandmarks(): List<LandmarkDto>

    /** Asynchronous: returns only a job_id, never the distance. */
    @POST("api.php?action=visit_landmark")
    suspend fun visitLandmark(@Body body: VisitRequest): JobDto

    @GET("api.php?action=get_job_status")
    suspend fun getJobStatus(@Query("job_id") jobId: Long): JobDto

    /**
     * Must be multipart/form-data, otherwise PHP's $_FILES is empty.
     * The body is built by hand (see LandmarkRepository.create) instead of with
     * Retrofit's @Multipart/@Part: @Part adds a "Content-Transfer-Encoding: binary"
     * header to every part, and the server's nginx rejects that with HTTP 403.
     */
    @POST("api.php?action=create_landmark")
    suspend fun createLandmark(@Body body: MultipartBody): CreateLandmarkResponse

    @FormUrlEncoded
    @POST("api.php?action=delete_landmark")
    suspend fun deleteLandmark(@Field("id") id: Int): StatusResponse

    @FormUrlEncoded
    @POST("api.php?action=restore_landmark")
    suspend fun restoreLandmark(@Field("id") id: Int): StatusResponse
}
