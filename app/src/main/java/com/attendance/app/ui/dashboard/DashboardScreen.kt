package com.attendance.app.ui.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.attendance.app.theme.LocalAppPalette
import com.attendance.app.ui.dashboard.components.GlassMenuCard
import com.attendance.app.ui.dashboard.components.PresentAttendanceGlassCard
import com.attendance.app.ui.dashboard.components.SafeToSkipGlassCard
import com.attendance.app.ui.dashboard.components.TodayAttendanceGlassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    onNavigateToAttendance: () -> Unit,
    onNavigateToTimetable: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToCalendar: () -> Unit,
    onNavigateToTable: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val attendanceState by viewModel.attendance.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val lastUpdated by viewModel.lastUpdated.collectAsState()
    val palette = LocalAppPalette.current
    val accent = palette.accent
    val currentAccountName by viewModel.currentAccountName.collectAsState()

    val scrollState = rememberScrollState()

    val infiniteTransition = rememberInfiniteTransition(label = "RefreshRotation")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "RotationAngle"
    )
    val animatedRotation = if (isRefreshing) rotation else 0f

    val rawRoll = attendanceState?.rollNumber ?: ""
    val cleanRoll = rawRoll.trim().trimStart(':').trim().uppercase()
    val studentDisplayName = currentAccountName ?: attendanceState?.studentName ?: "Student"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(palette.bgGradient))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = studentDisplayName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (cleanRoll.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(palette.pillBg)
                                .border(0.5.dp, palette.pillBorder, RoundedCornerShape(7.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = cleanRoll,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.pillBg)
                            .border(0.5.dp, palette.pillBorder, CircleShape)
                            .clickable { onNavigateToCalendar() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Calendar",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isRefreshing) accent.copy(alpha = 0.16f) else palette.pillBg)
                            .border(
                                0.5.dp,
                                if (isRefreshing) accent.copy(alpha = 0.4f) else palette.pillBorder,
                                CircleShape
                            )
                            .clickable(enabled = !isRefreshing) { viewModel.refresh() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = if (isRefreshing) accent else palette.textPrimary,
                            modifier = Modifier
                                .size(17.dp)
                                .graphicsLayer { rotationZ = animatedRotation }
                        )
                    }
                }
            }

            lastUpdated.takeIf { it > 0 }?.let { timestamp ->
                val format = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                Text(
                    text = "Last updated: ${format.format(Date(timestamp))}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textMuted,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }

            val currentData = attendanceState
            if (currentData == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Fetching attendance data...",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textSecondary
                        )
                    }
                }
            } else {
                val targetThreshold = viewModel.notificationThreshold.toDouble()

                PresentAttendanceGlassCard(
                    attendance = currentData,
                    targetThreshold = targetThreshold,
                    modifier = Modifier.fillMaxWidth()
                )

                SafeToSkipGlassCard(
                    attendance = currentData,
                    targetThreshold = targetThreshold,
                    modifier = Modifier.fillMaxWidth()
                )

                TodayAttendanceGlassCard(
                    attendance = currentData,
                    modifier = Modifier.fillMaxWidth(),
                    onNavigateToGrid = onNavigateToTable
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "ACTIONS & DETAILS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.textMuted,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassMenuCard(
                            title = "Subject Breakdown",
                            description = "Subject stats & details",
                            icon = Icons.AutoMirrored.Filled.List,
                            iconTint = accent,
                            iconBgColor = accent.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToAttendance
                        )
                        GlassMenuCard(
                            title = "Attendance Grid",
                            description = "Full register table",
                            icon = Icons.Default.GridView,
                            iconTint = palette.textPrimary,
                            iconBgColor = palette.pillBg,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTable
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassMenuCard(
                            title = "Class Schedule",
                            description = "Weekly timetable",
                            icon = Icons.Default.DateRange,
                            iconTint = palette.textPrimary,
                            iconBgColor = palette.pillBg,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToTimetable
                        )
                        GlassMenuCard(
                            title = "Calendar",
                            description = "Monthly history",
                            icon = Icons.Default.CalendarMonth,
                            iconTint = palette.textPrimary,
                            iconBgColor = palette.pillBg,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToCalendar
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GlassMenuCard(
                            title = "Settings",
                            description = "Preferences & threshold",
                            icon = Icons.Default.Settings,
                            iconTint = palette.textPrimary,
                            iconBgColor = palette.pillBg,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToSettings
                        )
                    }
                }
            }
        }
    }
}
