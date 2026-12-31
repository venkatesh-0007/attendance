package com.attendance.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.attendance.app.data.model.AttendanceStatus
import com.attendance.app.data.model.TodayGridSubjectRecord
import com.attendance.app.theme.LocalAppPalette
import com.attendance.app.ui.attendance.AttendanceViewModel
import com.attendance.app.ui.dashboard.components.LiquidGlassCard
import com.attendance.app.util.PdfExporter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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

    var monthOffset by remember { mutableIntStateOf(0) }

    val activeCalendar = remember(monthOffset) {
        (Calendar.getInstance().clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }

    val currentMonthName = remember(activeCalendar) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(activeCalendar.time)
    }

    val calendarGridItems = remember(activeCalendar, attendanceState) {
        val list = mutableListOf<CalendarCellItem>()
        val calCopy = activeCalendar.clone() as Calendar
        val currentMonth = calCopy.get(Calendar.MONTH)
        val currentYear = calCopy.get(Calendar.YEAR)
        val daysInMonth = calCopy.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Monday = 0 .. Sunday = 6
        val firstDayOfWeek = calCopy.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = (firstDayOfWeek - Calendar.MONDAY + 7) % 7
        repeat(leadingEmpty) { idx ->
            list.add(CalendarCellItem.Placeholder("empty_$idx"))
        }

        for (day in 1..daysInMonth) {
            val dateStr = String.format(Locale.US, "%02d/%02d", day, currentMonth + 1)
            val details = attendanceState?.getDayGridDetails(dateStr)
            val timeline = details?.timeline ?: emptyList()
            val presents = details?.presentCount ?: 0
            val absents = details?.absentCount ?: 0
            val holidays = timeline.count { it == AttendanceStatus.HOLIDAY }
            val leaves = timeline.count { it == AttendanceStatus.LEAVE }

            val status = when {
                absents > 0 -> DayStatus.HAS_ABSENT
                presents > 0 -> DayStatus.ALL_PRESENT
                leaves > 0 -> DayStatus.LEAVE
                holidays > 0 -> DayStatus.HOLIDAY
                else -> DayStatus.NO_CLASSES
            }

            list.add(
                CalendarCellItem.Day(
                    CalendarDayInfo(
                        dayNumber = day,
                        dateStr = dateStr,
                        status = status,
                        presents = presents,
                        absents = absents,
                        holidays = holidays,
                        leaves = leaves,
                        records = details?.records ?: emptyList()
                    )
                )
            )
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.pillBg)
                                    .clickable { monthOffset -= 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Month",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = currentMonthName,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.textPrimary
                            )

                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(palette.pillBg)
                                    .clickable { monthOffset += 1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Month",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LegendBadge("P", palette.positive, palette.textSecondary)
                            LegendBadge("A", palette.critical, palette.textSecondary)
                            LegendBadge("H/L", accent, palette.textSecondary)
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
                    items(
                        items = calendarGridItems,
                        key = { item ->
                            when (item) {
                                is CalendarCellItem.Placeholder -> item.id
                                is CalendarCellItem.Day -> "day_${item.info.dateStr}"
                            }
                        }
                    ) { item ->
                        when (item) {
                            is CalendarCellItem.Placeholder -> Spacer(modifier = Modifier.aspectRatio(1f))
                            is CalendarCellItem.Day -> CalendarDayCell(
                                dayInfo = item.info,
                                onClick = { selectedDayInfo = item.info }
                            )
                        }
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
                    if (info.holidays > 0 || info.leaves > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Holiday / Leave:", fontSize = 13.5.sp, color = palette.textSecondary)
                            Text(
                                "${info.holidays}H / ${info.leaves}L",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }

                    if (info.records.isNotEmpty()) {
                        HorizontalDivider(color = palette.hairlineBorder, thickness = 0.5.dp)
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 200.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(info.records) { rec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = rec.subjectName,
                                        fontSize = 12.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = rec.statusString.uppercase(),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = when (rec.status) {
                                            AttendanceStatus.PRESENT -> palette.positive
                                            AttendanceStatus.ABSENT -> palette.critical
                                            else -> accent
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

sealed interface CalendarCellItem {
    data class Placeholder(val id: String) : CalendarCellItem
    data class Day(val info: CalendarDayInfo) : CalendarCellItem
}

enum class DayStatus { ALL_PRESENT, HAS_ABSENT, HOLIDAY, LEAVE, NO_CLASSES }

data class CalendarDayInfo(
    val dayNumber: Int,
    val dateStr: String,
    val status: DayStatus,
    val presents: Int,
    val absents: Int,
    val holidays: Int = 0,
    val leaves: Int = 0,
    val records: List<TodayGridSubjectRecord> = emptyList()
)

@Composable
fun CalendarDayCell(dayInfo: CalendarDayInfo, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val dotColor = when (dayInfo.status) {
        DayStatus.ALL_PRESENT -> palette.positive
        DayStatus.HAS_ABSENT -> palette.critical
        DayStatus.HOLIDAY, DayStatus.LEAVE -> palette.accent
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor
        )
    }
}
