package org.plantaludum.mobileapp

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.plantaludum.mobileapp.core.di.initKoin

class PlantaludumApplication: Application() {
    override fun onCreate() {
        super.onCreate()

        initKoin {
            androidContext(this@PlantaludumApplication)
        }
    }
}