package com.yapeguard

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.yapeguard.data.YapeGuardDatabase
import com.yapeguard.data.SettingsRepository

class YapeGuardApp : Application() {

    lateinit var database: YapeGuardDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = YapeGuardDatabase.getDatabase(this)
        settingsRepository = SettingsRepository(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        val securityChannel = NotificationChannel(
            CHANNEL_SECURITY,
            "Seguridad YapeGuard",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas de seguridad y fotos sospechosas"
        }

        val yapeChannel = NotificationChannel(
            CHANNEL_YAPE,
            "Notificaciones Yape",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Lectura de notificaciones de Yape"
        }

        val stolenChannel = NotificationChannel(
            CHANNEL_STOLEN,
            "Modo Robado",
            NotificationManager.IMPORTANCE_MAX
        ).apply {
            description = "Alertas del modo robado"
        }

        manager.createNotificationChannel(securityChannel)
        manager.createNotificationChannel(yapeChannel)
        manager.createNotificationChannel(stolenChannel)
    }

    companion object {
        const val CHANNEL_SECURITY = "security_channel"
        const val CHANNEL_YAPE = "yape_channel"
        const val CHANNEL_STOLEN = "stolen_channel"

        lateinit var instance: YapeGuardApp
            private set
    }
}
