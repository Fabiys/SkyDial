package com.chronocraft.clockwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.chronocraft.clockwidget.data.WidgetConfigStore
import com.chronocraft.clockwidget.model.ClockWidgetConfig
import com.chronocraft.clockwidget.render.ClockCanvasRenderer
import com.chronocraft.clockwidget.ui.studio.ClockStudioScreen
import com.chronocraft.clockwidget.ui.theme.ChronoCraftTheme
import com.chronocraft.clockwidget.widget.AlarmHelper
import com.chronocraft.clockwidget.widget.ClockWidgetProvider
import java.util.Calendar

class MainActivity : ComponentActivity() {

    private var requestedTab by mutableIntStateOf(0)
    private var tabRequestNonce by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        requestedTab = intent?.getIntExtra(EXTRA_INITIAL_TAB, 0) ?: 0
        val initialConfig = WidgetConfigStore.getActiveHomeWidgetConfig(this)
        com.chronocraft.clockwidget.widget.ClockTickService.ensureRunning(this)
        com.chronocraft.clockwidget.widget.WidgetUpdateScheduler.schedulePeriodicUpdateCheck(this)
        com.chronocraft.clockwidget.update.UpdateNotifier.ensureChannel(this)

        setContent {
            ChronoCraftTheme {
                ClockStudioScreen(
                    initialConfig = initialConfig,
                    initialTab = requestedTab,
                    tabRequestNonce = tabRequestNonce,
                    isWidgetConfigMode = false,
                    onApplyWidgetConfig = { config ->
                        WidgetConfigStore.saveLastEditedConfig(this, config)
                        ClockWidgetProvider.updateAllWidgets(this)
                    },
                    onPinWidgetRequest = { config -> requestPinClockWidget(config) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasExtra(EXTRA_INITIAL_TAB)) {
            requestedTab = intent.getIntExtra(EXTRA_INITIAL_TAB, 0)
            tabRequestNonce++
        }
    }

    private fun requestPinClockWidget(config: ClockWidgetConfig): Boolean {
        WidgetConfigStore.savePendingPinConfig(this, config)
        val manager = AppWidgetManager.getInstance(this)
        if (!manager.isRequestPinAppWidgetSupported) {
            return false
        }
        val provider = ComponentName(this, ClockWidgetProvider::class.java)
        // Render the exact user-customized clock into EXTRA_APPWIDGET_PREVIEW
        // so MIUI / HyperOS / OneUI / Pixel launchers always show a crisp full-width preview!
        val previewBmp = ClockCanvasRenderer.renderFullBitmap(
            context = this,
            widthPx = 680,
            heightPx = 340,
            config = config,
            calendar = Calendar.getInstance(),
            nextAlarm = AlarmHelper.getNextAlarmLabel(this, config.alarmIcon)
        )
        val previewViews = RemoteViews(packageName, R.layout.widget_canvas).apply {
            setImageViewBitmap(R.id.widget_canvas_image, previewBmp)
        }
        // On Android 15+ (including HyperOS 2+), update the provider's dynamic widget preview
        // so launchers that ignore EXTRA_APPWIDGET_PREVIEW still display the user's exact style!
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            try {
                manager.setWidgetPreview(
                    provider,
                    android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN,
                    previewViews
                )
            } catch (_: Exception) {
            }
        }
        val extras = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewViews)
        }
        return manager.requestPinAppWidget(provider, extras, null)
    }

    companion object {
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}
