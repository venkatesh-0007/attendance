package com.attendance.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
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
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.attendance.app.data.model.AttendanceStatus
import com.attendance.app.data.model.AttendanceWidgetState
import com.attendance.app.data.model.OverallAttendanceStatus
import java.util.Locale

class DashboardWidget : GlanceAppWidget() {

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
                DashboardContent(loaded, isRefreshing)
            }
        }
    }

    @Composable
    private fun DashboardContent(
        loaded: WidgetLoadedData,
        isRefreshing: Boolean
    ) {
        val state = loaded.state
        val studentId = loaded.selectedStudentId
        val palette = WidgetColors.of(loaded.isDark, loaded.accent)

        val size = LocalSize.current
        val isCompact = size.height < 145.dp || size.width < 245.dp
        val outerPadding = if (isCompact) 10.dp else 13.dp
        val cardGap = if (isCompact) 7.dp else 9.dp

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(ColorProvider(palette.surfaceBg))
                .cornerRadius(22.dp)
                .padding(outerPadding),
            verticalAlignment = Alignment.Top
        ) {
            // Header Row: Student Name | Last Sync + Refresh
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(WidgetActions.openScreen("DASHBOARD", studentId))
                ) {
                    val mainTitle = state?.studentName?.takeIf { it.isNotBlank() } ?: "Dashboard"
                    Text(
                        text = mainTitle,
                        style = TextStyle(
                            fontSize = if (isCompact) 13.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorProvider(palette.onSurface)
                        ),
                        maxLines = 1
                    )
                    if (!isCompact) {
                        Text(
                            text = "Attendance Overview",
                            style = TextStyle(
                                fontSize = 10.sp,
                                color = ColorProvider(palette.onSurfaceVariant)
                            ),
                            maxLines = 1
                        )
                    }
                }

                if (state != null && state.lastUpdated.isNotEmpty()) {
                    Text(
                        text = state.lastUpdated,
                        style = TextStyle(
                            fontSize = 9.sp,
                            color = ColorProvider(palette.onSurfaceVariant)
                        ),
                        modifier = GlanceModifier.padding(end = 4.dp)
                    )
                }

                WidgetRefreshButton(
                    isRefreshing = isRefreshing,
                    palette = palette,
                    buttonSize = 24.dp,
                    spinnerSize = 14.dp,
                    iconSize = 15.sp
                )
            }

            Spacer(modifier = GlanceModifier.height(if (isCompact) 6.dp else 8.dp))

            if (state == null) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(palette.cardBg))
                        .cornerRadius(18.dp)
                        .padding(14.dp),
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

                // 1. OVERALL PERCENTAGE GAUGE CARD
                val gaugeSize = if (isCompact) 64.dp else 72.dp
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .background(ColorProvider(palette.cardBg))
                        .cornerRadius(18.dp)
                        .padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = if (isCompact) 8.dp else 10.dp)
                        .clickable(WidgetActions.openScreen("DASHBOARD", studentId)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = GlanceModifier.size(gaugeSize)
                        ) {
                            val safeArcArgb = palette.safeAccent.toArgb()
                            val gaugeBitmap = remember(state.attendancePercentage, loaded.threshold, loaded.isDark, safeArcArgb) {
                                createCircularGaugeBitmap(
                                    percentage = state.attendancePercentage,
                                    threshold = loaded.threshold,
                                    isDark = loaded.isDark,
                                    safeArcArgb = safeArcArgb
                                )
                            }
                            Image(
                                provider = ImageProvider(gaugeBitmap),
                                contentDescription = "Attendance Gauge",
                                modifier = GlanceModifier.size(gaugeSize)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f%%", state.attendancePercentage),
                                    style = TextStyle(
                                        fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ColorProvider(statusColor)
                                    )
                                )
                                Spacer(modifier = GlanceModifier.height(1.dp))
                                WidgetStatusBadge(
                                    status = state.attendanceStatus,
                                    palette = palette,
                                    fontSize = 7.sp,
                                    horizontalPadding = 4.dp,
                                    verticalPadding = 1.dp
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.width(if (isCompact) 9.dp else 12.dp))

                        // Middle: Presents, Absents & Target Margin
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                InfoMetric("Present", "${state.attendedClasses}", palette, palette.onSurface)
                                Spacer(modifier = GlanceModifier.width(12.dp))
                                val absents = (state.heldClasses - state.attendedClasses).coerceAtLeast(0)
                                val absColor = if (absents > 0) palette.criticalAccent else palette.onSurface
                                InfoMetric("Absent", "$absents", palette, absColor)
                            }

                            if (state.targetMargin.isNotEmpty()) {
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                Text(
                                    text = state.targetMargin,
                                    style = TextStyle(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ColorProvider(palette.onSurfaceVariant)
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.width(8.dp))

                        // Right: Skip / Attend Prediction Pill
                        PredictionPill(state = state, isCritical = isCritical, palette = palette, studentId = studentId, isCompact = isCompact)
                    }
                }

                Spacer(modifier = GlanceModifier.height(cardGap))

                // 2. TODAY'S ATTENDANCE TIMELINE CARD
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(palette.cardBg))
                        .cornerRadius(18.dp)
                        .padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = if (isCompact) 8.dp else 9.dp)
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
                                text = "Today's Attendance",
                                style = TextStyle(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ColorProvider(palette.onSurface)
                                ),
                                modifier = GlanceModifier.defaultWeight()
                            )
                            if (rawTimeline.isNotEmpty()) {
                                Text(
                                    text = "${presentsToday}P · ${absentsToday}A",
                                    style = TextStyle(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ColorProvider(if (absentsToday > 0) palette.criticalAccent else palette.safeAccent)
                                    )
                                )
                            }
                        }

                        Spacer(modifier = GlanceModifier.height(if (isCompact) 4.dp else 6.dp))

                        if (rawTimeline.isEmpty()) {
                            Text(
                                text = "No classes scheduled today",
                                style = TextStyle(
                                    fontSize = 10.5.sp,
                                    color = ColorProvider(palette.onSurfaceVariant)
                                )
                            )
                        } else {
                            val slotCount = maxOf(7, rawTimeline.size)
                            val chipSize = when {
                                slotCount >= 8 || isCompact -> 17.dp
                                else -> 19.dp
                            }
                            val periodFontSize = if (slotCount >= 8 || isCompact) 7.sp else 7.5.sp
                            val chipFontSize = if (slotCount >= 8 || isCompact) 8.5.sp else 9.5.sp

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
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "P${index + 1}",
                                                style = TextStyle(
                                                    fontSize = periodFontSize,
                                                    color = ColorProvider(palette.onSurfaceVariant)
                                                )
                                            )
                                            Spacer(modifier = GlanceModifier.height(2.dp))
                                            WidgetPeriodChip(
                                                status = status,
                                                palette = palette,
                                                chipSize = chipSize,
                                                cornerRadius = 6.dp,
                                                fontSize = chipFontSize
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
    }

    @Composable
    private fun InfoMetric(label: String, value: String, palette: WidgetPalette, valueColor: Color) {
        Column {
            Text(
                text = label,
                style = TextStyle(
                    fontSize = 8.5.sp,
                    color = ColorProvider(palette.onSurfaceVariant)
                )
            )
            Text(
                text = value,
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColorProvider(valueColor)
                )
            )
        }
    }

    @Composable
    private fun PredictionPill(
        state: AttendanceWidgetState,
        isCritical: Boolean,
        palette: WidgetPalette,
        studentId: String?,
        isCompact: Boolean
    ) {
        val isCanSkip = !isCritical && state.periodsCanSkip > 0
        val predBg = if (isCanSkip) palette.safeBg else palette.criticalBg
        val predTextColor = if (isCanSkip) palette.safeAccent else palette.criticalAccent
        val predTitle = if (isCanSkip) "Can Skip" else "Need Attend"
        val predNum = if (isCanSkip) "${state.periodsCanSkip}" else "${state.periodsNeedToAttend}"

        Box(
            modifier = GlanceModifier
                .background(ColorProvider(predBg))
                .cornerRadius(14.dp)
                .padding(horizontal = if (isCompact) 8.dp else 10.dp, vertical = if (isCompact) 6.dp else 8.dp)
                .clickable(WidgetActions.openScreen("PREDICTION", studentId)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = predNum,
                    style = TextStyle(
                        fontSize = if (isCompact) 16.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(predTextColor)
                    )
                )
                Text(
                    text = predTitle,
                    style = TextStyle(
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorProvider(predTextColor)
                    ),
                    maxLines = 1
                )
            }
        }
    }

    private fun createCircularGaugeBitmap(
        percentage: Double,
        threshold: Int,
        isDark: Boolean,
        safeArcArgb: Int
    ): Bitmap {
        // 144px is crisp at 72dp (2x/3x density) while using ~48% less Binder IPC memory than 200px
        val sizePx = 144
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokeWidth = 12f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            this.strokeWidth = strokeWidth
        }

        val inset = strokeWidth / 2f + 4f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        paint.color = if (isDark) 0xFF27272A.toInt() else 0xFFE4E4E7.toInt()
        canvas.drawArc(rect, 0f, 360f, false, paint)

        paint.color = if (percentage >= threshold) {
            safeArcArgb
        } else {
            if (isDark) 0xFFEF4444.toInt() else 0xFFDC2626.toInt()
        }
        val sweepAngle = ((percentage / 100.0) * 360.0).coerceIn(0.0, 360.0).toFloat()
        canvas.drawArc(rect, -90f, sweepAngle, false, paint)

        return bitmap
    }

    companion object {
        val isRefreshingKey = booleanPreferencesKey("dashboard_is_refreshing")
        val lastUpdatedKey = longPreferencesKey("widget_last_updated_time")

        suspend fun updateAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(DashboardWidget::class.java)
            if (ids.isEmpty()) return
            val now = System.currentTimeMillis()
            ids.forEach { id ->
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, id) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[isRefreshingKey] = false
                        this[lastUpdatedKey] = now
                    }
                }
                DashboardWidget().update(context, id)
            }
        }
    }
}
