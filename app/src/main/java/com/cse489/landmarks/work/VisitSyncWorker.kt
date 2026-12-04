package com.cse489.landmarks.work

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cse489.landmarks.LandmarksApp
import com.cse489.landmarks.data.local.VisitEntity
import com.cse489.landmarks.data.local.VisitState
import com.cse489.landmarks.data.remote.JobStatus
import com.cse489.landmarks.data.remote.VisitRequest
import com.cse489.landmarks.data.remote.userMessage
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException

/**
 * One background mechanism for both jobs required by the exam (Req. 8 and 10):
 *  1. Drain the offline queue: send every QUEUED visit to visit_landmark and
 *     store the returned job_id (state -> PENDING).
 *  2. Poll get_job_status for every PENDING visit until it is done/failed and
 *     write the distance into Room, which the UI observes.
 * If anything is still unfinished (server still pending, or network dropped),
 * the worker returns retry() and WorkManager runs it again with backoff.
 */
class VisitSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    private val container = (context.applicationContext as LandmarksApp).container
    private val api = container.api
    private val visitDao = container.database.visitDao()

    override suspend fun doWork(): Result {
        var networkProblem = false

        // 1. Send queued visits.
        for (visit in visitDao.getByStatus(VisitState.QUEUED)) {
            try {
                val job = api.visitLandmark(VisitRequest(visit.landmarkId, visit.userLat, visit.userLon))
                val jobId = job.jobId
                if (jobId == null) {
                    fail(visit, job.error ?: "Server did not return a job_id")
                } else {
                    visitDao.update(visit.copy(status = VisitState.PENDING, jobId = jobId))
                }
            } catch (e: IOException) {
                networkProblem = true
                break // offline again: keep the rest queued
            } catch (e: HttpException) {
                if (e.code() in 400..499) fail(visit, e.userMessage()) else networkProblem = true
            }
        }

        // 2. Poll pending jobs a few times in this run (the server needs a few seconds).
        var anyDone = false
        for (round in 0 until POLL_ROUNDS) {
            val pending = visitDao.getByStatus(VisitState.PENDING)
            if (pending.isEmpty()) break

            for (visit in pending) {
                val jobId = visit.jobId ?: continue
                try {
                    val status = api.getJobStatus(jobId)
                    when (status.status) {
                        JobStatus.DONE -> {
                            visitDao.update(
                                visit.copy(
                                    status = VisitState.DONE,
                                    distance = status.distance,
                                    completedAt = System.currentTimeMillis(),
                                )
                            )
                            anyDone = true
                        }
                        JobStatus.FAILED -> fail(visit, status.error ?: "Visit failed on the server")
                        else -> Unit // still pending
                    }
                } catch (e: IOException) {
                    networkProblem = true
                } catch (e: HttpException) {
                    if (e.code() in 400..499) fail(visit, e.userMessage()) else networkProblem = true
                }
            }

            if (networkProblem) break
            if (visitDao.getByStatus(VisitState.PENDING).isNotEmpty()) delay(POLL_INTERVAL_MS)
        }

        // Give up on jobs the server never finishes, so they don't retry forever.
        if (!networkProblem && runAttemptCount >= MAX_ATTEMPTS) {
            visitDao.getByStatus(VisitState.PENDING).forEach {
                fail(it, "The server did not finish this visit in time.")
            }
        }

        // Scores and visit counts change after a visit: refresh the cached list.
        if (anyDone) container.landmarkRepository.refresh()

        val unfinished = visitDao.countUnfinished()
        Log.d(TAG, "run=$runAttemptCount unfinished=$unfinished networkProblem=$networkProblem")
        return if (unfinished > 0) Result.retry() else Result.success()
    }

    private suspend fun fail(visit: VisitEntity, message: String) {
        visitDao.update(
            visit.copy(
                status = VisitState.FAILED,
                error = message,
                completedAt = System.currentTimeMillis(),
            )
        )
    }

    companion object {
        private const val TAG = "VisitSyncWorker"
        private const val POLL_ROUNDS = 15
        private const val POLL_INTERVAL_MS = 2_000L
        private const val MAX_ATTEMPTS = 10
    }
}
