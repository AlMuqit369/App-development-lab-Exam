package com.cse489.landmarks.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object WorkScheduler {
    const val VISIT_SYNC_WORK = "visit-sync"

    /**
     * Enqueues the single visit-sync job. WorkManager persists it, so it survives
     * app restarts, only runs when the network is connected, and retries with
     * exponential backoff.
     */
    fun enqueueVisitSync(context: Context) {
        val request = OneTimeWorkRequestBuilder<VisitSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()

        // APPEND_OR_REPLACE: a visit made while a sync is running is handled by a
        // follow-up run instead of being dropped.
        WorkManager.getInstance(context)
            .enqueueUniqueWork(VISIT_SYNC_WORK, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }
}
