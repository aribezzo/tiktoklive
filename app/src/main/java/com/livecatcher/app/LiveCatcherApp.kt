package com.livecatcher.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.livecatcher.app.data.AppRepository

class LiveCatcherApp : Application() {

    lateinit var repository: AppRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = AppRepository(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val recordingChannel = NotificationChannel(
                CHANNEL_RECORDING,
                "Registrazione in corso",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Notifica persistente mostrata mentre LiveCatcher registra una diretta"
            }

            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Avvisi diretta rilevata",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avvisi quando un creator monitorato va in diretta"
            }

            manager.createNotificationChannel(recordingChannel)
            manager.createNotificationChannel(alertChannel)
        }
    }

    companion object {
        const val CHANNEL_RECORDING = "recording_channel"
        const val CHANNEL_ALERTS = "alerts_channel"
    }
}
