package app.realmepods.companion.data

import app.realmepods.companion.protocol.AncMode
import app.realmepods.companion.protocol.AudioCodec
import app.realmepods.companion.protocol.BatteryCell
import app.realmepods.companion.protocol.CapabilityBitmap
import app.realmepods.companion.protocol.DualDeviceEntry
import app.realmepods.companion.protocol.EqPreset
import app.realmepods.companion.protocol.GestureBinding
import app.realmepods.companion.protocol.ModelCatalog
import app.realmepods.companion.protocol.RealmeModelProfile
import app.realmepods.companion.protocol.WearPartState

enum class ConnectionStatus {
    BLUETOOTH_OFF,
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

data class PairedDeviceSummary(
    val address: String,
    val name: String,
    val isLikelyRealme: Boolean
)

data class LogEntry(
    val timestampMs: Long,
    val direction: String, // "TX", "RX", "SYS"
    val message: String
)

data class BudsUiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val isDemoMode: Boolean = false,
    val deviceAddress: String? = null,
    val deviceName: String = "realme Buds Air6",
    val productIdHex: String? = null,
    val firmwareVersion: String? = null,
    val modelProfile: RealmeModelProfile = ModelCatalog.REALME_BUDS_AIR_6,
    val bitmap: CapabilityBitmap = CapabilityBitmap.UNKNOWN,

    // Battery (0 means unknown / not reported)
    val leftBattery: BatteryCell = BatteryCell(1, 0, false),
    val rightBattery: BatteryCell = BatteryCell(2, 0, false),
    val caseBattery: BatteryCell = BatteryCell(3, 0, false),

    // Wearing
    val leftWear: WearPartState? = null,
    val rightWear: WearPartState? = null,
    val caseWear: WearPartState? = null,
    val lastFallAlertMs: Long = 0L,

    // Listening / ANC
    val currentAncMode: AncMode = AncMode.OFF,
    val lastAncLevel: AncMode = AncMode.ANC_DEEP,
    val smartChosenLevel: AncMode? = null,
    val holdCycleMask: Int = 0b00001011, // Off (0) + Transparency (1) + ANC (3)
    val pendingStatusMessage: String? = null,

    // Feature switches
    val features: Map<Int, Boolean> = emptyMap(),

    // Audio / EQ / Bass
    val currentEqId: Int = 0,
    val customEqPresets: List<EqPreset> = emptyList(),
    val bassWaveLevel: Int = 0,
    val dynamicBassBands: Map<Int, Int> = emptyMap(), // 1=Low, 2=Mid, 3=High
    val spatialType: Int = 0, // 0=Off, 1=Fixed, 2=HeadTracking
    val currentCodec: AudioCodec? = null,
    val offeredCodecs: List<AudioCodec> = emptyList(),
    val alertVolume: Int? = null,
    val tapSensitivity: Int? = null,
    val tapSensitivityDefault: Int? = null,
    val volumeEnhancer: Boolean = false,

    // Gestures & Dual Connection
    val gestureBindings: List<GestureBinding> = emptyList(),
    val dualDevices: List<DualDeviceEntry> = emptyList(),
    val findBudsRinging: Boolean = false,
    val personalAncStored: Boolean = false,
    val fitTestStatus: Pair<Int?, Int?>? = null,

    // System & Logs
    val statusNote: String? = null,
    val pairedDevices: List<PairedDeviceSummary> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val allModels: List<RealmeModelProfile> = emptyList(),
    val liveAlertTriggerNonce: Int = 0,
    val liveAlertExpandedPreview: Boolean = false,
    val bottomSheetTriggerNonce: Int = 0
) {
    val isConnectedOrDemo: Boolean
        get() = connectionStatus == ConnectionStatus.CONNECTED || isDemoMode

    val listeningHeadline: String
        get() = when {
            !isConnectedOrDemo -> when (connectionStatus) {
                ConnectionStatus.BLUETOOTH_OFF -> "Bluetooth Off"
                ConnectionStatus.CONNECTING -> "Connecting…"
                else -> "Disconnected"
            }
            currentAncMode == AncMode.ANC_SMART && smartChosenLevel != null ->
                "Smart ANC · ${smartChosenLevel.shortLabel}"
            currentAncMode.isAncLevel -> "Noise Cancellation · ${currentAncMode.shortLabel}"
            else -> currentAncMode.label
        }

    fun isFeatureOn(featureId: Int): Boolean = features[featureId] == true

    fun findBinding(dev: Int, button: Int, act: Int): GestureBinding? =
        gestureBindings.firstOrNull { it.dev == dev && it.button == button && it.act == act }
}
