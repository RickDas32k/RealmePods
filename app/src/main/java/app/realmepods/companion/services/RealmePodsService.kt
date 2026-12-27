package app.realmepods.companion.services

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import app.realmepods.companion.MainActivity
import app.realmepods.companion.R
import app.realmepods.companion.RealmePodsApplication
import app.realmepods.companion.data.BudsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service maintaining RFCOMM connection state, persistent notification,
 * and automatic updates for widgets & QS tile.
 */
class RealmePodsService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: BudsRepository

    override fun onCreate() {
        super.onCreate()
        repository = BudsRepository.getInstance(this)
        startForeground(NOTIFICATION_ID, buildNotification("Waiting for realme earbuds", "Tap to open RealmePods"))

        serviceScope.launch {
            repository.uiState.collectLatest { state ->
                val title = if (state.isConnectedOrDemo) state.deviceName else "RealmePods"
                val content = if (state.isConnectedOrDemo) {
                    val l = if (state.leftBattery.isKnown) "L ${state.leftBattery.level}%" else "L —"
                    val r = if (state.rightBattery.isKnown) "R ${state.rightBattery.level}%" else "R —"
                    val c = if (state.caseBattery.isKnown) "Case ${state.caseBattery.level}%" else ""
                    listOf(l, r, c, state.listeningHeadline).filter { it.isNotBlank() }.joinToString(" · ")
                } else {
                    "Ready to connect to realme TWS"
                }
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                manager.notify(NOTIFICATION_ID, buildNotification(title, content))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT_ADDRESS -> {
                intent.getStringExtra(EXTRA_ADDRESS)?.let { repository.connectByAddress(it) }
            }
            ACTION_CYCLE_ANC -> repository.cycleAncMode()
            ACTION_STOP -> {
                repository.disconnect()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(title: String, content: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, RealmePodsApplication.CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_qs_anc)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_CONNECT_ADDRESS = "app.realmepods.companion.ACTION_CONNECT_ADDRESS"
        const val ACTION_CYCLE_ANC = "app.realmepods.companion.ACTION_CYCLE_ANC"
        const val ACTION_STOP = "app.realmepods.companion.ACTION_STOP"
        const val EXTRA_ADDRESS = "address"
    }
}
