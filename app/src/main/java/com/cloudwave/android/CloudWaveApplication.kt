package com.cloudwave.android

import android.app.Application

/**
 * Owns the manual dependency graph. There is no Hilt here on purpose: the only thing
 * DI really has to solve in this app is handing the same [okhttp3.OkHttpClient] to
 * both the ViewModels and [com.cloudwave.android.playback.PlaybackService], and a
 * container reachable from `Context.applicationContext` does that in a few lines
 * without an annotation processor.
 */
class CloudWaveApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Reaches the app-wide graph from anywhere with a [android.content.Context]. */
val android.content.Context.appContainer: AppContainer
    get() = (applicationContext as CloudWaveApplication).container
