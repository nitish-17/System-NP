package com.np.process

import android.app.Application
import com.np.process.di.AppContainer

class ProcessApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
