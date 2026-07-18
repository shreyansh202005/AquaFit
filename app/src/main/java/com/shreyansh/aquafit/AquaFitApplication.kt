package com.shreyansh.aquafit



import android.app.Application
import androidx.work.Configuration

class AquaFitApplication : Application(), Configuration.Provider {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .build()
}