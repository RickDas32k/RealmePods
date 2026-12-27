package app.realmepods.companion.receivers

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.realmepods.companion.data.BudsRepository
import app.realmepods.companion.protocol.ModelCatalog

class BluetoothAclReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        val repo = BudsRepository.getInstance(context)
        val device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            ?: return
        val name = try {
            device.name
        } catch (_: SecurityException) {
            null
        }
        val savedAddr = repo.preferences.state.value.savedDeviceAddress
        val matchesSaved = savedAddr != null && savedAddr.equals(device.address, ignoreCase = true)
        val matchesBrand = ModelCatalog.isLikelyRealmeDevice(name)

        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                if (matchesSaved || matchesBrand) {
                    repo.connectDevice(device)
                }
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                if (matchesSaved || repo.uiState.value.deviceAddress == device.address) {
                    repo.disconnect()
                }
            }
        }
    }
}
