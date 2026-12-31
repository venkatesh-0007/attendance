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

class AttendanceWidget : GlanceAppWidget() {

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
                SmallWidgetContent(loaded, isRefreshing)
            }
        }
    }

    @Composable
    private fun SmallWidgetContent(
        loaded: WidgetLoadedData,
        isRefreshing: Boolean
    ) {
        val state = loaded.state
        val studentId = loaded.selectedStudentId
        val palette = WidgetColors.of(loaded.isDark, loaded.accent)

        val size = LocalSize.current
        val isCompact = size.width < 165.dp || size.height < 155.dp
        val outerPadding = if (isCompact) 10.dp else 12.dp

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ColorProvider(palette.surfaceBg))
                .cornerRadius(20.dp)
                .padding(outerPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.Start
        ) {
            if (state == null) {
                Box(
                    modifier = GlanceModifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    WidgetEmptyRow(
                        isRefreshing = isRefreshing,
                        palette = palette,
                        studentId = studentId
                    )
                }
            } else {
                val isCritical = state.attendanceStatus == OverallAttendanceStatus.CRITICAL
                val statusColor = if (isCritical) palette.criticalAccent else palette.onSurface
                val headerTitle = state.studentName.takeIf { it.isNotBlank() } ?: "Attendance"

                // 1. TOP HEADER: Name + Last Sync + Refresh
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = headerTitle,
                        style = TextStyle(
                            fontSize = if (isCompact) 12.5.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(palette.onSurface)
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(WidgetActions.openScreen("DASHBOARD", studentId))
                    )

                    if (state.lastUpdated.isNotEmpty()) {
                        Text(
                            text = state.lastUpdated,
                            style = TextStyle(
                                fontSize = if (isCompact) 8.sp else 9.sp,
                                color = ColorProvider(palette.onSurfaceVariant)
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.width(4.dp))
                    }

                    WidgetRefreshButton(
                        isRefreshing = isRefreshing,
                        palette = palette,
                        buttonSize = 22.dp,
                        spinnerSize = 12.dp,
                        iconSize = 14.sp
                    )
                }

                Spacer(modifier = GlanceModifier.height(if (isCompact) 2.dp else 4.dp))

                // Percentage + Status Badge
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(WidgetActions.openScreen("DASHBOARD", studentId)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f%%", state.attendancePercentage),
                        style = TextStyle(
                            fontSize = if (isCompact) 24.sp else 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(statusColor)
                        ),
                        maxLines = 1
                    )

                    Spacer(modifier = GlanceModifier.width(8.dp))

                    WidgetStatusBadge(
                        status = state.attendanceStatus,
                        palette = palette,
                        fontSize = if (isCompact) 8.5.sp else 9.sp,
                        horizontalPadding = 7.dp,
                        verticalPadding = 2.5.dp
                    )
                }

                Spacer(modifier = GlanceModifier.height(if (isCompact) 8.dp else 10.dp))

                // 2. MIDDLE SECTION: Skip / Attend Prediction Card
                val isCanSkip = !isCritical && state.periodsCanSkip > 0
                val skipBg = if (isCanSkip) palette.cardBg else palette.criticalBg
                val skipTextColor = if (isCanSkip) palette.onSurface else palette.criticalAccent
                val skipSubColor = if (isCanSkip) palette.onSurfaceVariant else palette.criticalAccent
                val badgeBg = if (isCanSkip) palette.safeBg else palette.criticalBg
                val badgeFg = if (isCanSkip) palette.safeAccent else palette.criticalAccent

                val mainNumberStr = if (isCanSkip) "${state.periodsCanSkip}" else "${state.periodsNeedToAttend}"
                val titleStr = if (isCanSkip) "Can Skip" else "Need Attend"
                val subtitleStr = if (isCanSkip) "Safe without drop" else "For target margin"

                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(skipBg))
                        .cornerRadius(14.dp)
                        .padding(horizontal = if (isCompact) 8.dp else 11.dp, vertical = if (isCompact) 6.dp else 8.dp)
                        .clickable(WidgetActions.openScreen("PREDICTION", studentId)),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = GlanceModifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .background(ColorProvider(badgeBg))
                                .cornerRadius(9.dp)
                                .padding(horizontal = if (isCompact) 7.dp else 9.dp, vertical = if (isCompact) 3.dp else 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mainNumberStr,
                                style = TextStyle(
                                    fontSize = if (isCompact) 16.sp else 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(badgeFg)
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.width(9.dp))

                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = titleStr,
                                style = TextStyle(
                                    fontSize = if (isCompact) 11.sp else 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(skipTextColor)
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = subtitleStr,
                                style = TextStyle(
                                    fontSize = if (isCompact) 8.5.sp else 9.5.sp,
                                    color = ColorProvider(skipSubColor)
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(if (isCompact) 6.dp else 8.dp))

                // 3. BOTTOM SECTION: Today's Attendance Card (Adaptive Period Chips)
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(palette.cardBg))
                        .cornerRadius(14.dp)
                        .padding(horizontal = if (isCompact) 8.dp else 11.dp, vertical = if (isCompact) 6.dp else 8.dp)
                        .clickable(WidgetActions.openScreen("TODAYS_REGISTER", studentId)),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        val rawTimeline = state.todayAttendanceTimeline
                        val presentsToday = rawTimeline.count { it == AttendanceStatus.PRESENT }
                        val absentsToday = rawTimeline.count { it == AttendanceStatus.ABSENT }

                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today",
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(palette.onSurfaceVariant)
                                ),
                                modifier = GlanceModifier.defaultWeight()
                            )
                            if (rawTimeline.isNotEmpty()) {
                                Text(
                                    text = "${presentsToday}P · ${absentsToday}A",
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ColorProvider(if (absentsToday > 0) palette.criticalAccent else palette.safeAccent)
                                    )
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        if (rawTimeline.isEmpty()) {
                            Text(
                                text = "No classes today",
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    color = ColorProvider(palette.onSurfaceVariant)
                                ),
                                maxLines = 1
                            )
                        } else {
                            val slotCount = maxOf(7, rawTimeline.size)
                            val chipSize = if (isCompact || slotCount >= 8) 14.dp else 17.dp
                            val chipCorner = if (isCompact || slotCount >= 8) 5.dp else 7.dp
                            val chipFont = if (isCompact || slotCount >= 8) 8.sp else 9.sp

                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (index in 0 until slotCount) {
                                    val status = if (index < rawTimeline.size) rawTimeline[index] else AttendanceStatus.UPCOMING
                                    Box(
                                        modifier = GlanceModifier.defaultWeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        WidgetPeriodChip(
                                            status = status,
                                            palette = palette,
                                            chipSize = chipSize,
                                            cornerRadius = chipCorner,
                                            fontSize = chipFont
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
        val isRefreshingKey = booleanPreferencesKey("is_refreshing")
        val lastUpdatedKey = longPreferencesKey("widget_last_updated_time")

        suspend fun updateAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(AttendanceWidget::class.java)
            if (ids.isEmpty()) return
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[isRefreshingKey] = false
                        this[lastUpdatedKey] = now
                    }
                }
                AttendanceWidget().update(context, id)
            }
        }
    }
}
