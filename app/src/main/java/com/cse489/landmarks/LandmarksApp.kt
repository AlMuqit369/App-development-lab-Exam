package com.cse489.landmarks

import android.app.Application
import org.osmdroid.config.Configuration

class LandmarksApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // OpenStreetMap tile servers require an identifying user agent.
        Configuration.getInstance().apply {
            load(this@LandmarksApp, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = packageName
        }
    }
}
