package app.realmepods.companion.services

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.realmepods.companion.data.BudsRepository
import app.realmepods.companion.protocol.AncMode

/**
 * Quick Settings tile to cycle Off → Transparency → ANC straight from the notification shade.
 */
class AncTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val repo = BudsRepository.getInstance(this)
        if (repo.uiState.value.isConnectedOrDemo) {
            repo.cycleAncMode()
        } else {
            repo.autoConnectBestDevice()
        }
        refreshTile()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val state = BudsRepository.getInstance(this).uiState.value
        if (!state.isConnectedOrDemo) {
            tile.state = Tile.STATE_INACTIVE
            tile.label = "Buds Noise"
            tile.subtitle = "Disconnected"
        } else {
            tile.state = if (state.currentAncMode == AncMode.OFF) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
            tile.label = when {
                state.currentAncMode.isAnyAnc -> "ANC On"
                state.currentAncMode == AncMode.TRANSPARENCY -> "Ambient"
                else -> "Noise Off"
            }
            val l = if (state.leftBattery.isKnown) "L${state.leftBattery.level}%" else ""
            val r = if (state.rightBattery.isKnown) "R${state.rightBattery.level}%" else ""
            tile.subtitle = listOf(l, r).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { state.deviceName }
        }
        tile.updateTile()
    }
}
