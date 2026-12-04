package com.ropa.app

import android.app.Application
import com.ropa.app.core.util.AppContextHolder
import dagger.hilt.android.HiltAndroidApp

/**
 * Ropa application entry point. Hilt wires the whole dependency graph here.
 */
@HiltAndroidApp
class RopaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Lets UiMessage resolve AR/EN strings outside the UI layer.
        AppContextHolder.set(this)
    }
}
