package com.cse489.landmarks.data

import android.content.Context
import com.cse489.landmarks.data.local.LandmarkEntity
import com.cse489.landmarks.data.local.VisitDao
import com.cse489.landmarks.data.local.VisitEntity
import com.cse489.landmarks.data.local.VisitState
import com.cse489.landmarks.work.WorkScheduler
import kotlinx.coroutines.flow.Flow

class VisitRepository(
    private val context: Context,
    private val visitDao: VisitDao,
) {
    val recentVisits: Flow<List<VisitEntity>> = visitDao.observeRecent()
    val finishedUnnotified: Flow<List<VisitEntity>> = visitDao.observeUnnotifiedFinished()

    /**
     * Every visit is first saved locally as QUEUED, then WorkManager sends it.
     * The same path works online and offline: offline visits simply wait for
     * the network constraint.
     */
    suspend fun queueVisit(landmark: LandmarkEntity, userLat: Double, userLon: Double): Long {
        val id = visitDao.insert(
            VisitEntity(
                landmarkId = landmark.id,
                landmarkTitle = landmark.title,
                userLat = userLat,
                userLon = userLon,
                createdAt = System.currentTimeMillis(),
                status = VisitState.QUEUED,
            )
        )
        WorkScheduler.enqueueVisitSync(context)
        return id
    }

    suspend fun markNotified(localId: Long) = visitDao.markNotified(localId)
}
