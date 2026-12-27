package app.realmepods.companion

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import app.realmepods.companion.data.BudsRepository

class RealmePodsApplication : Application() {
    lateinit var repository: BudsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        repository = BudsRepository.getInstance(this)
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val statusChannel = NotificationChannel(
            CHANNEL_STATUS,
            getString(R.string.notification_channel_status),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent status for connected realme earbuds"
            setShowBadge(false)
        }
        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            getString(R.string.notification_channel_alerts),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Earbud fall detection and important device alerts"
        }
        manager.createNotificationChannel(statusChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    companion object {
        const val CHANNEL_STATUS = "realmepods_status"
        const val CHANNEL_ALERTS = "realmepods_alerts"
    }
}
