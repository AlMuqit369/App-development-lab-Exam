package com.cse489.landmarks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cse489.landmarks.ui.AppRoot
import com.cse489.landmarks.ui.theme.LandmarksTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LandmarksTheme {
                AppRoot()
            }
        }
    }
}
