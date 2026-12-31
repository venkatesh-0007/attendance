package com.attendance.app.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.attendance.app.theme.LocalAppPalette
import com.attendance.app.ui.dashboard.components.GlassMenuCard
import com.attendance.app.ui.dashboard.components.LiquidGlassCard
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
    val context = LocalContext.current
    val attendanceState by viewModel.attendance.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val refreshError by viewModel.refreshError.collectAsState()
    val lastUpdated by viewModel.lastUpdated.collectAsState()
    val savedAccounts by viewModel.savedAccounts.collectAsState()
    val currentAccount by viewModel.currentAccount.collectAsState()
    val palette = LocalAppPalette.current
    val accent = palette.accent
    val currentAccountName by viewModel.currentAccountName.collectAsState()

    val scrollState = rememberScrollState()
    var showAccountSwitcher by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(attendanceState) {
        if (attendanceState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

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
                Box(modifier = Modifier.weight(1f, fill = false)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = savedAccounts.size > 1) {
                                showAccountSwitcher = true
                            }
                            .padding(vertical = 2.dp)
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

                        if (savedAccounts.size > 1) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Switch Account",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showAccountSwitcher,
                        onDismissRequest = { showAccountSwitcher = false },
                        modifier = Modifier.background(palette.surfaceVariant)
                    ) {
                        savedAccounts.forEach { account ->
                            val isSelected = account.studentId == currentAccount?.studentId
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = account.displayName,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = account.studentId,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.textSecondary
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Active",
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    showAccountSwitcher = false
                                    viewModel.switchAccount(account.studentId)
                                }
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

            AnimatedVisibility(visible = currentData != null && !refreshError.isNullOrBlank()) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    backgroundColor = palette.critical.copy(alpha = 0.10f),
                    borderBrush = Brush.linearGradient(
                        listOf(palette.critical.copy(alpha = 0.4f), palette.critical.copy(alpha = 0.15f))
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = palette.critical,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = refreshError ?: "Offline — showing cached data",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { viewModel.refresh() },
                            enabled = !isRefreshing,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
                        }
                    }
                }
            }

            if (currentData == null) {
                if (isRefreshing || refreshError.isNullOrBlank()) {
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
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = palette.critical,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Unable to Load Attendance",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = refreshError ?: "Please check your internet connection and try again.",
                                fontSize = 13.sp,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = { viewModel.refresh() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = palette.onAccent
                                )
                            ) {
                                Text("Try Again", fontWeight = FontWeight.Bold)
                            }
                        }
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
                            description = "Preferences & updates",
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
