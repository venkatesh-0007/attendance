package com.attendance.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.attendance.app.theme.LocalAppPalette
import com.attendance.app.ui.attendance.AttendanceViewModel
import com.attendance.app.ui.dashboard.components.LiquidGlassCard
import com.attendance.app.util.PdfExporter
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceCalendarScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AttendanceViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val attendanceState by viewModel.attendance.collectAsState()
    val palette = LocalAppPalette.current
    val accent = palette.accent

    val calendar = remember { Calendar.getInstance() }
    val currentMonthName = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time) }

    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthCalendar = remember(calendar, attendanceState) {
        val list = mutableListOf<CalendarDayInfo>()
        val calCopy = calendar.clone() as Calendar
        val currentMonth = calCopy.get(Calendar.MONTH)
        val currentYear = calCopy.get(Calendar.YEAR)

        for (day in 1..daysInMonth) {
            calCopy.set(currentYear, currentMonth, day)
            val dateStr = String.format(Locale.US, "%02d/%02d", day, currentMonth + 1)
            val (presents, absents) = attendanceState?.getTodaySummary(dateStr) ?: (0 to 0)

            val status = when {
                presents > 0 && absents == 0 -> DayStatus.ALL_PRESENT
                absents > 0 -> DayStatus.HAS_ABSENT
                else -> DayStatus.NO_CLASSES
            }
            list.add(CalendarDayInfo(day, dateStr, status, presents, absents))
        }
        list
    }

    var selectedDayInfo by remember { mutableStateOf<CalendarDayInfo?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Attendance Calendar",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        color = palette.textPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary
                        )
                    }
                },
                actions = {
                    attendanceState?.let { data ->
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f))
                                .border(0.5.dp, accent.copy(alpha = 0.35f), CircleShape)
                                .clickable { PdfExporter.generateAndSharePdf(context, data) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = "Export PDF",
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.bgDeep
                )
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(palette.bgGradient))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentMonthName,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.textPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendBadge("Present", palette.positive, palette.textSecondary)
                            LegendBadge("Absent", palette.critical, palette.textSecondary)
                        }
                    }
                }

                val daysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    daysOfWeek.forEach { dayLabel ->
                        Text(
                            text = dayLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textMuted,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(monthCalendar, key = { it.dayNumber }) { dayInfo ->
                        CalendarDayCell(dayInfo = dayInfo, onClick = { selectedDayInfo = dayInfo })
                    }
                }
            }
        }
    }

    selectedDayInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { selectedDayInfo = null },
            containerColor = palette.surface,
            shape = RoundedCornerShape(22.dp),
            confirmButton = {
                TextButton(onClick = { selectedDayInfo = null }) {
                    Text("Close", color = accent, fontWeight = FontWeight.Bold)
                }
            },
            title = {
                Text(
                    text = "Date: ${info.dateStr}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Classes Attended:", fontSize = 13.5.sp, color = palette.textSecondary)
                        Text("${info.presents} Periods", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = palette.positive)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Classes Missed:", fontSize = 13.5.sp, color = palette.textSecondary)
                        Text(
                            "${info.absents} Periods",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (info.absents > 0) palette.critical else palette.textMuted
                        )
                    }
                }
            }
        )
    }
}

enum class DayStatus { ALL_PRESENT, HAS_ABSENT, NO_CLASSES }

data class CalendarDayInfo(
    val dayNumber: Int,
    val dateStr: String,
    val status: DayStatus,
    val presents: Int,
    val absents: Int
)

@Composable
fun CalendarDayCell(dayInfo: CalendarDayInfo, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val dotColor = when (dayInfo.status) {
        DayStatus.ALL_PRESENT -> palette.positive
        DayStatus.HAS_ABSENT -> palette.critical
        DayStatus.NO_CLASSES -> palette.textMuted.copy(alpha = 0.25f)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(
                0.75.dp,
                Brush.linearGradient(listOf(palette.borderTop, palette.borderMid, palette.borderBottom)),
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${dayInfo.dayNumber}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
fun LegendBadge(label: String, color: Color, labelColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor
        )
    }
}
