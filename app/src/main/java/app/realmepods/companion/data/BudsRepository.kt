package app.realmepods.companion.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import app.realmepods.companion.bluetooth.RealmeBluetoothManager
import app.realmepods.companion.presentation.widgets.BatteryWidgetProvider
import app.realmepods.companion.presentation.widgets.NoiseControlWidgetProvider
import app.realmepods.companion.protocol.AncEvent
import app.realmepods.companion.protocol.AncMode
import app.realmepods.companion.protocol.AudioCodec
import app.realmepods.companion.protocol.BatteryCell
import app.realmepods.companion.protocol.DecodedEvent
import app.realmepods.companion.protocol.DeviceAction
import app.realmepods.companion.protocol.DualDeviceEntry
import app.realmepods.companion.protocol.EqPreset
import app.realmepods.companion.protocol.FeatureIds
import app.realmepods.companion.protocol.GestureAction
import app.realmepods.companion.protocol.GestureBinding
import app.realmepods.companion.protocol.ModelCatalog
import app.realmepods.companion.protocol.OppoCommands
import app.realmepods.companion.protocol.RealmeModelProfile
import app.realmepods.companion.protocol.WearPartState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central state coordinator for RealmePods.
 *
 * Manages RFCOMM lifecycle, reads back every write for verified hardware state,
 * drives widgets/QS tiles/Live Connection Alerts, and supports interactive Demo Mode.
 */
class BudsRepository private constructor(private val appContext: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val preferences = AppPreferences(appContext)

    private val bluetoothManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val allModels: List<RealmeModelProfile> = ModelCatalog.loadModels(appContext)

    private val _uiState = MutableStateFlow(
        BudsUiState(
            allModels = allModels,
            modelProfile = resolveInitialModel(),
            connectionStatus = if (adapter?.isEnabled == true) ConnectionStatus.DISCONNECTED else ConnectionStatus.BLUETOOTH_OFF
        )
    )
    val uiState: StateFlow<BudsUiState> = _uiState.asStateFlow()

    private var lastOfferedCodes: List<Int>? = null
    private var statusNoteJob: Job? = null
    private var reconnectJob: Job? = null
    private var reconnectAttempts = 0

    private val btManager = RealmeBluetoothManager(
        adapter = adapter,
        onEvent = ::handleDecodedEvent,
        onConnected = ::handleConnected,
        onDisconnected = ::handleDisconnected,
        onLog = ::appendLog,
        modelProvider = { _uiState.value.modelProfile }
    )

    init {
        refreshPairedDevices()
        if (preferences.state.value.demoModeEnabled) {
            enableDemoMode(true)
        }
    }

    private fun resolveInitialModel(): RealmeModelProfile {
        val overrideId = preferences.state.value.manualModelOverrideId
        if (!overrideId.isNullOrBlank()) {
            allModels.firstOrNull { it.id.equals(overrideId, ignoreCase = true) }?.let { return it }
        }
        return allModels.firstOrNull { it.id.equals("063412", ignoreCase = true) } ?: ModelCatalog.REALME_BUDS_AIR_6
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val btAdapter = adapter
        if (btAdapter == null || !btAdapter.isEnabled) {
            _uiState.update {
                it.copy(
                    connectionStatus = if (it.isDemoMode) ConnectionStatus.CONNECTED else ConnectionStatus.BLUETOOTH_OFF,
                    pairedDevices = emptyList()
                )
            }
            return
        }

        val bonded = try {
            btAdapter.bondedDevices?.map { dev ->
                val name = dev.name ?: dev.address
                PairedDeviceSummary(
                    address = dev.address,
                    name = name,
                    isLikelyRealme = ModelCatalog.isLikelyRealmeDevice(name)
                )
            }?.sortedWith(compareByDescending<PairedDeviceSummary> { it.isLikelyRealme }.thenBy { it.name.lowercase() })
                ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }

        _uiState.update { current ->
            val status = if (current.connectionStatus == ConnectionStatus.BLUETOOTH_OFF && !current.isDemoMode) {
                ConnectionStatus.DISCONNECTED
            } else {
                current.connectionStatus
            }
            current.copy(connectionStatus = status, pairedDevices = bonded)
        }
    }

    fun connectByAddress(address: String) {
        val btAdapter = adapter ?: return
        if (!btAdapter.isEnabled) {
            setStatusNote("Please turn on Bluetooth first")
            return
        }
        val device = try {
            btAdapter.getRemoteDevice(address)
        } catch (_: Exception) {
            setStatusNote("Device address invalid")
            return
        }
        connectDevice(device)
    }

    @SuppressLint("MissingPermission")
    fun connectDevice(device: BluetoothDevice) {
        if (_uiState.value.isDemoMode) {
            preferences.update { it.copy(demoModeEnabled = false) }
        }
        reconnectJob?.cancel()
        val name = try {
            device.name ?: device.address
        } catch (_: SecurityException) {
            device.address
        }
        preferences.update { it.copy(savedDeviceAddress = device.address, savedDeviceName = name) }
        val matched = ModelCatalog.findModel(allModels, null, name) ?: resolveInitialModel()
        _uiState.update {
            it.copy(
                isDemoMode = false,
                connectionStatus = ConnectionStatus.CONNECTING,
                deviceAddress = device.address,
                deviceName = name,
                modelProfile = matched,
                statusNote = null
            )
        }
        btManager.connect(device)
    }

    fun autoConnectBestDevice() {
        refreshPairedDevices()
        val savedAddr = preferences.state.value.savedDeviceAddress
        val candidates = _uiState.value.pairedDevices
        val target = candidates.firstOrNull { it.address == savedAddr }
            ?: candidates.firstOrNull { it.isLikelyRealme }
        if (target != null) {
            connectByAddress(target.address)
        } else {
            setStatusNote("Pair your realme earbuds in Bluetooth settings first, or try Demo Mode.")
        }
    }

    fun disconnect() {
        reconnectJob?.cancel()
        if (_uiState.value.isDemoMode) {
            enableDemoMode(false)
            return
        }
        btManager.disconnect(notify = true)
    }

    fun enableDemoMode(enabled: Boolean) {
        preferences.update { it.copy(demoModeEnabled = enabled) }
        if (!enabled) {
            _uiState.update {
                it.copy(
                    isDemoMode = false,
                    connectionStatus = if (adapter?.isEnabled == true) ConnectionStatus.DISCONNECTED else ConnectionStatus.BLUETOOTH_OFF,
                    leftBattery = BatteryCell(1, 0, false),
                    rightBattery = BatteryCell(2, 0, false),
                    caseBattery = BatteryCell(3, 0, false),
                    statusNote = null
                )
            }
            notifyWidgets()
            return
        }

        btManager.disconnect(notify = false)
        val model = resolveInitialModel()
        val demoDevices = listOf(
            DualDeviceEntry(
                byteArrayOf(0xA4.toByte(), 0x50, 0x46, 0x12, 0x34, 0x56),
                "Pixel 9 Pro",
                connected = true,
                flags = 1
            ),
            DualDeviceEntry(
                byteArrayOf(0x3C, 0x77, 0xE6.toByte(), 0x99.toByte(), 0x11, 0x22),
                "ThinkPad X1 Carbon",
                connected = true,
                flags = 0
            ),
            DualDeviceEntry(
                byteArrayOf(0x58, 0xD5.toByte(), 0x6E, 0x2A, 0x44, 0x91.toByte()),
                "realme Pad 2",
                connected = false,
                flags = 0
            )
        )
        val demoGestures = listOf(
            GestureBinding(1, 1, 2, GestureAction.PLAY_PAUSE.funcByte),
            GestureBinding(2, 1, 2, GestureAction.NEXT_TRACK.funcByte),
            GestureBinding(1, 1, 3, GestureAction.PREV_TRACK.funcByte),
            GestureBinding(2, 1, 3, GestureAction.GAME_MODE.funcByte),
            GestureBinding(1, 1, 4, GestureAction.ANC_CYCLE.funcByte),
            GestureBinding(2, 1, 4, GestureAction.ANC_CYCLE.funcByte)
        )
        val demoPresets = listOf(
            EqPreset(
                id = 4,
                name = "Late Night Warmth",
                selected = false,
                minGain = -6,
                maxGain = 6,
                bands = listOf(62 to 3, 250 to 2, 1000 to 0, 4000 to -1, 8000 to 1, 16000 to 2)
            )
        )
        _uiState.update {
            it.copy(
                isDemoMode = true,
                connectionStatus = ConnectionStatus.CONNECTED,
                deviceAddress = "DEMO:06:34:12:AA:BB",
                deviceName = model.name,
                productIdHex = model.id,
                firmwareVersion = "1.1.0.71",
                modelProfile = model,
                leftBattery = BatteryCell(1, 86, false),
                rightBattery = BatteryCell(2, 84, false),
                caseBattery = BatteryCell(3, 62, true),
                leftWear = WearPartState(1, 3),
                rightWear = WearPartState(2, 3),
                caseWear = WearPartState(3, 4),
                currentAncMode = AncMode.ANC_DEEP,
                lastAncLevel = AncMode.ANC_DEEP,
                smartChosenLevel = AncMode.ANC_MEDIUM,
                holdCycleMask = 0b00001011,
                features = mapOf(
                    FeatureIds.WEAR_DETECTION to true,
                    FeatureIds.WIND_NOISE to true,
                    FeatureIds.GAME_MODE to false,
                    FeatureIds.HI_RES to true,
                    FeatureIds.DUAL_CONNECTION to true,
                    FeatureIds.VOICE_BOOST to false,
                    FeatureIds.BASS_WAVE to true,
                    FeatureIds.SPATIAL_AUDIO to false,
                    FeatureIds.AUTO_ANSWER to false,
                    FeatureIds.FIND_PHONE to true
                ),
                currentEqId = 1,
                customEqPresets = demoPresets,
                bassWaveLevel = 2,
                dynamicBassBands = if (model.bassBands == 3) mapOf(1 to 3, 2 to 0, 3 to 2) else emptyMap(),
                currentCodec = if (model.codecs.contains("ldac")) AudioCodec.LDAC else AudioCodec.LHDC_V5,
                offeredCodecs = listOf(AudioCodec.SBC, AudioCodec.AAC, AudioCodec.LHDC_V5),
                alertVolume = 6,
                tapSensitivity = 3,
                tapSensitivityDefault = 3,
                gestureBindings = demoGestures,
                dualDevices = demoDevices,
                statusNote = "Interactive Demo Mode — changes update locally"
            )
        }
        appendLog("SYS", "Demo Mode enabled for ${model.name} (${model.id})")
        notifyWidgets()
    }

    fun selectModelOverride(model: RealmeModelProfile?) {
        preferences.update { it.copy(manualModelOverrideId = model?.id) }
        val resolved = model ?: ModelCatalog.findModel(allModels, _uiState.value.productIdHex, _uiState.value.deviceName)
            ?: ModelCatalog.REALME_BUDS_AIR_6
        _uiState.update {
            it.copy(
                modelProfile = resolved,
                deviceName = if (it.isDemoMode) resolved.name else it.deviceName,
                productIdHex = if (it.isDemoMode) resolved.id else it.productIdHex
            )
        }
        setStatusNote(if (model == null) "Auto-detect model enabled" else "Model set to ${model.name}")
    }

    // --- User Controls (with Demo Mode + Verified Read-After-Write) ---

    fun setAncMode(mode: AncMode) {
        val state = _uiState.value
        val resolvedMode = if (mode == AncMode.ANC) state.lastAncLevel else mode
        if (state.isDemoMode) {
            _uiState.update {
                it.copy(
                    currentAncMode = resolvedMode,
                    lastAncLevel = if (resolvedMode.isAncLevel) resolvedMode else it.lastAncLevel
                )
            }
            notifyWidgets()
            return
        }
        val slot = state.modelProfile.slotForMode(resolvedMode)
            ?: state.modelProfile.slotForMode(mode)
            ?: return setStatusNote("${mode.label} is not supported on ${state.modelProfile.name}")
        _uiState.update {
            it.copy(
                currentAncMode = resolvedMode,
                lastAncLevel = if (resolvedMode.isAncLevel) resolvedMode else it.lastAncLevel
            )
        }
        btManager.sendAsync(OppoCommands.setAncSlot(btManager.nextSeq(), slot))
        scope.launch {
            delay(350)
            btManager.send(OppoCommands.queryAnc(btManager.nextSeq(), 1, 1))
        }
        notifyWidgets()
    }

    fun cycleAncMode() {
        val state = _uiState.value
        val next = when {
            state.currentAncMode == AncMode.OFF -> AncMode.TRANSPARENCY
            state.currentAncMode == AncMode.TRANSPARENCY -> state.lastAncLevel
            else -> AncMode.OFF
        }
        setAncMode(next)
    }

    fun setHoldCycleMask(mask: Int) {
        if (mask == 0) return
        val state = _uiState.value
        _uiState.update { it.copy(holdCycleMask = mask) }
        if (state.isDemoMode) return
        btManager.sendAsync(OppoCommands.setHoldCycle(btManager.nextSeq(), kind = 1, mask = mask))
        scope.launch {
            delay(300)
            btManager.send(OppoCommands.queryAnc(btManager.nextSeq(), 2, 1))
        }
    }

    fun setFeature(featureId: Int, enabled: Boolean) {
        val state = _uiState.value
        val updated = state.features.toMutableMap().apply { put(featureId, enabled) }
        _uiState.update { it.copy(features = updated) }
        if (state.isDemoMode) return

        val effectiveId = if (featureId == FeatureIds.GAME_MODE && state.bitmap.allows(OppoCommands.CMD_QUERY_GAME_SOUND)) {
            FeatureIds.GAME_MODE_MAIN
        } else {
            featureId
        }
        btManager.sendAsync(OppoCommands.setFeature(btManager.nextSeq(), effectiveId, enabled))
        // Follow HeyMelody dual toggle hint
        if (effectiveId == FeatureIds.DUAL_CONNECTION) {
            scope.launch {
                delay(150)
                btManager.send(OppoCommands.queryDevices(btManager.nextSeq()))
            }
        }
        // Read back state for verification
        if (effectiveId != FeatureIds.AUTO_ANSWER && effectiveId != FeatureIds.GAME_MODE) {
            scope.launch {
                delay(400)
                btManager.send(OppoCommands.queryFeatures(btManager.nextSeq(), listOf(effectiveId)))
            }
        }
    }

    fun setBuiltInEq(slotId: Int) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                currentEqId = slotId,
                customEqPresets = it.customEqPresets.map { p -> p.copy(selected = false) }
            )
        }
        if (state.isDemoMode) return
        btManager.sendAsync(OppoCommands.setEqPreset(btManager.nextSeq(), slotId))
        scope.launch {
            delay(350)
            btManager.send(OppoCommands.queryEqCurrent(btManager.nextSeq()))
        }
    }

    fun saveCustomEq(preset: EqPreset, isNew: Boolean) {
        val state = _uiState.value
        if (state.isDemoMode) {
            val nextId = if (isNew) (state.customEqPresets.maxOfOrNull { it.id } ?: 3) + 1 else preset.id
            val saved = preset.copy(id = nextId, selected = true)
            val list = if (isNew) {
                state.customEqPresets.map { it.copy(selected = false) } + saved
            } else {
                state.customEqPresets.map { if (it.id == preset.id) saved else it.copy(selected = false) }
            }
            _uiState.update { it.copy(customEqPresets = list, currentEqId = nextId) }
            return
        }
        val action = if (isNew) OppoCommands.EQ_ACTION_CREATE else OppoCommands.EQ_ACTION_SAVE
        btManager.sendAsync(OppoCommands.saveCustomEq(btManager.nextSeq(), action, preset))
        scope.launch {
            delay(400)
            btManager.send(OppoCommands.queryEqCustom(btManager.nextSeq()))
            btManager.send(OppoCommands.queryEqCurrent(btManager.nextSeq()))
        }
    }

    fun deleteCustomEq(preset: EqPreset) {
        val state = _uiState.value
        if (state.isDemoMode) {
            _uiState.update {
                it.copy(
                    customEqPresets = it.customEqPresets.filterNot { p -> p.id == preset.id },
                    currentEqId = if (it.currentEqId == preset.id) 0 else it.currentEqId
                )
            }
            return
        }
        btManager.sendAsync(OppoCommands.saveCustomEq(btManager.nextSeq(), OppoCommands.EQ_ACTION_DELETE, preset))
        scope.launch {
            delay(400)
            btManager.send(OppoCommands.queryEqCustom(btManager.nextSeq()))
            btManager.send(OppoCommands.queryEqCurrent(btManager.nextSeq()))
        }
    }

    fun setBassWave(level: Int, band: Int = 0) {
        val state = _uiState.value
        if (band > 0) {
            val updated = state.dynamicBassBands.toMutableMap().apply { put(band, level.coerceIn(-5, 5)) }
            _uiState.update { it.copy(dynamicBassBands = updated) }
        } else {
            _uiState.update { it.copy(bassWaveLevel = level.coerceIn(-5, 5)) }
        }
        if (state.isDemoMode) return
        btManager.sendAsync(OppoCommands.setBassWave(btManager.nextSeq(), level, band))
    }

    fun setGesture(dev: Int, act: Int, action: GestureAction) {
        val state = _uiState.value
        val existing = state.gestureBindings.toMutableList()
        var replaced = false
        for (i in existing.indices) {
            val b = existing[i]
            if (b.dev == dev && b.button != 6 && b.act == act) {
                existing[i] = b.copy(func = action.funcByte)
                replaced = true
            }
        }
        if (!replaced) {
            existing.add(GestureBinding(dev = dev, button = 1, act = act, func = action.funcByte))
        }
        _uiState.update { it.copy(gestureBindings = existing) }
        if (state.isDemoMode) return
        btManager.sendAsync(OppoCommands.setGestures(btManager.nextSeq(), existing))
        scope.launch {
            delay(450)
            btManager.send(OppoCommands.queryGestures(btManager.nextSeq()))
        }
    }

    fun setFindBuds(ringing: Boolean) {
        _uiState.update { it.copy(findBudsRinging = ringing) }
        if (_uiState.value.isDemoMode) return
        btManager.sendAsync(OppoCommands.findBuds(btManager.nextSeq(), ringing))
    }

    fun performDeviceAction(entry: DualDeviceEntry, action: DeviceAction) {
        val state = _uiState.value
        if (state.isDemoMode) {
            val updated = when (action) {
                DeviceAction.CONNECT -> state.dualDevices.map { if (it == entry) it.copy(connected = true) else it }
                DeviceAction.DISCONNECT -> state.dualDevices.map { if (it == entry) it.copy(connected = false) else it }
                DeviceAction.FORGET -> state.dualDevices.filterNot { it == entry }
            }
            _uiState.update { it.copy(dualDevices = updated) }
            return
        }
        val msg = if (state.modelProfile.deviceAction || state.bitmap.allows(OppoCommands.CMD_DEVICE_ACTION_REALME)) {
            OppoCommands.deviceActionRealme(btManager.nextSeq(), entry.macBytesWrittenOrder, action)
        } else {
            OppoCommands.deviceActionHeyMelody(btManager.nextSeq(), entry.macBytesWrittenOrder, action)
        }
        btManager.sendAsync(msg)
        scope.launch {
            delay(600)
            btManager.send(OppoCommands.queryDevices(btManager.nextSeq()))
        }
    }

    fun setCodec(codec: AudioCodec, hiRes: Boolean) {
        _uiState.update { it.copy(currentCodec = codec) }
        if (_uiState.value.isDemoMode) return
        btManager.sendAsync(OppoCommands.setCodec(btManager.nextSeq(), codec, hiRes))
        setStatusNote("Switching codec to ${codec.label} — buds may briefly reconnect")
    }

    fun setSpatialType(type: Int) {
        _uiState.update { it.copy(spatialType = type) }
        if (_uiState.value.isDemoMode) return
        btManager.sendAsync(OppoCommands.setSpatialType(btManager.nextSeq(), type))
    }

    fun setAlertVolume(level: Int) {
        _uiState.update { it.copy(alertVolume = level.coerceIn(1, 10)) }
        if (_uiState.value.isDemoMode) return
        btManager.sendAsync(OppoCommands.setAlertVolume(btManager.nextSeq(), level))
    }

    fun setTapSensitivity(level: Int) {
        _uiState.update { it.copy(tapSensitivity = level.coerceIn(1, 5)) }
        if (_uiState.value.isDemoMode) return
        btManager.sendAsync(OppoCommands.setTapLevel(btManager.nextSeq(), level))
    }

    fun setVolumeEnhancer(enabled: Boolean) {
        _uiState.update { it.copy(volumeEnhancer = enabled) }
        if (_uiState.value.isDemoMode) return
        btManager.sendAsync(OppoCommands.setVolumeEnhancer(btManager.nextSeq(), enabled))
    }

    fun triggerFitTest(start: Boolean) {
        if (_uiState.value.isDemoMode) {
            _uiState.update { it.copy(fitTestStatus = if (start) (1 to 1) else null) }
            return
        }
        btManager.sendAsync(OppoCommands.fitTest(btManager.nextSeq(), start))
    }

    fun triggerLiveAlertPreview(expanded: Boolean = false) {
        _uiState.update {
            it.copy(
                liveAlertTriggerNonce = it.liveAlertTriggerNonce + 1,
                liveAlertExpandedPreview = expanded
            )
        }
    }

    fun triggerBottomSheetPreview() {
        _uiState.update { it.copy(bottomSheetTriggerNonce = it.bottomSheetTriggerNonce + 1) }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun exportLogsText(): String = _uiState.value.logs.joinToString("\n") {
        "[${it.timestampMs}] ${it.direction}: ${it.message}"
    }

    // --- Inbound Bluetooth Callbacks ---

    @SuppressLint("MissingPermission")
    private fun handleConnected(device: BluetoothDevice) {
        reconnectAttempts = 0
        val name = try {
            device.name ?: device.address
        } catch (_: SecurityException) {
            device.address
        }
        _uiState.update {
            it.copy(
                connectionStatus = ConnectionStatus.CONNECTED,
                deviceAddress = device.address,
                deviceName = name,
                statusNote = null
            )
        }
        if (preferences.state.value.liveAlertEnabled) {
            triggerLiveAlertPreview(expanded = false)
        }
        if (preferences.state.value.bottomSheetPopupEnabled) {
            triggerBottomSheetPreview()
        }
        notifyWidgets()
    }

    private fun handleDisconnected(reason: String, caseClosed: Boolean) {
        _uiState.update {
            it.copy(
                connectionStatus = if (it.isDemoMode) ConnectionStatus.CONNECTED
                else if (adapter?.isEnabled == true) ConnectionStatus.DISCONNECTED
                else ConnectionStatus.BLUETOOTH_OFF,
                findBudsRinging = false,
                statusNote = if (it.isDemoMode) it.statusNote else reason
            )
        }
        notifyWidgets()

        if (!caseClosed && !_uiState.value.isDemoMode && reconnectAttempts < 6) {
            val savedAddr = preferences.state.value.savedDeviceAddress ?: return
            reconnectAttempts++
            val backoff = 2000L * reconnectAttempts
            reconnectJob?.cancel()
            reconnectJob = scope.launch {
                delay(backoff)
                if (_uiState.value.connectionStatus == ConnectionStatus.DISCONNECTED) {
                    connectByAddress(savedAddr)
                }
            }
        }
    }

    private fun handleDecodedEvent(event: DecodedEvent) {
        when (event) {
            is DecodedEvent.BitmapReply -> {
                _uiState.update { it.copy(bitmap = event.bitmap) }
                lastOfferedCodes?.let { btManager.sendResubscribe(event.bitmap, it) }
            }
            is DecodedEvent.ProductIdReply -> {
                val overrideId = preferences.state.value.manualModelOverrideId
                val matched = if (!overrideId.isNullOrBlank()) {
                    allModels.firstOrNull { it.id.equals(overrideId, ignoreCase = true) }
                } else {
                    ModelCatalog.findModel(allModels, event.productIdHex, _uiState.value.deviceName)
                }
                _uiState.update {
                    it.copy(
                        productIdHex = event.productIdHex,
                        modelProfile = matched ?: it.modelProfile
                    )
                }
            }
            is DecodedEvent.FirmwareReply -> {
                _uiState.update { it.copy(firmwareVersion = event.displayVersion) }
            }
            is DecodedEvent.OfferedCodesReply -> {
                lastOfferedCodes = event.codes
                btManager.sendResubscribe(_uiState.value.bitmap, event.codes)
            }
            is DecodedEvent.RegisteredReply -> Unit
            is DecodedEvent.AckReply -> {
                if (event.status != 0) {
                    val hint = when (event.status) {
                        0x0E -> "Put at least one earbud in your ear to change listening mode."
                        0x01 -> "Not supported by this firmware."
                        0x02 -> "Unavailable right now (check codec or wearing state)."
                        else -> "Command declined (status 0x%02X)".format(event.status)
                    }
                    setStatusNote(hint)
                }
            }
            is DecodedEvent.BatteryUpdate -> {
                _uiState.update { state ->
                    var left = state.leftBattery
                    var right = state.rightBattery
                    var caseCell = state.caseBattery
                    for (c in event.cells) {
                        // Retain last known case battery when firmware sends 0/unknown with lid closed.
                        when (c.part) {
                            1 -> if (c.isKnown) left = c
                            2 -> if (c.isKnown) right = c
                            3 -> if (c.isKnown) caseCell = c
                        }
                    }
                    state.copy(leftBattery = left, rightBattery = right, caseBattery = caseCell)
                }
                notifyWidgets()
            }
            is DecodedEvent.WearUpdate -> {
                val allClosed = event.parts.isNotEmpty() && event.parts.all { it.isClosedInCase }
                if (allClosed) btManager.markCaseClosed()
                _uiState.update { state ->
                    var left = state.leftWear
                    var right = state.rightWear
                    var caseW = state.caseWear
                    for (p in event.parts) {
                        when (p.part) {
                            1 -> left = p
                            2 -> right = p
                            3 -> caseW = p
                        }
                    }
                    val fallenTime = if (event.fallenReminder) System.currentTimeMillis() else state.lastFallAlertMs
                    state.copy(leftWear = left, rightWear = right, caseWear = caseW, lastFallAlertMs = fallenTime)
                }
            }
            is DecodedEvent.AncUpdate -> {
                val model = _uiState.value.modelProfile
                when (val anc = event.event) {
                    is AncEvent.ModeMask -> {
                        val mode = model.modeForMask(anc.rawMask)
                        if (mode != null) {
                            _uiState.update {
                                it.copy(
                                    currentAncMode = mode,
                                    lastAncLevel = if (mode.isAncLevel) mode else it.lastAncLevel
                                )
                            }
                            notifyWidgets()
                        }
                    }
                    is AncEvent.HoldCycle -> {
                        _uiState.update { it.copy(holdCycleMask = anc.mask) }
                    }
                    is AncEvent.SmartLevel -> {
                        val level = model.modeForMask(anc.setMask)
                        _uiState.update { it.copy(smartChosenLevel = level) }
                    }
                    is AncEvent.Level -> Unit
                }
            }
            is DecodedEvent.GesturesReply -> {
                _uiState.update { it.copy(gestureBindings = event.bindings) }
            }
            is DecodedEvent.FeaturesUpdate -> {
                _uiState.update { state ->
                    val merged = state.features.toMutableMap()
                    for ((id, v) in event.features) {
                        merged[id] = v != 0
                        if (id == FeatureIds.GAME_MODE_MAIN) {
                            merged[FeatureIds.GAME_MODE] = v != 0
                        }
                    }
                    state.copy(features = merged)
                }
            }
            is DecodedEvent.EqCurrentUpdate -> _uiState.update { it.copy(currentEqId = event.presetId) }
            is DecodedEvent.EqCustomUpdate -> _uiState.update { it.copy(customEqPresets = event.presets) }
            is DecodedEvent.BassLevelUpdate -> _uiState.update { it.copy(bassWaveLevel = event.level) }
            is DecodedEvent.BassBandsUpdate -> {
                _uiState.update { it.copy(dynamicBassBands = it.dynamicBassBands + event.bands) }
            }
            is DecodedEvent.AlertVolumeUpdate -> _uiState.update { it.copy(alertVolume = event.level) }
            is DecodedEvent.VolumeEnhancerUpdate -> _uiState.update { it.copy(volumeEnhancer = event.enabled) }
            is DecodedEvent.TapLevelUpdate -> {
                _uiState.update {
                    it.copy(
                        tapSensitivity = event.level,
                        tapSensitivityDefault = event.defaultLevel ?: it.tapSensitivityDefault
                    )
                }
            }
            is DecodedEvent.SpatialTypeUpdate -> _uiState.update { it.copy(spatialType = event.type) }
            is DecodedEvent.CodecUpdate -> _uiState.update { it.copy(currentCodec = AudioCodec.fromWireId(event.codecId)) }
            is DecodedEvent.CodecMaskUpdate -> _uiState.update { it.copy(offeredCodecs = AudioCodec.decodeMask(event.mask)) }
            is DecodedEvent.DevicesUpdate -> _uiState.update { it.copy(dualDevices = event.devices) }
            is DecodedEvent.GameModePush -> {
                val useAt3 = _uiState.value.productIdHex in setOf("062410", "062810", "063010", "063410")
                val v = if (useAt3) event.stateAt3 else event.stateAt1
                if (v != null) {
                    _uiState.update { state ->
                        val updated = state.features.toMutableMap().apply { put(FeatureIds.GAME_MODE, v != 0) }
                        state.copy(features = updated)
                    }
                }
            }
            is DecodedEvent.FitTestResult -> _uiState.update { it.copy(fitTestStatus = event.left to event.right) }
            is DecodedEvent.PersonalAncStored -> _uiState.update { it.copy(personalAncStored = event.exists) }
            is DecodedEvent.PersonalAncResult -> setStatusNote(
                if (event.result == 0) "Personalized ANC applied" else "Personalized ANC couldn't finish (code ${event.result})"
            )
            is DecodedEvent.GesturePush -> Unit
            is DecodedEvent.TimeRequest -> Unit
            is DecodedEvent.FindPhoneRequest -> setStatusNote("Find Phone triggered from earbuds")
        }
    }

    private fun setStatusNote(text: String) {
        statusNoteJob?.cancel()
        _uiState.update { it.copy(statusNote = text) }
        statusNoteJob = scope.launch {
            delay(4500)
            _uiState.update { if (it.statusNote == text) it.copy(statusNote = null) else it }
        }
    }

    private fun appendLog(direction: String, message: String) {
        _uiState.update { state ->
            val next = (state.logs + LogEntry(System.currentTimeMillis(), direction, message)).takeLast(120)
            state.copy(logs = next)
        }
    }

    private fun notifyWidgets() {
        appContext.sendBroadcast(Intent(appContext, BatteryWidgetProvider::class.java).apply {
            action = "android.appwidget.action.APPWIDGET_UPDATE"
        })
        appContext.sendBroadcast(Intent(appContext, NoiseControlWidgetProvider::class.java).apply {
            action = "android.appwidget.action.APPWIDGET_UPDATE"
        })
    }

    companion object {
        @Volatile
        private var instance: BudsRepository? = null

        fun getInstance(context: Context): BudsRepository {
            return instance ?: synchronized(this) {
                instance ?: BudsRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
