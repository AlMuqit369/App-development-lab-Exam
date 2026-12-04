package com.cse489.landmarks

import android.content.Context
import com.cse489.landmarks.data.LandmarkRepository
import com.cse489.landmarks.data.VisitRepository
import com.cse489.landmarks.location.LocationProvider
import com.cse489.landmarks.data.local.AppDatabase
import com.cse489.landmarks.data.remote.ApiClient

/** Simple manual dependency injection: one instance of each dependency per app. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase = AppDatabase.create(appContext)
    val api = ApiClient.api

    val landmarkRepository = LandmarkRepository(
        api = api,
        landmarkDao = database.landmarkDao(),
        deletedDao = database.deletedLandmarkDao(),
    )

    val visitRepository = VisitRepository(appContext, database.visitDao())

    val locationProvider = LocationProvider(appContext)
}
