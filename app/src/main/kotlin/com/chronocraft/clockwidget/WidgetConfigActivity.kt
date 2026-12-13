package com.chronocraft.clockwidget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.chronocraft.clockwidget.data.WidgetConfigStore
import com.chronocraft.clockwidget.ui.studio.ClockStudioScreen
import com.chronocraft.clockwidget.ui.theme.ChronoCraftTheme
import com.chronocraft.clockwidget.widget.ClockWidgetProvider
import com.chronocraft.clockwidget.widget.WidgetUpdateScheduler

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initialConfig = if (WidgetConfigStore.hasExplicitConfig(this, appWidgetId)) {
            WidgetConfigStore.getWidgetConfig(this, appWidgetId)
        } else {
            WidgetConfigStore.getLastEditedConfig(this)
        }

        setContent {
            ChronoCraftTheme {
                ClockStudioScreen(
                    initialConfig = initialConfig,
                    isWidgetConfigMode = true,
                    onApplyWidgetConfig = { config ->
                        WidgetConfigStore.saveWidgetConfig(this, appWidgetId, config)
                        ClockWidgetProvider.updateSingleWidget(
                            context = this,
                            appWidgetId = appWidgetId
                        )
                        WidgetUpdateScheduler.syncSchedule(this)

                        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(RESULT_OK, resultIntent)
                        finish()
                    },
                    onPinWidgetRequest = { false }
                )
            }
        }
    }
}
