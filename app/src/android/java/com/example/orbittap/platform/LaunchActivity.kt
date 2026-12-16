package com.example.orbittap.platform

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class LaunchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AndroidOrbitApp()
        }
    }
}
