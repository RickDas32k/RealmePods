package app.realmepods.companion.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AccentTheme(val key: String, val label: String, val colorHex: Long) {
    ONEPODS_BLUE("blue", "Electric Blue", 0xFF1469ED),
    REALME_GOLD("gold", "realme Gold", 0xFFFFC915),
    BUDS_MINT("mint", "Jade Mint", 0xFF2ED8A3);

    companion object {
        fun fromKey(key: String?): AccentTheme = entries.firstOrNull { it.key == key } ?: ONEPODS_BLUE
    }
}

data class UserPreferences(
    val liveAlertEnabled: Boolean = true,
    val bottomSheetPopupEnabled: Boolean = false,
    val accentTheme: AccentTheme = AccentTheme.ONEPODS_BLUE,
    val showPhoneBatteryInWidget: Boolean = true,
    val autoStartOnBoot: Boolean = true,
    val smartAutoPause: Boolean = false,
    val savedDeviceAddress: String? = null,
    val savedDeviceName: String? = null,
    val manualModelOverrideId: String? = null,
    val demoModeEnabled: Boolean = false
)

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("realmepods_prefs", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<UserPreferences> = _state.asStateFlow()

    private fun read(): UserPreferences = UserPreferences(
        liveAlertEnabled = prefs.getBoolean("live_alert", true),
        bottomSheetPopupEnabled = prefs.getBoolean("bottom_sheet_popup", false),
        accentTheme = AccentTheme.fromKey(prefs.getString("accent_theme", AccentTheme.ONEPODS_BLUE.key)),
        showPhoneBatteryInWidget = prefs.getBoolean("widget_phone_battery", true),
        autoStartOnBoot = prefs.getBoolean("boot_start", true),
        smartAutoPause = prefs.getBoolean("smart_auto_pause", false),
        savedDeviceAddress = prefs.getString("saved_address", null),
        savedDeviceName = prefs.getString("saved_name", null),
        manualModelOverrideId = prefs.getString("model_override", null),
        demoModeEnabled = prefs.getBoolean("demo_mode", false)
    )

    fun update(block: (UserPreferences) -> UserPreferences) {
        val next = block(_state.value)
        prefs.edit()
            .putBoolean("live_alert", next.liveAlertEnabled)
            .putBoolean("bottom_sheet_popup", next.bottomSheetPopupEnabled)
            .putString("accent_theme", next.accentTheme.key)
            .putBoolean("widget_phone_battery", next.showPhoneBatteryInWidget)
            .putBoolean("boot_start", next.autoStartOnBoot)
            .putBoolean("smart_auto_pause", next.smartAutoPause)
            .putString("saved_address", next.savedDeviceAddress)
            .putString("saved_name", next.savedDeviceName)
            .putString("model_override", next.manualModelOverrideId)
            .putBoolean("demo_mode", next.demoModeEnabled)
            .apply()
        _state.value = next
    }
}
