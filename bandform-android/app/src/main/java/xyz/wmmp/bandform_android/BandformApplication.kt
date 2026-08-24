package xyz.wmmp.bandform_android

import android.app.Application
import xyz.wmmp.bandform_android.di.AppContainer

class BandformApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
