package io.github.kourosh242.benevis

import android.app.Application

/** Applies the saved light, dark or system choice before any screen is drawn. */
class BenevisApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppTheme.apply(Settings(this).themeMode)
    }
}
