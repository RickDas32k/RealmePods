package app.realmepods.companion.presentation.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.realmepods.companion.data.AccentTheme
import app.realmepods.companion.data.BudsUiState
import app.realmepods.companion.data.UserPreferences
import app.realmepods.companion.presentation.components.GlassCard
import app.realmepods.companion.presentation.components.GlassLinkRow
import app.realmepods.companion.presentation.components.GlassRowDivider
import app.realmepods.companion.presentation.components.GlassSectionHeader
import app.realmepods.companion.presentation.components.GlassToggleRow
import app.realmepods.companion.presentation.components.GlassTopBar
import app.realmepods.companion.presentation.theme.LocalAccentColor
import app.realmepods.companion.presentation.theme.RealmeColors
import app.realmepods.companion.protocol.AncMode
import app.realmepods.companion.protocol.AudioCodec
import app.realmepods.companion.protocol.DeviceAction
import app.realmepods.companion.protocol.DualDeviceEntry
import app.realmepods.companion.protocol.EqPreset
import app.realmepods.companion.protocol.FeatureIds
import app.realmepods.companion.protocol.GestureAction
import app.realmepods.companion.protocol.GestureType
import app.realmepods.companion.protocol.RealmeModelProfile

// ===================== NOISE SETTINGS =====================

@Composable
fun NoiseSettingsScreen(
    state: BudsUiState,
    onBack: () -> Unit,
    onSelectAncMode: (AncMode) -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit
) {
    val accent = LocalAccentColor.current
    val model = state.modelProfile
    val levels = model.ancLevels.ifEmpty {
        listOf(AncMode.ANC_DEEP, AncMode.ANC_MEDIUM, AncMode.ANC_LIGHT)
    }

    ScreenShell(title = "Noise Control", onBack = onBack) {
        item {
            GlassSectionHeader("Active Noise Cancellation Mode")
            GlassCard {
                levels.forEachIndexed { idx, mode ->
                    if (idx > 0) GlassRowDivider()
                    val selected = state.currentAncMode == mode
                    val subtitle = when (mode) {
                        AncMode.ANC_DEEP -> "Maximum reduction (up to 50dB) for flights & traffic"
                        AncMode.ANC_MEDIUM -> "Balanced reduction for offices and cafés"
                        AncMode.ANC_LIGHT -> "Gentle reduction for quiet rooms"
                        AncMode.ANC_SMART -> state.smartChosenLevel?.let { "Auto-adapting · Currently ${it.shortLabel}" }
                            ?: "Automatically adapts to surrounding noise"
                        else -> null
                    }
                    SelectableRow(
                        title = mode.label,
                        subtitle = subtitle,
                        selected = selected,
                        accent = accent,
                        onClick = { onSelectAncMode(mode) }
                    )
                }
            }
        }
        if (model.windMode || model.personalAnc) {
            item {
                GlassSectionHeader("Environment")
                GlassCard {
                    if (model.windMode) {
                        GlassToggleRow(
                            title = "Wind Noise Reduction",
                            subtitle = "Minimizes wind rumble during outdoor listening.",
                            checked = state.isFeatureOn(FeatureIds.WIND_NOISE),
                            onCheckedChange = { onToggleFeature(FeatureIds.WIND_NOISE, it) }
                        )
                    }
                    if (model.windMode && model.personalAnc) GlassRowDivider()
                    if (model.personalAnc) {
                        GlassToggleRow(
                            title = "Personalized ANC",
                            subtitle = if (state.personalAncStored) "Custom ear-canal profile active" else "Adaptive fit tuning",
                            checked = state.isFeatureOn(FeatureIds.PERSONAL_ANC),
                            onCheckedChange = { onToggleFeature(FeatureIds.PERSONAL_ANC, it) }
                        )
                    }
                }
            }
        }
    }
}

// ===================== TOUCH CONTROLS =====================

@Composable
fun TouchControlsScreen(
    state: BudsUiState,
    onBack: () -> Unit,
    onSetGesture: (dev: Int, act: Int, action: GestureAction) -> Unit,
    onSetHoldCycleMask: (Int) -> Unit
) {
    val accent = LocalAccentColor.current
    val model = state.modelProfile
    var pickerTarget by remember { mutableStateOf<Triple<String, Int, Pair<Int, List<GestureAction>>>?>(null) }

    ScreenShell(title = "Touch Controls", onBack = onBack) {
        item {
            GlassSectionHeader("Left Earbud")
            GlassCard {
                model.gestureRows.forEachIndexed { i, row ->
                    if (i > 0) GlassRowDivider()
                    val options = if (row.type == GestureType.PRESS_AND_HOLD) model.holdActions else row.allowedActions
                    val current = state.findBinding(1, 1, row.type.actByte)?.let { GestureAction.fromFuncByte(it.func) }
                        ?: GestureAction.NONE
                    GlassLinkRow(
                        title = row.type.label,
                        value = current.shortLabel,
                        onClick = { pickerTarget = Triple("Left · ${row.type.label}", 1, row.type.actByte to options) }
                    )
                }
            }
        }

        item {
            GlassSectionHeader("Right Earbud")
            GlassCard {
                model.gestureRows.forEachIndexed { i, row ->
                    if (i > 0) GlassRowDivider()
                    val options = if (row.type == GestureType.PRESS_AND_HOLD) model.holdActions else row.allowedActions
                    val current = state.findBinding(2, 1, row.type.actByte)?.let { GestureAction.fromFuncByte(it.func) }
                        ?: GestureAction.NONE
                    GlassLinkRow(
                        title = row.type.label,
                        value = current.shortLabel,
                        onClick = { pickerTarget = Triple("Right · ${row.type.label}", 2, row.type.actByte to options) }
                    )
                }
            }
        }

        if (model.hasAnc) {
            item {
                GlassSectionHeader("Press & Hold Noise Cycle")
                GlassCard {
                    val modes = listOf(
                        AncMode.OFF to (model.slotForMode(AncMode.OFF) ?: 0),
                        AncMode.TRANSPARENCY to (model.slotForMode(AncMode.TRANSPARENCY) ?: 1),
                        AncMode.ANC to (model.slotForMode(AncMode.ANC) ?: 3)
                    )
                    modes.forEachIndexed { idx, (mode, slot) ->
                        if (idx > 0) GlassRowDivider()
                        val bit = 1 shl slot
                        val checked = (state.holdCycleMask and bit) != 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = if (checked) state.holdCycleMask and bit.inv() else state.holdCycleMask or bit
                                    if (Integer.bitCount(next) >= model.minHoldSelected.coerceAtLeast(1)) {
                                        onSetHoldCycleMask(next)
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isNowChecked ->
                                    val next = if (isNowChecked) state.holdCycleMask or bit else state.holdCycleMask and bit.inv()
                                    if (Integer.bitCount(next) >= model.minHoldSelected.coerceAtLeast(1)) {
                                        onSetHoldCycleMask(next)
                                    }
                                }
                            )
                        }
                    }
                }
                Text(
                    text = "Select at least ${model.minHoldSelected} modes to cycle when holding an earbud stem.",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }
    }

    pickerTarget?.let { (title, dev, pair) ->
        val (actByte, options) = pair
        AlertDialog(
            onDismissRequest = { pickerTarget = null },
            containerColor = Color(0xFF1C1C22),
            title = { Text(title, color = RealmeColors.TextPrimary) },
            text = {
                Column {
                    options.forEach { action ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSetGesture(dev, actByte, action)
                                    pickerTarget = null
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(action.label, color = RealmeColors.TextPrimary, modifier = Modifier.weight(1f))
                            val isCurr = state.findBinding(dev, 1, actByte)?.func == action.funcByte
                            if (isCurr) Icon(Icons.Rounded.Check, contentDescription = null, tint = accent)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerTarget = null }) { Text("Close") }
            }
        )
    }
}

// ===================== EQUALIZER & DYNAMIC BASS =====================

@Composable
fun EqualizerScreen(
    state: BudsUiState,
    onBack: () -> Unit,
    onSelectBuiltIn: (Int) -> Unit,
    onSaveCustom: (EqPreset, Boolean) -> Unit,
    onDeleteCustom: (EqPreset) -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit,
    onSetBassWave: (level: Int, band: Int) -> Unit
) {
    val accent = LocalAccentColor.current
    val model = state.modelProfile
    var showCreateDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("My Sound") }
    var draftBands by remember(state.customEqPresets) {
        val selected = state.customEqPresets.firstOrNull { it.selected }
        mutableStateOf(
            selected?.bands ?: model.customEqBands.map { it to 0 }
        )
    }

    ScreenShell(title = "Equalizer", onBack = onBack) {
        item {
            GlassSectionHeader("Built-in Presets")
            GlassCard {
                model.eqPresets.forEachIndexed { idx, preset ->
                    if (idx > 0) GlassRowDivider()
                    val isSelected = state.customEqPresets.none { it.selected } && state.currentEqId == preset.slot
                    SelectableRow(
                        title = preset.name,
                        subtitle = preset.description,
                        selected = isSelected,
                        accent = accent,
                        onClick = { onSelectBuiltIn(preset.slot) }
                    )
                }
            }
        }

        if (model.bassEngine || model.bassBands == 3) {
            item {
                GlassSectionHeader("Dynamic Bass Engine")
                GlassCard(contentPadding = 16.dp) {
                    GlassToggleRow(
                        title = "Enable Dynamic Bass",
                        subtitle = "Boosts punch and sub-bass dynamically by volume.",
                        checked = state.isFeatureOn(FeatureIds.BASS_WAVE),
                        onCheckedChange = { onToggleFeature(FeatureIds.BASS_WAVE, it) }
                    )
                    if (model.bassBands == 3) {
                        listOf(1 to "Low", 2 to "Mid", 3 to "High").forEach { (bandId, label) ->
                            val value = state.dynamicBassBands[bandId] ?: 0
                            Spacer(Modifier.height(6.dp))
                            SliderRow(
                                label = "$label Band",
                                valueText = formatSigned(value),
                                value = value.toFloat(),
                                range = -5f..5f,
                                steps = 9,
                                accent = accent,
                                onValueChange = { onSetBassWave(it.toInt(), bandId) }
                            )
                        }
                    } else {
                        Spacer(Modifier.height(6.dp))
                        SliderRow(
                            label = "Bass Intensity",
                            valueText = formatSigned(state.bassWaveLevel),
                            value = state.bassWaveLevel.toFloat(),
                            range = -5f..5f,
                            steps = 9,
                            accent = accent,
                            onValueChange = { onSetBassWave(it.toInt(), 0) }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Custom Presets", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }

            if (state.customEqPresets.isNotEmpty()) {
                GlassCard {
                    state.customEqPresets.forEachIndexed { idx, preset ->
                        if (idx > 0) GlassRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    draftBands = preset.bands
                                    onSaveCustom(preset.copy(selected = true), false)
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    preset.bands.joinToString(" · ") { formatSigned(it.second) },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (preset.selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = accent)
                                Spacer(Modifier.width(4.dp))
                            }
                            IconButton(onClick = { onDeleteCustom(preset) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = RealmeColors.TextSecondary)
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassSectionHeader("6-Band Custom Curve")
            GlassCard(contentPadding = 16.dp) {
                draftBands.forEachIndexed { index, (freq, gain) ->
                    val label = if (freq >= 1000) "${freq / 1000} kHz" else "$freq Hz"
                    SliderRow(
                        label = label,
                        valueText = "${formatSigned(gain)} dB",
                        value = gain.toFloat(),
                        range = -6f..6f,
                        steps = 11,
                        accent = accent,
                        onValueChange = { newVal ->
                            val updated = draftBands.toMutableList()
                            updated[index] = freq to newVal.toInt()
                            draftBands = updated
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                val activeCustom = state.customEqPresets.firstOrNull { it.selected }
                Button(
                    onClick = {
                        if (activeCustom != null) {
                            onSaveCustom(activeCustom.copy(bands = draftBands), false)
                        } else {
                            showCreateDialog = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (activeCustom != null) "Apply to ${activeCustom.name}" else "Save as Custom Preset")
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = Color(0xFF1C1C22),
            title = { Text("New Custom Preset") },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it.take(20) },
                    label = { Text("Preset name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newPresetName.trim().ifEmpty { "Custom EQ" }
                    onSaveCustom(EqPreset(0, trimmed, true, -6, 6, draftBands), true)
                    showCreateDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// ===================== AUDIO SETTINGS =====================

@Composable
fun AudioSettingsScreen(
    state: BudsUiState,
    onBack: () -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit,
    onSetSpatialType: (Int) -> Unit,
    onSetCodec: (AudioCodec, Boolean) -> Unit,
    onSetAlertVolume: (Int) -> Unit,
    onSetTapLevel: (Int) -> Unit,
    onSetVolumeEnhancer: (Boolean) -> Unit
) {
    val accent = LocalAccentColor.current
    val model = state.modelProfile

    ScreenShell(title = "Audio Settings", onBack = onBack) {
        item {
            GlassSectionHeader("Playback & Quality")
            GlassCard {
                if (model.hasHiRes) {
                    GlassToggleRow(
                        title = "Hi-Res Audio",
                        subtitle = state.currentCodec?.let { "Current codec: ${it.label}" } ?: "Enable lossless-like bitrate cap",
                        checked = state.isFeatureOn(FeatureIds.HI_RES),
                        onCheckedChange = { onToggleFeature(FeatureIds.HI_RES, it) }
                    )
                    GlassRowDivider()
                }
                GlassToggleRow(
                    title = "Game Mode (Low Latency)",
                    subtitle = "Reduces audio delay for gaming and videos.",
                    checked = state.isFeatureOn(FeatureIds.GAME_MODE),
                    onCheckedChange = { onToggleFeature(FeatureIds.GAME_MODE, it) }
                )
                if (model.voiceBoost) {
                    GlassRowDivider()
                    GlassToggleRow(
                        title = "Vocal Enhancement",
                        subtitle = "Highlights voices clearly in Transparency mode.",
                        checked = state.isFeatureOn(FeatureIds.VOICE_BOOST),
                        onCheckedChange = { onToggleFeature(FeatureIds.VOICE_BOOST, it) }
                    )
                }
                if (model.autoAnswer) {
                    GlassRowDivider()
                    GlassToggleRow(
                        title = "Auto-Answer Calls",
                        subtitle = "Automatically answer calls when putting earbuds on.",
                        checked = state.isFeatureOn(FeatureIds.AUTO_ANSWER),
                        onCheckedChange = { onToggleFeature(FeatureIds.AUTO_ANSWER, it) }
                    )
                }
                if (model.volumeEnhancer) {
                    GlassRowDivider()
                    GlassToggleRow(
                        title = "Volume Enhancer",
                        subtitle = "Increases maximum output loudness headroom.",
                        checked = state.volumeEnhancer,
                        onCheckedChange = onSetVolumeEnhancer
                    )
                }
            }
        }

        if (model.hasSpatial) {
            item {
                GlassSectionHeader("3D Spatial Audio")
                GlassCard {
                    GlassToggleRow(
                        title = "Spatial Audio Effect",
                        subtitle = "Immersive 360° soundstage rendered on the earbuds.",
                        checked = state.isFeatureOn(FeatureIds.SPATIAL_AUDIO) || state.spatialType > 0,
                        onCheckedChange = {
                            if (model.spatialToggle) {
                                onToggleFeature(FeatureIds.SPATIAL_AUDIO, it)
                            } else {
                                onSetSpatialType(if (it) 1 else 0)
                            }
                        }
                    )
                }
            }
        }

        if (state.offeredCodecs.isNotEmpty()) {
            item {
                GlassSectionHeader("Bluetooth Codec")
                GlassCard {
                    state.offeredCodecs.forEachIndexed { idx, codec ->
                        if (idx > 0) GlassRowDivider()
                        SelectableRow(
                            title = codec.label,
                            subtitle = if (codec.isHiResCapable) "Hi-Res capable" else "Standard codec",
                            selected = state.currentCodec == codec,
                            accent = accent,
                            onClick = { onSetCodec(codec, codec.isHiResCapable) }
                        )
                    }
                }
            }
        }

        item {
            GlassSectionHeader("Tuning")
            GlassCard(contentPadding = 16.dp) {
                SliderRow(
                    label = "Alert Sound Volume",
                    valueText = "${state.alertVolume ?: 6} / 10",
                    value = (state.alertVolume ?: 6).toFloat(),
                    range = 1f..10f,
                    steps = 8,
                    accent = accent,
                    onValueChange = { onSetAlertVolume(it.toInt()) }
                )
                Spacer(Modifier.height(6.dp))
                SliderRow(
                    label = "Tap Sensitivity",
                    valueText = "${state.tapSensitivity ?: 3} / 5",
                    value = (state.tapSensitivity ?: 3).toFloat(),
                    range = 1f..5f,
                    steps = 3,
                    accent = accent,
                    onValueChange = { onSetTapLevel(it.toInt()) }
                )
            }
        }
    }
}

// ===================== DUAL CONNECTION =====================

@Composable
fun DualConnectionScreen(
    state: BudsUiState,
    onBack: () -> Unit,
    onToggleDual: (Boolean) -> Unit,
    onDeviceAction: (DualDeviceEntry, DeviceAction) -> Unit
) {
    ScreenShell(title = "Dual Connection", onBack = onBack) {
        item {
            GlassCard {
                GlassToggleRow(
                    title = "Dual Connection",
                    subtitle = "Stay connected to two devices at the same time.",
                    checked = state.isFeatureOn(FeatureIds.DUAL_CONNECTION),
                    onCheckedChange = onToggleDual
                )
            }
        }

        item {
            GlassSectionHeader("Paired Devices")
            if (state.dualDevices.isEmpty()) {
                GlassCard(contentPadding = 20.dp) {
                    Text(
                        "No secondary device list reported yet. Connect your earbuds to load paired devices.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                GlassCard {
                    state.dualDevices.forEachIndexed { idx, device ->
                        if (idx > 0) GlassRowDivider()
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(device.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        buildString {
                                            append(if (device.connected) "Connected" else "Paired")
                                            if (device.isThisPhone) append(" · This phone")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (device.connected) RealmeColors.SuccessGreen else RealmeColors.TextSecondary
                                    )
                                }
                                Text(device.macString, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                            }
                            if (!device.isThisPhone) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onDeviceAction(
                                                device,
                                                if (device.connected) DeviceAction.DISCONNECT else DeviceAction.CONNECT
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (device.connected) "Disconnect" else "Connect", fontSize = 12.sp)
                                    }
                                    TextButton(onClick = { onDeviceAction(device, DeviceAction.FORGET) }) {
                                        Text("Forget", fontSize = 12.sp, color = RealmeColors.DangerRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ===================== FIND MY EARBUDS =====================

@Composable
fun FindBudsScreen(
    state: BudsUiState,
    onBack: () -> Unit,
    onSetRinging: (Boolean) -> Unit
) {
    val accent = LocalAccentColor.current
    val infinite = rememberInfiniteTransition(label = "ringPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseScale"
    )

    ScreenShell(title = "Find My Earbuds", onBack = onBack) {
        item {
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .scale(if (state.findBudsRinging) pulse else 1f)
                        .clip(CircleShape)
                        .background(
                            if (state.findBudsRinging) RealmeColors.DangerRed.copy(alpha = 0.22f)
                            else accent.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(106.dp)
                            .clip(CircleShape)
                            .background(if (state.findBudsRinging) RealmeColors.DangerRed else accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = if (state.findBudsRinging) "Ringing both earbuds…" else "Play a loud chime",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                GlassCard(contentPadding = 16.dp, modifier = Modifier.padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = RealmeColors.ChargingAmber)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Remove both earbuds from your ears before ringing to avoid hearing discomfort.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RealmeColors.TextPrimary
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { onSetRinging(!state.findBudsRinging) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.findBudsRinging) RealmeColors.DangerRed else accent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text(
                        if (state.findBudsRinging) "Stop Ringing" else "Ring Both Earbuds",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// ===================== SUPPORTED MODELS =====================

@Composable
fun SupportedModelsScreen(
    state: BudsUiState,
    manualOverrideId: String?,
    onBack: () -> Unit,
    onSelectOverride: (RealmeModelProfile?) -> Unit
) {
    val accent = LocalAccentColor.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(state.allModels, query) {
        if (query.isBlank()) state.allModels
        else state.allModels.filter {
            it.name.contains(query, ignoreCase = true) || it.id.contains(query, ignoreCase = true)
        }
    }

    ScreenShell(title = "Supported Models (${state.allModels.size})", onBack = onBack) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search realme Buds Air 6, T310, Air 7…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
            )
            GlassCard {
                SelectableRow(
                    title = "Auto-detect model (Recommended)",
                    subtitle = "Matches connected Bluetooth name & product ID",
                    selected = manualOverrideId.isNullOrBlank(),
                    accent = accent,
                    onClick = { onSelectOverride(null) }
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        items(filtered, key = { it.id + it.name }) { model ->
            val tags = buildList {
                if (model.hasAnc) add("ANC")
                if (model.windMode) add("Wind")
                if (model.hasHiRes) add("Hi-Res")
                if (model.hasEq) add("EQ")
                if (model.hasDual) add("Dual")
                if (model.hasSpatial) add("3D")
            }.joinToString(" · ")
            GlassCard(modifier = Modifier.padding(bottom = 8.dp)) {
                SelectableRow(
                    title = model.name,
                    subtitle = "ID ${model.id}${if (tags.isNotEmpty()) "  •  $tags" else ""}",
                    selected = manualOverrideId.equals(model.id, ignoreCase = true) ||
                        (manualOverrideId == null && state.modelProfile.id == model.id && state.modelProfile.name == model.name),
                    accent = accent,
                    onClick = { onSelectOverride(model) }
                )
            }
        }
    }
}

// ===================== APP SETTINGS & LOGS =====================

@Composable
fun AppSettingsScreen(
    state: BudsUiState,
    prefs: UserPreferences,
    onBack: () -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit,
    onPreviewAlert: (expanded: Boolean) -> Unit,
    onPreviewBottomSheet: () -> Unit,
    onOpenModels: () -> Unit,
    onToggleDemo: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    onExportLogs: () -> String
) {
    val context = LocalContext.current
    val accent = LocalAccentColor.current
    var showLogs by remember { mutableStateOf(false) }

    ScreenShell(title = "Settings", onBack = onBack) {
        item {
            GlassSectionHeader("Connection Alerts")
            GlassCard {
                GlassToggleRow(
                    title = "Live connection alert",
                    subtitle = "Show floating battery capsule for 4 seconds when buds connect.",
                    checked = prefs.liveAlertEnabled,
                    onCheckedChange = { enabled -> onUpdatePrefs { it.copy(liveAlertEnabled = enabled) } }
                )
                GlassRowDivider()
                GlassLinkRow(
                    title = "Preview expanded controls",
                    subtitle = "In-app notch alert with glowing battery bars & ANC pills.",
                    onClick = { onPreviewAlert(true) }
                )
                GlassRowDivider()
                GlassLinkRow(
                    title = "Preview compact capsule",
                    onClick = { onPreviewAlert(false) }
                )
                GlassRowDivider()
                GlassToggleRow(
                    title = "Bottom sheet popup",
                    subtitle = "Show modal popup card at the bottom when earbuds connect.",
                    checked = prefs.bottomSheetPopupEnabled,
                    onCheckedChange = { enabled -> onUpdatePrefs { it.copy(bottomSheetPopupEnabled = enabled) } }
                )
                GlassRowDivider()
                GlassLinkRow(
                    title = "Preview bottom sheet popup",
                    onClick = onPreviewBottomSheet
                )
                GlassRowDivider()
                GlassLinkRow(
                    title = "Overlay permission",
                    subtitle = if (Settings.canDrawOverlays(context)) "Granted for Home screen alerts" else "Tap to allow drawing over other apps",
                    onClick = {
                        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                        context.startActivity(intent)
                    }
                )
            }
        }

        item {
            GlassSectionHeader("Appearance & Widgets")
            GlassCard {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text("Accent Color", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentTheme.entries.forEach { theme ->
                            val selected = prefs.accentTheme == theme
                            val chipColor = Color(theme.colorHex)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) chipColor.copy(alpha = 0.22f) else Color(0xFF23232B))
                                    .border(
                                        width = if (selected) 1.5.dp else 0.8.dp,
                                        color = if (selected) chipColor else RealmeColors.RimBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onUpdatePrefs { it.copy(accentTheme = theme) } }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = theme.label.substringBefore(" "),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) chipColor else RealmeColors.TextSecondary
                                )
                            }
                        }
                    }
                }
                GlassRowDivider()
                GlassToggleRow(
                    title = "Show phone battery in widget",
                    subtitle = "Display phone charge beside earbuds in the home widget.",
                    checked = prefs.showPhoneBatteryInWidget,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(showPhoneBatteryInWidget = v) } }
                )
                GlassRowDivider()
                GlassToggleRow(
                    title = "Start service on boot",
                    subtitle = "Keep automatic connect alerts ready after restarting.",
                    checked = prefs.autoStartOnBoot,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(autoStartOnBoot = v) } }
                )
            }
        }

        item {
            GlassSectionHeader("Device & Diagnostics")
            GlassCard {
                GlassToggleRow(
                    title = "Interactive Demo Mode",
                    subtitle = "Simulate a connected realme Buds Air 6 to preview controls.",
                    checked = state.isDemoMode,
                    onCheckedChange = onToggleDemo
                )
                GlassRowDivider()
                GlassLinkRow(
                    title = "Supported Models",
                    value = "${state.allModels.size} models",
                    onClick = onOpenModels
                )
                GlassRowDivider()
                GlassLinkRow(
                    title = "Protocol Log Viewer",
                    value = "${state.logs.size} events",
                    onClick = { showLogs = !showLogs }
                )
            }
            if (showLogs) {
                Spacer(Modifier.height(10.dp))
                GlassCard(contentPadding = 14.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("RealmePods Logs", onExportLogs()))
                        }) { Text("Copy Logs", fontSize = 12.sp) }
                        TextButton(onClick = onClearLogs) { Text("Clear", fontSize = 12.sp) }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.logs.isEmpty()) {
                        Text("No protocol frames captured yet.", style = MaterialTheme.typography.labelSmall)
                    } else {
                        state.logs.takeLast(30).reversed().forEach { entry ->
                            Text(
                                text = "${entry.direction}: ${entry.message}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = when (entry.direction) {
                                    "TX" -> accent
                                    "RX" -> RealmeColors.SuccessGreen
                                    else -> RealmeColors.TextSecondary
                                },
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            GlassSectionHeader("About")
            GlassCard(contentPadding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = accent)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("RealmePods 1.0.0", style = MaterialTheme.typography.titleMedium)
                        Text("Open-source companion for realme TWS · GPLv3+", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "OLED glass UI inspired by OnePods / LibrePods. OPPO/OnePlus/realme RFCOMM wire format verified via open protocol research (QuickBuds). No ads, no accounts, no cloud.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

// ===================== SHARED HELPERS =====================

@Composable
private fun ScreenShell(
    title: String,
    onBack: () -> Unit,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RealmeColors.Background)
            .statusBarsPadding()
    ) {
        GlassTopBar(title = title, onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            content = content
        )
    }
}

@Composable
private fun SelectableRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = accent)
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = RealmeColors.TextPrimary, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent)
        )
    }
}

private fun formatSigned(value: Int): String = if (value > 0) "+$value" else "$value"
