package com.cse489.landmarks.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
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

    /** Must be multipart/form-data, otherwise PHP's $_FILES is empty. */
    @Multipart
    @POST("api.php?action=create_landmark")
    suspend fun createLandmark(
        @Part("title") title: RequestBody,
        @Part("lat") lat: RequestBody,
        @Part("lon") lon: RequestBody,
        @Part image: MultipartBody.Part?,
    ): CreateLandmarkResponse

    @FormUrlEncoded
    @POST("api.php?action=delete_landmark")
    suspend fun deleteLandmark(@Field("id") id: Int): StatusResponse

    @FormUrlEncoded
    @POST("api.php?action=restore_landmark")
    suspend fun restoreLandmark(@Field("id") id: Int): StatusResponse
}
