package app.realmepods.companion

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import app.realmepods.companion.data.BudsRepository
import app.realmepods.companion.presentation.overlays.BottomSheetConnectionPopup
import app.realmepods.companion.presentation.overlays.LiveConnectionAlert
import app.realmepods.companion.presentation.screens.AppSettingsScreen
import app.realmepods.companion.presentation.screens.AudioSettingsScreen
import app.realmepods.companion.presentation.screens.DashboardScreen
import app.realmepods.companion.presentation.screens.DualConnectionScreen
import app.realmepods.companion.presentation.screens.EqualizerScreen
import app.realmepods.companion.presentation.screens.FindBudsScreen
import app.realmepods.companion.presentation.screens.NoiseSettingsScreen
import app.realmepods.companion.presentation.screens.SupportedModelsScreen
import app.realmepods.companion.presentation.screens.TouchControlsScreen
import app.realmepods.companion.presentation.theme.LocalAccentColor
import app.realmepods.companion.presentation.theme.RealmeColors
import app.realmepods.companion.presentation.theme.RealmePodsTheme
import app.realmepods.companion.services.RealmePodsService
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var repository: BudsRepository

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        repository.refreshPairedDevices()
    }

    private val enableBtLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        repository.refreshPairedDevices()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = BudsRepository.getInstance(this)
        requestNeededPermissions()

        setContent {
            val state by repository.uiState.collectAsState()
            val prefs by repository.preferences.state.collectAsState()
            val navController = rememberNavController()

            var showDevicePicker by remember { mutableStateOf(false) }
            var alertVisible by remember { mutableStateOf(false) }
            var alertExpanded by remember { mutableStateOf(false) }
            var bottomSheetVisible by remember { mutableStateOf(false) }

            // Auto-show live alert capsule for 4 seconds when triggered
            LaunchedEffect(state.liveAlertTriggerNonce) {
                if (state.liveAlertTriggerNonce > 0) {
                    alertExpanded = state.liveAlertExpandedPreview
                    alertVisible = true
                    if (!alertExpanded) {
                        delay(4200)
                        if (!alertExpanded) alertVisible = false
                    }
                }
            }

            LaunchedEffect(state.bottomSheetTriggerNonce) {
                if (state.bottomSheetTriggerNonce > 0) {
                    bottomSheetVisible = true
                }
            }

            RealmePodsTheme(accentTheme = prefs.accentTheme) {
                val accent = LocalAccentColor.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(RealmeColors.Background)
                ) {
                    NavHost(navController = navController, startDestination = "dashboard") {
                        composable("dashboard") {
                            DashboardScreen(
                                state = state,
                                onOpenSettings = { navController.navigate("settings") },
                                onOpenTouchControls = { navController.navigate("touch") },
                                onOpenNoiseSettings = { navController.navigate("noise") },
                                onOpenAudioSettings = { navController.navigate("audio") },
                                onOpenEqualizer = { navController.navigate("eq") },
                                onOpenDualConnection = { navController.navigate("dual") },
                                onOpenFindBuds = { navController.navigate("find") },
                                onOpenModels = { navController.navigate("models") },
                                onSelectAncMode = { repository.setAncMode(it) },
                                onToggleFeature = { id, on -> repository.setFeature(id, on) },
                                onConnectClick = {
                                    ensureServiceRunning()
                                    repository.autoConnectBestDevice()
                                },
                                onEnableBluetooth = {
                                    enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                },
                                onPickDevice = {
                                    repository.refreshPairedDevices()
                                    showDevicePicker = true
                                },
                                onTryDemo = { repository.enableDemoMode(true) }
                            )
                        }
                        composable("noise") {
                            NoiseSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSelectAncMode = { repository.setAncMode(it) },
                                onToggleFeature = { id, on -> repository.setFeature(id, on) }
                            )
                        }
                        composable("touch") {
                            TouchControlsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSetGesture = { dev, act, action -> repository.setGesture(dev, act, action) },
                                onSetHoldCycleMask = { repository.setHoldCycleMask(it) }
                            )
                        }
                        composable("eq") {
                            EqualizerScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSelectBuiltIn = { repository.setBuiltInEq(it) },
                                onSaveCustom = { p, isNew -> repository.saveCustomEq(p, isNew) },
                                onDeleteCustom = { repository.deleteCustomEq(it) },
                                onToggleFeature = { id, on -> repository.setFeature(id, on) },
                                onSetBassWave = { lvl, band -> repository.setBassWave(lvl, band) }
                            )
                        }
                        composable("audio") {
                            AudioSettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onToggleFeature = { id, on -> repository.setFeature(id, on) },
                                onSetSpatialType = { repository.setSpatialType(it) },
                                onSetCodec = { codec, hiRes -> repository.setCodec(codec, hiRes) },
                                onSetAlertVolume = { repository.setAlertVolume(it) },
                                onSetTapLevel = { repository.setTapSensitivity(it) },
                                onSetVolumeEnhancer = { repository.setVolumeEnhancer(it) }
                            )
                        }
                        composable("dual") {
                            DualConnectionScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onToggleDual = { repository.setFeature(0x11, it) },
                                onDeviceAction = { dev, act -> repository.performDeviceAction(dev, act) }
                            )
                        }
                        composable("find") {
                            FindBudsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSetRinging = { repository.setFindBuds(it) }
                            )
                        }
                        composable("models") {
                            SupportedModelsScreen(
                                state = state,
                                manualOverrideId = prefs.manualModelOverrideId,
                                onBack = { navController.popBackStack() },
                                onSelectOverride = {
                                    repository.selectModelOverride(it)
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable("settings") {
                            AppSettingsScreen(
                                state = state,
                                prefs = prefs,
                                onBack = { navController.popBackStack() },
                                onUpdatePrefs = { repository.preferences.update(it) },
                                onPreviewAlert = { expanded -> repository.triggerLiveAlertPreview(expanded) },
                                onPreviewBottomSheet = { repository.triggerBottomSheetPreview() },
                                onOpenModels = { navController.navigate("models") },
                                onToggleDemo = { repository.enableDemoMode(it) },
                                onClearLogs = { repository.clearLogs() },
                                onExportLogs = { repository.exportLogsText() }
                            )
                        }
                    }

                    // Live Connection Alert Overlay (OnePods signature dynamic capsule)
                    LiveConnectionAlert(
                        visible = alertVisible,
                        expanded = alertExpanded,
                        state = state,
                        onToggleExpanded = { alertExpanded = it },
                        onDismiss = {
                            alertVisible = false
                            alertExpanded = false
                        },
                        onSelectAncMode = { repository.setAncMode(it) },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )

                    // Optional Bottom Sheet Connection Popup
                    BottomSheetConnectionPopup(
                        visible = bottomSheetVisible,
                        state = state,
                        onDismiss = { bottomSheetVisible = false }
                    )

                    // Paired device picker dialog
                    if (showDevicePicker) {
                        AlertDialog(
                            onDismissRequest = { showDevicePicker = false },
                            containerColor = Color(0xFF1C1C22),
                            title = { Text("Choose Paired Earbuds", color = RealmeColors.TextPrimary) },
                            text = {
                                Column {
                                    state.pairedDevices.forEach { dev ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    showDevicePicker = false
                                                    ensureServiceRunning()
                                                    repository.connectByAddress(dev.address)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Rounded.Bluetooth,
                                                contentDescription = null,
                                                tint = if (dev.isLikelyRealme) accent else RealmeColors.TextSecondary
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(dev.name, color = RealmeColors.TextPrimary)
                                                Text(
                                                    if (dev.isLikelyRealme) "realme / DIZO · ${dev.address}" else dev.address,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showDevicePicker = false }) { Text("Close") }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repository.isInitialized) {
            repository.refreshPairedDevices()
        }
    }

    private fun requestNeededPermissions() {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (perms.isNotEmpty()) {
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    private fun ensureServiceRunning() {
        val intent = Intent(this, RealmePodsService::class.java)
        try {
            ContextCompat.startForegroundService(this, intent)
        } catch (_: Exception) {
        }
    }
}
