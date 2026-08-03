package com.genspark.androidbuilder.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber
import timber.log.Timber.DebugTree

/**
 * Application entry point. Hilt bootstraps the dependency graph from here.
 *
 * A logging tree is planted only in debug builds so release APKs are silent.
 */
@HiltAndroidApp
class AndroidBuilderApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
        }
    }
}
