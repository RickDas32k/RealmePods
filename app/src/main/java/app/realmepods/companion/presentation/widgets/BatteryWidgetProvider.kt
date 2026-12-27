package app.realmepods.companion.presentation.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.view.View
import android.widget.RemoteViews
import app.realmepods.companion.MainActivity
import app.realmepods.companion.R
import app.realmepods.companion.data.BudsRepository

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, BatteryWidgetProvider::class.java))
        onUpdate(context, mgr, ids)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val repo = BudsRepository.getInstance(context)
        val state = repo.uiState.value
        val showPhone = repo.preferences.state.value.showPhoneBatteryInWidget
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val phonePct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1

        val openPending = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        for (id in appWidgetIds) {
            val rv = RemoteViews(context.packageName, R.layout.widget_battery)
            rv.setOnClickPendingIntent(R.id.widget_battery_root, openPending)
            rv.setTextViewText(R.id.widget_device_name, state.deviceName)
            rv.setTextViewText(
                R.id.widget_left_pct,
                if (state.isConnectedOrDemo && state.leftBattery.isKnown) "${state.leftBattery.level}%" else "—"
            )
            rv.setTextViewText(
                R.id.widget_right_pct,
                if (state.isConnectedOrDemo && state.rightBattery.isKnown) "${state.rightBattery.level}%" else "—"
            )
            rv.setTextViewText(
                R.id.widget_case_pct,
                if (state.isConnectedOrDemo && state.caseBattery.isKnown) "${state.caseBattery.level}%" else "—"
            )
            if (showPhone && phonePct in 1..100) {
                rv.setViewVisibility(R.id.widget_phone_container, View.VISIBLE)
                rv.setTextViewText(R.id.widget_phone_pct, "$phonePct%")
            } else {
                rv.setViewVisibility(R.id.widget_phone_container, View.GONE)
            }
            appWidgetManager.updateAppWidget(id, rv)
        }
    }
}
