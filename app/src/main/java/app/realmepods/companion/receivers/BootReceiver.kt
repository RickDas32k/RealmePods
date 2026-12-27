package app.realmepods.companion.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import app.realmepods.companion.data.AppPreferences
import app.realmepods.companion.services.RealmePodsService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (AppPreferences(context).state.value.autoStartOnBoot) {
                ContextCompat.startForegroundService(context, Intent(context, RealmePodsService::class.java))
            }
        }
    }
}
