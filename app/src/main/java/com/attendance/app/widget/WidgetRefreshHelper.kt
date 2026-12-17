package com.attendance.app.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.attendance.app.worker.SyncScheduler

object WidgetRefreshHelper {

    suspend fun triggerRefresh(context: Context) {
        val manager = GlanceAppWidgetManager(context)

        markRefreshing(context, manager, BadgeWidget(), BadgeWidget.isRefreshingKey)
        markRefreshing(context, manager, DashboardWidget(), DashboardWidget.isRefreshingKey)
        markRefreshing(context, manager, AttendanceWidget(), AttendanceWidget.isRefreshingKey)

        SyncScheduler.triggerImmediateSync(context.applicationContext)
    }

    private suspend fun <T : GlanceAppWidget> markRefreshing(
        context: Context,
        manager: GlanceAppWidgetManager,
        widget: T,
        refreshKey: Preferences.Key<Boolean>
    ) {
        val ids = manager.getGlanceIds(widget.javaClass)
        if (ids.isEmpty()) return
        ids.forEach { id ->
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[refreshKey] = true
                }
            }
            widget.update(context, id)
        }
    }
}
