package com.example.orbittap.platform

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch
import com.example.orbittap.mainApp

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
