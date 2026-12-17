package com.attendance.app.widget

import android.content.Context
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        coroutineScope {
            launch { runCatching { DashboardWidget.updateAll(context) } }
            launch { runCatching { AttendanceWidget.updateAll(context) } }
            launch { runCatching { BadgeWidget.updateAll(context) } }
        }
    }
}
