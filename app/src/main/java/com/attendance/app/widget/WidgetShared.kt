package com.attendance.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.attendance.app.MainActivity
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.model.AttendanceResponse
import com.attendance.app.data.model.AttendanceStatus
import com.attendance.app.data.model.AttendanceWidgetState
import com.attendance.app.data.model.OverallAttendanceStatus
import com.attendance.app.data.model.UserAccount
import com.attendance.app.theme.isReddishAccent
import kotlinx.serialization.json.Json

internal data class WidgetPalette(
    val surfaceBg: Color,
    val cardBg: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val safeAccent: Color,
    val safeBg: Color,
    val criticalAccent: Color,
    val criticalBg: Color,
    val holidayAccent: Color,
    val holidayBg: Color,
    val leaveAccent: Color,
    val leaveBg: Color,
    val neutralChipBg: Color
)

internal object WidgetColors {
    private val DarkPalette = WidgetPalette(
        surfaceBg = Color(0xFF09090B),
        cardBg = Color(0xFF18181B),
        onSurface = Color(0xFFFAFAFA),
        onSurfaceVariant = Color(0xFFA1A1AA),
        safeAccent = Color(0xFF34D399),
        safeBg = Color(0xFF064E3B),
        criticalAccent = Color(0xFFF87171),
        criticalBg = Color(0xFF450A0A),
        holidayAccent = Color(0xFF60A5FA),
        holidayBg = Color(0xFF1E3A8A),
        leaveAccent = Color(0xFFFB923C),
        leaveBg = Color(0xFF451A03),
        neutralChipBg = Color(0xFF27272A)
    )

    private val LightPalette = WidgetPalette(
        surfaceBg = Color(0xFFFFFFFF),
        cardBg = Color(0xFFF4F4F5),
        onSurface = Color(0xFF09090B),
        onSurfaceVariant = Color(0xFF71717A),
        safeAccent = Color(0xFF059669),
        safeBg = Color(0xFFD1FAE5),
        criticalAccent = Color(0xFFDC2626),
        criticalBg = Color(0xFFFEF2F2),
        holidayAccent = Color(0xFF2563EB),
        holidayBg = Color(0xFFDBEAFE),
        leaveAccent = Color(0xFFEA580C),
        leaveBg = Color(0xFFFFEDD5),
        neutralChipBg = Color(0xFFE4E4E7)
    )

    fun of(isDark: Boolean, accent: Color? = null): WidgetPalette {
        val base = if (isDark) DarkPalette else LightPalette
        if (accent == null) return base

        val resolvedAccent = if (!isDark && accent == Color(0xFFE4E4E7)) {
            Color(0xFF18181B)
        } else {
            accent
        }
        val safeColor = if (resolvedAccent.isReddishAccent()) base.safeAccent else resolvedAccent
        val safeBgColor = if (resolvedAccent.isReddishAccent()) base.safeBg else safeColor.copy(alpha = if (isDark) 0.18f else 0.12f)

        return base.copy(
            safeAccent = safeColor,
            safeBg = safeBgColor,
            holidayAccent = base.onSurfaceVariant,
            holidayBg = base.neutralChipBg,
            leaveAccent = base.onSurfaceVariant,
            leaveBg = base.neutralChipBg
        )
    }
}

internal data class WidgetLoadedData(
    val state: AttendanceWidgetState?,
    val selectedStudentId: String?,
    val darkModeSetting: String,
    val isDark: Boolean,
    val threshold: Int,
    val accent: Color?
)

internal object WidgetDataLoader {
    private val sharedJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun load(context: Context, overrideStudentId: String?): WidgetLoadedData {
        val securePrefs = SecurePreferences.getInstance(context)
        val selectedStudentId = overrideStudentId ?: securePrefs.studentId
        val darkMode = securePrefs.darkMode
        val isDark = WidgetThemeHelper.isDarkTheme(context, darkMode)
        val threshold = securePrefs.notificationThreshold
        val accent = securePrefs.accentColor?.let { hex ->
            runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull()
        }

        if (selectedStudentId.isNullOrBlank()) {
            return WidgetLoadedData(
                state = null,
                selectedStudentId = null,
                darkModeSetting = darkMode,
                isDark = isDark,
                threshold = threshold,
                accent = accent
            )
        }

        val cachedJson = securePrefs.getAttendanceCache(selectedStudentId)
        if (cachedJson.isNullOrBlank()) {
            return WidgetLoadedData(
                state = null,
                selectedStudentId = selectedStudentId,
                darkModeSetting = darkMode,
                isDark = isDark,
                threshold = threshold,
                accent = accent
            )
        }

        val displayName = securePrefs.accountsJson?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching {
                sharedJson.decodeFromString<List<UserAccount>>(raw)
                    .firstOrNull { it.studentId == selectedStudentId }
                    ?.displayName
            }.getOrNull()
        }

        val response = runCatching {
            sharedJson.decodeFromString<AttendanceResponse>(cachedJson)
        }.getOrNull()

        val studentLastUpdated = securePrefs.getLastUpdated(selectedStudentId)
        val widgetState = response?.toWidgetState(
            targetThreshold = threshold.toDouble(),
            lastUpdatedMillis = studentLastUpdated,
            customName = displayName
        )

        return WidgetLoadedData(
            state = widgetState,
            selectedStudentId = selectedStudentId,
            darkModeSetting = darkMode,
            isDark = isDark,
            threshold = threshold,
            accent = accent
        )
    }
}

internal object WidgetActions {
    private val targetScreenKey = ActionParameters.Key<String>("target_screen")
    private val studentIdKey = ActionParameters.Key<String>("selected_student_id")

    fun openScreen(targetScreen: String, studentId: String? = null): Action {
        val params = buildList {
            add(targetScreenKey to targetScreen)
            if (!studentId.isNullOrBlank()) {
                add(studentIdKey to studentId)
            }
        }
        return actionStartActivity<MainActivity>(
            actionParametersOf(*params.toTypedArray())
        )
    }
}

internal class SharedWidgetRefreshCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: androidx.glance.GlanceId, parameters: ActionParameters) {
        WidgetRefreshHelper.triggerRefresh(context)
    }
}

@Composable
internal fun WidgetRefreshButton(
    isRefreshing: Boolean,
    palette: WidgetPalette,
    buttonSize: Dp = 24.dp,
    spinnerSize: Dp = 14.dp,
    iconSize: TextUnit = 15.sp
) {
    Box(
        modifier = GlanceModifier
            .size(buttonSize)
            .cornerRadius(buttonSize / 2)
            .clickable(actionRunCallback<SharedWidgetRefreshCallback>()),
        contentAlignment = Alignment.Center
    ) {
        if (isRefreshing) {
            CircularProgressIndicator(
                color = ColorProvider(palette.onSurface),
                modifier = GlanceModifier.size(spinnerSize)
            )
        } else {
            Text(
                text = "↻",
                style = TextStyle(
                    fontSize = iconSize,
                    fontWeight = FontWeight.Bold,
                    color = ColorProvider(palette.onSurfaceVariant),
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}

@Composable
internal fun WidgetStatusBadge(
    status: OverallAttendanceStatus,
    palette: WidgetPalette,
    fontSize: TextUnit = 8.sp,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 2.dp
) {
    val isCritical = status == OverallAttendanceStatus.CRITICAL
    val bg = if (isCritical) palette.criticalBg else palette.safeBg
    val fg = if (isCritical) palette.criticalAccent else palette.safeAccent
    val label = when (status) {
        OverallAttendanceStatus.SAFE -> "SAFE"
        OverallAttendanceStatus.WARNING -> "WARN"
        OverallAttendanceStatus.CRITICAL -> "CRITICAL"
    }

    Box(
        modifier = GlanceModifier
            .background(ColorProvider(bg))
            .cornerRadius(6.dp)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = ColorProvider(fg)
            )
        )
    }
}

@Composable
internal fun WidgetPeriodChip(
    status: AttendanceStatus,
    palette: WidgetPalette,
    chipSize: Dp,
    cornerRadius: Dp,
    fontSize: TextUnit
) {
    val (bg, fg, symbol) = when (status) {
        AttendanceStatus.PRESENT -> Triple(palette.safeBg, palette.safeAccent, "P")
        AttendanceStatus.ABSENT -> Triple(palette.criticalBg, palette.criticalAccent, "A")
        AttendanceStatus.HOLIDAY -> Triple(palette.holidayBg, palette.holidayAccent, "H")
        AttendanceStatus.LEAVE -> Triple(palette.leaveBg, palette.leaveAccent, "L")
        AttendanceStatus.UPCOMING -> Triple(palette.neutralChipBg, palette.onSurfaceVariant, "-")
    }

    Box(
        modifier = GlanceModifier
            .size(chipSize)
            .background(ColorProvider(bg))
            .cornerRadius(cornerRadius),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            style = TextStyle(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = ColorProvider(fg),
                textAlign = TextAlign.Center
            )
        )
    }
}

@Composable
internal fun WidgetEmptyRow(
    isRefreshing: Boolean,
    palette: WidgetPalette,
    studentId: String?,
    fontSize: TextUnit = 12.sp
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(WidgetActions.openScreen("DASHBOARD", studentId)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isRefreshing) "Syncing attendance..." else "Tap to log in",
            style = TextStyle(
                fontSize = fontSize,
                color = ColorProvider(palette.onSurfaceVariant),
                textAlign = TextAlign.Start
            ),
            modifier = GlanceModifier.defaultWeight()
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        WidgetRefreshButton(
            isRefreshing = isRefreshing,
            palette = palette
        )
    }
}
