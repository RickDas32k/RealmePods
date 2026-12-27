package app.realmepods.companion.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.realmepods.companion.data.BudsUiState
import app.realmepods.companion.data.ConnectionStatus
import app.realmepods.companion.presentation.components.BatteryPillBar
import app.realmepods.companion.presentation.components.ChargingCaseArt
import app.realmepods.companion.presentation.components.GlassCard
import app.realmepods.companion.presentation.components.GlassIconButton
import app.realmepods.companion.presentation.components.GlassLinkRow
import app.realmepods.companion.presentation.components.GlassRowDivider
import app.realmepods.companion.presentation.components.GlassSectionHeader
import app.realmepods.companion.presentation.components.GlassToggleRow
import app.realmepods.companion.presentation.components.LeftEarbudArt
import app.realmepods.companion.presentation.components.ListeningModeBottomBar
import app.realmepods.companion.presentation.components.RightEarbudArt
import app.realmepods.companion.presentation.theme.LocalAccentColor
import app.realmepods.companion.presentation.theme.RealmeColors
import app.realmepods.companion.protocol.AncMode
import app.realmepods.companion.protocol.FeatureIds
import app.realmepods.companion.protocol.GestureAction

@Composable
fun DashboardScreen(
    state: BudsUiState,
    onOpenSettings: () -> Unit,
    onOpenTouchControls: () -> Unit,
    onOpenNoiseSettings: () -> Unit,
    onOpenAudioSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDualConnection: () -> Unit,
    onOpenFindBuds: () -> Unit,
    onOpenModels: () -> Unit,
    onSelectAncMode: (AncMode) -> Unit,
    onToggleFeature: (Int, Boolean) -> Unit,
    onConnectClick: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onPickDevice: () -> Unit,
    onTryDemo: () -> Unit
) {
    val accent = LocalAccentColor.current
    val onAccent = if (accent == Color(0xFFFFC915)) Color(0xFF111111) else Color.White
    val model = state.modelProfile

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RealmeColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp)
        ) {
            // --- Top Header (OnePods style) ---
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.deviceName,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            state.isDemoMode -> Color(0xFFFFC915)
                                            state.connectionStatus == ConnectionStatus.CONNECTED -> RealmeColors.SuccessGreen
                                            state.connectionStatus == ConnectionStatus.CONNECTING -> accent
                                            else -> RealmeColors.TextTertiary
                                        }
                                    )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.isDemoMode) "Demo · ${state.listeningHeadline}" else state.listeningHeadline,
                                style = MaterialTheme.typography.labelMedium,
                                color = RealmeColors.TextSecondary
                            )
                        }
                    }
                    GlassIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings
                    )
                }
            }

            // --- Status Banner ---
            item {
                AnimatedVisibility(visible = !state.statusNote.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                    state.statusNote?.let { note ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1F222C))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(text = note, style = MaterialTheme.typography.bodyMedium, color = RealmeColors.TextPrimary)
                        }
                    }
                }
            }

            // --- Hero Battery Card ---
            item {
                Spacer(Modifier.height(6.dp))
                GlassCard(contentPadding = 20.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BatteryColumn(
                            label = "Left",
                            level = state.leftBattery.level,
                            charging = state.leftBattery.charging,
                            connected = state.isConnectedOrDemo,
                            modifier = Modifier.weight(1f)
                        ) {
                            LeftEarbudArt(
                                modifier = Modifier.size(86.dp),
                                dimmed = !state.isConnectedOrDemo || !state.leftBattery.isKnown
                            )
                        }
                        BatteryColumn(
                            label = "Right",
                            level = state.rightBattery.level,
                            charging = state.rightBattery.charging,
                            connected = state.isConnectedOrDemo,
                            modifier = Modifier.weight(1f)
                        ) {
                            RightEarbudArt(
                                modifier = Modifier.size(86.dp),
                                dimmed = !state.isConnectedOrDemo || !state.rightBattery.isKnown
                            )
                        }
                        BatteryColumn(
                            label = "Case",
                            level = state.caseBattery.level,
                            charging = state.caseBattery.charging,
                            connected = state.isConnectedOrDemo,
                            modifier = Modifier.weight(1f)
                        ) {
                            ChargingCaseArt(
                                modifier = Modifier.size(86.dp),
                                caseLevel = state.caseBattery.level,
                                charging = state.caseBattery.charging,
                                dimmed = !state.isConnectedOrDemo || !state.caseBattery.isKnown
                            )
                        }
                    }
                }
            }

            // --- Connection Prompt Card when disconnected ---
            if (!state.isConnectedOrDemo) {
                item {
                    Spacer(Modifier.height(14.dp))
                    GlassCard(contentPadding = 18.dp) {
                        Text(
                            text = if (state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF) {
                                "Bluetooth is turned off"
                            } else {
                                "Connect your realme earbuds"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF) {
                                "Turn on Bluetooth to read live battery levels, switch ANC modes, and customize gestures."
                            } else {
                                "Supports realme Buds Air 6, Air 6 Pro, Air 5/7/8, T-series, and 51 total realme & DIZO models."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    if (state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF) onEnableBluetooth()
                                    else onConnectClick()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (state.connectionStatus == ConnectionStatus.BLUETOOTH_OFF) "Turn On" else "Connect",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            OutlinedButton(
                                onClick = onTryDemo,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Demo")
                            }
                        }
                        if (state.pairedDevices.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Choose from ${state.pairedDevices.size} paired devices →",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onPickDevice)
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // --- Device Info Row ---
            item {
                Spacer(Modifier.height(14.dp))
                GlassCard {
                    GlassLinkRow(
                        title = "Model",
                        value = model.name,
                        onClick = onOpenModels
                    )
                    if (!state.firmwareVersion.isNullOrBlank()) {
                        GlassRowDivider()
                        GlassLinkRow(
                            title = "Firmware",
                            value = "v${state.firmwareVersion}",
                            showChevron = false,
                            onClick = {}
                        )
                    }
                }
            }

            // --- Touch Controls (Press & Hold / Taps) ---
            item {
                GlassSectionHeader("Touch Controls")
                val leftHold = state.findBinding(1, 1, 4)?.let { GestureAction.fromFuncByte(it.func).shortLabel } ?: "Noise Mode"
                val rightHold = state.findBinding(2, 1, 4)?.let { GestureAction.fromFuncByte(it.func).shortLabel } ?: "Noise Mode"
                val leftDouble = state.findBinding(1, 1, 2)?.let { GestureAction.fromFuncByte(it.func).shortLabel } ?: "Play/Pause"
                GlassCard {
                    GlassLinkRow(
                        title = "Left Earbud",
                        value = if (model.holdMask > 0) leftHold else leftDouble,
                        onClick = onOpenTouchControls,
                        enabled = state.isConnectedOrDemo
                    )
                    GlassRowDivider()
                    GlassLinkRow(
                        title = "Right Earbud",
                        value = rightHold,
                        onClick = onOpenTouchControls,
                        enabled = state.isConnectedOrDemo
                    )
                }
            }

            // --- Noise Control Settings ---
            if (model.hasAnc) {
                item {
                    GlassSectionHeader("Noise Control")
                    GlassCard {
                        GlassLinkRow(
                            title = "ANC Intensity",
                            value = when {
                                state.currentAncMode == AncMode.ANC_SMART -> "Smart"
                                state.currentAncMode.isAncLevel -> state.currentAncMode.shortLabel
                                else -> state.lastAncLevel.shortLabel
                            },
                            onClick = onOpenNoiseSettings,
                            enabled = state.isConnectedOrDemo
                        )
                        if (model.windMode) {
                            GlassRowDivider()
                            GlassToggleRow(
                                title = "Wind Noise Reduction",
                                subtitle = "Attenuates wind roar during outdoor calls and runs.",
                                checked = state.isFeatureOn(FeatureIds.WIND_NOISE),
                                onCheckedChange = { onToggleFeature(FeatureIds.WIND_NOISE, it) },
                                enabled = state.isConnectedOrDemo
                            )
                        }
                    }
                }
            }

            // --- Audio & Sound ---
            item {
                GlassSectionHeader("Audio")
                val currentEqName = state.customEqPresets.firstOrNull { it.selected }?.name
                    ?: model.eqPresets.firstOrNull { it.slot == state.currentEqId }?.name
                    ?: "Balanced"
                GlassCard {
                    if (model.hasEq) {
                        GlassLinkRow(
                            title = "Equalizer & Dynamic Bass",
                            value = currentEqName,
                            onClick = onOpenEqualizer,
                            enabled = state.isConnectedOrDemo
                        )
                        GlassRowDivider()
                    }
                    if (model.hasHiRes) {
                        GlassToggleRow(
                            title = if (model.codecs.contains("ldac")) "Hi-Res Audio (LDAC)" else "Hi-Res Audio (LHDC 5.0)",
                            subtitle = "Higher bitrate streaming when supported by your phone.",
                            checked = state.isFeatureOn(FeatureIds.HI_RES),
                            onCheckedChange = { onToggleFeature(FeatureIds.HI_RES, it) },
                            enabled = state.isConnectedOrDemo
                        )
                        GlassRowDivider()
                    }
                    GlassToggleRow(
                        title = "Game Mode (Low Latency)",
                        subtitle = "55ms ultra-low latency audio sync for gaming and video.",
                        checked = state.isFeatureOn(FeatureIds.GAME_MODE),
                        onCheckedChange = { onToggleFeature(FeatureIds.GAME_MODE, it) },
                        enabled = state.isConnectedOrDemo
                    )
                    GlassRowDivider()
                    GlassLinkRow(
                        title = "More Audio Settings",
                        subtitle = "Spatial audio, vocal enhancement, alert volume & codec",
                        onClick = onOpenAudioSettings,
                        enabled = state.isConnectedOrDemo
                    )
                }
            }

            // --- Connection & Utilities ---
            item {
                GlassSectionHeader("Connection & Care")
                GlassCard {
                    if (model.hasWearDetection) {
                        GlassToggleRow(
                            title = "In-Ear Detection",
                            subtitle = "Pause audio automatically when you take out an earbud.",
                            checked = state.isFeatureOn(FeatureIds.WEAR_DETECTION),
                            onCheckedChange = { onToggleFeature(FeatureIds.WEAR_DETECTION, it) },
                            enabled = state.isConnectedOrDemo
                        )
                        GlassRowDivider()
                    }
                    if (model.hasDual) {
                        val connCount = state.dualDevices.count { it.connected }
                        GlassLinkRow(
                            title = "Dual Connection",
                            value = if (state.isFeatureOn(FeatureIds.DUAL_CONNECTION)) {
                                if (connCount > 0) "$connCount active" else "On"
                            } else "Off",
                            onClick = onOpenDualConnection,
                            enabled = state.isConnectedOrDemo
                        )
                        GlassRowDivider()
                    }
                    if (model.hasFind) {
                        GlassLinkRow(
                            title = "Find My Earbuds",
                            subtitle = "Play a loud chime to locate misplaced earbuds.",
                            onClick = onOpenFindBuds,
                            enabled = state.isConnectedOrDemo
                        )
                    }
                }
            }
        }

        // --- Floating Bottom Listening Mode Pill ---
        if (model.hasAnc) {
            ListeningModeBottomBar(
                currentMode = state.currentAncMode,
                hasSmartAnc = model.hasSmartAnc,
                enabled = state.isConnectedOrDemo,
                onSelectMode = onSelectAncMode,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun BatteryColumn(
    label: String,
    level: Int,
    charging: Boolean,
    connected: Boolean,
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val displayLevel = if (connected && level in 1..100) "$level%" else "—"
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        artwork()
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = RealmeColors.TextSecondary
        )
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = displayLevel,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (connected && level in 1..100) RealmeColors.TextPrimary else RealmeColors.TextTertiary
            )
            if (connected && charging) {
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = "Charging",
                    tint = RealmeColors.ChargingAmber,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BatteryPillBar(
            level = if (connected) level else 0,
            modifier = Modifier.width(64.dp),
            height = 5.dp
        )
    }
}
