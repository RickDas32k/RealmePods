package app.realmepods.companion.presentation.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.realmepods.companion.R
import app.realmepods.companion.data.BudsRepository
import app.realmepods.companion.protocol.AncMode

class NoiseControlWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SET_ANC) {
            val modeName = intent.getStringExtra(EXTRA_MODE)
            val mode = modeName?.let { runCatching { AncMode.valueOf(it) }.getOrNull() }
            if (mode != null) {
                BudsRepository.getInstance(context).setAncMode(mode)
            }
        }
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, NoiseControlWidgetProvider::class.java))
        onUpdate(context, mgr, ids)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = BudsRepository.getInstance(context).uiState.value
        for (id in appWidgetIds) {
            val rv = RemoteViews(context.packageName, R.layout.widget_noise_control)
            rv.setTextViewText(R.id.widget_noise_title, "${state.deviceName} · ${state.listeningHeadline}")
            rv.setOnClickPendingIntent(R.id.btn_mode_off, modeIntent(context, AncMode.OFF, 1))
            rv.setOnClickPendingIntent(R.id.btn_mode_ambient, modeIntent(context, AncMode.TRANSPARENCY, 2))
            rv.setOnClickPendingIntent(R.id.btn_mode_anc, modeIntent(context, AncMode.ANC, 3))

            val offBg = if (state.currentAncMode == AncMode.OFF) R.drawable.widget_btn_active else R.drawable.widget_btn_idle
            val ambBg = if (state.currentAncMode == AncMode.TRANSPARENCY) R.drawable.widget_btn_active else R.drawable.widget_btn_idle
            val ancBg = if (state.currentAncMode.isAnyAnc) R.drawable.widget_btn_active else R.drawable.widget_btn_idle
            rv.setInt(R.id.btn_mode_off, "setBackgroundResource", offBg)
            rv.setInt(R.id.btn_mode_ambient, "setBackgroundResource", ambBg)
            rv.setInt(R.id.btn_mode_anc, "setBackgroundResource", ancBg)

            appWidgetManager.updateAppWidget(id, rv)
        }
    }

    private fun modeIntent(context: Context, mode: AncMode, reqCode: Int): PendingIntent {
        val intent = Intent(context, NoiseControlWidgetProvider::class.java).apply {
            action = ACTION_SET_ANC
            putExtra(EXTRA_MODE, mode.name)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    companion object {
        const val ACTION_SET_ANC = "app.realmepods.companion.ACTION_WIDGET_ANC"
        const val EXTRA_MODE = "anc_mode"
    }
}
