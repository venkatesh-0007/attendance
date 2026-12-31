package com.attendance.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.attendance.app.data.model.AttendanceStatus
import com.attendance.app.data.model.OverallAttendanceStatus
import java.util.Locale

class BadgeWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val widgetPrefs = currentState<Preferences>()
            val isRefreshing = widgetPrefs[isRefreshingKey] ?: false
            val lastUpdatedTime = widgetPrefs[lastUpdatedKey] ?: 0L
            val overrideStudentId = widgetPrefs[SELECTED_STUDENT_ID_KEY]

            val loaded = remember(overrideStudentId, lastUpdatedTime) {
                WidgetDataLoader.load(context, overrideStudentId)
            }

            WidgetThemeHelper.AttendanceWidgetTheme(
                context = context,
                darkModeSetting = loaded.darkModeSetting
            ) {
                BadgeContent(loaded, isRefreshing)
            }
        }
    }

    @Composable
    private fun BadgeContent(
        loaded: WidgetLoadedData,
        isRefreshing: Boolean
    ) {
        val state = loaded.state
        val studentId = loaded.selectedStudentId
        val palette = WidgetColors.of(loaded.isDark, loaded.accent)

        val size = LocalSize.current
        val isWide = size.width >= 190.dp

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ColorProvider(palette.surfaceBg))
                .cornerRadius(20.dp)
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (state == null) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetEmptyRow(
                        isRefreshing = isRefreshing,
                        palette = palette,
                        studentId = studentId,
                        fontSize = 11.sp
                    )
                }
            } else {
                val nameStr = state.studentName.takeIf { it.isNotBlank() } ?: "Attendance"

                // 1. TOP HEADER ROW: Name (Left) | Last Sync & Refresh (Right)
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                        .clickable(WidgetActions.openScreen("DASHBOARD", studentId)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = nameStr,
                        style = TextStyle(
                            fontSize = if (isWide) 13.5.sp else 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(palette.onSurface)
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )

                    if (state.lastUpdated.isNotEmpty()) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Text(
                            text = state.lastUpdated,
                            style = TextStyle(
                                fontSize = if (isWide) 8.5.sp else 8.sp,
                                color = ColorProvider(palette.onSurfaceVariant)
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(2.dp))

                    WidgetRefreshButton(
                        isRefreshing = isRefreshing,
                        palette = palette,
                        buttonSize = 20.dp,
                        spinnerSize = 11.dp,
                        iconSize = 13.sp
                    )
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                // 2. BODY CARD: Symmetric rounded card matching 2x2 & 4x2 widgets
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(palette.cardBg))
                        .cornerRadius(12.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clickable(WidgetActions.openScreen("DASHBOARD", studentId)),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isCritical = state.attendanceStatus == OverallAttendanceStatus.CRITICAL
                        val statusColor = if (isCritical) palette.criticalAccent else palette.safeAccent
                        val statusBgColor = if (isCritical) palette.criticalBg else palette.safeBg

                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(statusBgColor))
                                .cornerRadius(8.dp)
                                .padding(horizontal = if (isWide) 9.dp else 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f%%", state.attendancePercentage),
                                style = TextStyle(
                                    fontSize = if (isWide) 15.sp else 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(statusColor)
                                ),
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(10.dp))

                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val skipText = when {
                                state.periodsCanSkip > 0 -> "Can skip ${state.periodsCanSkip}"
                                state.periodsNeedToAttend > 0 -> "Need ${state.periodsNeedToAttend}"
                                else -> "On target"
                            }

                            val skipColor = when {
                                state.periodsCanSkip > 0 -> palette.safeAccent
                                state.periodsNeedToAttend > 0 -> palette.criticalAccent
                                else -> palette.onSurfaceVariant
                            }

                            Text(
                                text = skipText,
                                style = TextStyle(
                                    fontSize = if (isWide) 10.5.sp else 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(skipColor)
                                ),
                                maxLines = 1
                            )

                            Spacer(modifier = GlanceModifier.height(2.dp))

                            if (state.todayAttendanceTimeline.isEmpty()) {
                                Text(
                                    text = "No classes today",
                                    style = TextStyle(
                                        fontSize = if (isWide) 9.sp else 8.5.sp,
                                        color = ColorProvider(palette.onSurfaceVariant)
                                    ),
                                    maxLines = 1
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = GlanceModifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Today: ",
                                        style = TextStyle(
                                            fontSize = if (isWide) 9.sp else 8.5.sp,
                                            color = ColorProvider(palette.onSurfaceVariant)
                                        )
                                    )

                                    state.todayAttendanceTimeline.forEach { status ->
                                        val (symbol, color) = when (status) {
                                            AttendanceStatus.PRESENT -> "P" to palette.safeAccent
                                            AttendanceStatus.ABSENT -> "A" to palette.criticalAccent
                                            AttendanceStatus.HOLIDAY -> "H" to palette.holidayAccent
                                            AttendanceStatus.LEAVE -> "L" to palette.leaveAccent
                                            AttendanceStatus.UPCOMING -> "-" to palette.onSurfaceVariant
                                        }

                                        Text(
                                            text = symbol,
                                            style = TextStyle(
                                                fontSize = if (isWide) 9.sp else 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ColorProvider(color)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        val isRefreshingKey = booleanPreferencesKey("badge_is_refreshing")
        val lastUpdatedKey = longPreferencesKey("widget_last_updated_time")

        suspend fun updateAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(BadgeWidget::class.java)
            if (ids.isEmpty()) return
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[isRefreshingKey] = false
                        this[lastUpdatedKey] = now
                    }
                }
                BadgeWidget().update(context, id)
            }
        }
    }
}
