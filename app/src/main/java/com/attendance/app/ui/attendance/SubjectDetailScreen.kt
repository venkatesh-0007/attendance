package com.attendance.app.ui.attendance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.attendance.app.theme.LocalAppPalette
import com.attendance.app.ui.dashboard.components.LiquidGlassCard
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subjectName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AttendanceViewModel = hiltViewModel()
) {
    val attendanceState by viewModel.attendance.collectAsState()
    val palette = LocalAppPalette.current
    val accent = palette.accent

    val matchedSubject = attendanceState?.subjectwiseSummary?.firstOrNull {
        it.subjectName.equals(subjectName, ignoreCase = true)
    }

    var simDelta by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        subjectName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
            if (matchedSubject == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Subject details not found.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    matchedSubject.let {
                        val threshold = viewModel.notificationThreshold
                        val attended = it.attended
                        val held = it.held
                        val percentage = it.percentageDouble
                        val isSafe = percentage >= threshold
                        val statusColor = if (isSafe) palette.positive else palette.critical

                        val estimatorText = if (!isSafe) {
                            val needed = it.needToAttendForThreshold(threshold.toDouble())
                            if (needed > 0) {
                                "You need to attend the next $needed classes consecutively to reach your target of $threshold%."
                            } else {
                                "You are currently below your target of $threshold%."
                            }
                        } else {
                            val canMiss = it.canSkipForThreshold(threshold.toDouble())
                            if (canMiss == 0) {
                                "You are exactly on track. You cannot afford to miss any upcoming classes without falling below $threshold%."
                            } else {
                                "You can safely miss the next $canMiss classes without falling below your target of $threshold%."
                            }
                        }

                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Attended",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textSecondary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            "$attended",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Held",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textSecondary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            "$held",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.textPrimary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Percentage",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.textSecondary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = it.displayPercentage,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Black,
                                            color = statusColor
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = statusColor.copy(alpha = 0.10f),
                                borderBrush = Brush.linearGradient(
                                    listOf(
                                        statusColor.copy(alpha = 0.35f),
                                        statusColor.copy(alpha = 0.15f)
                                    )
                                ),
                                contentPadding = PaddingValues(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Attendance Estimator",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                    Text(
                                        text = estimatorText,
                                        fontSize = 13.5.sp,
                                        color = palette.textPrimary,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }

                        item {
                            val newAttended = if (simDelta > 0) attended + simDelta else attended
                            val newHeld = held + kotlin.math.abs(simDelta)
                            val projectedPct = if (newHeld > 0) (newAttended.toDouble() / newHeld) * 100.0 else 0.0
                            val simSafe = projectedPct >= threshold
                            val targetFactor = threshold / 100.0
                            val simCanSkip = if (newHeld > 0 && simSafe && targetFactor > 0.0) {
                                maxOf(0, kotlin.math.floor((newAttended - targetFactor * newHeld) / targetFactor).toInt())
                            } else 0
                            val simNeed = if (newHeld > 0 && !simSafe && (1.0 - targetFactor) > 0.0) {
                                maxOf(0, kotlin.math.ceil((targetFactor * newHeld - newAttended) / (1.0 - targetFactor)).toInt())
                            } else 0

                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(18.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Interactive Bunk Simulator",
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )

                                    Text(
                                        text = "Simulate attending or skipping upcoming classes to calculate your future percentage.",
                                        fontSize = 13.sp,
                                        color = palette.textSecondary
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.pillBg)
                                                    .border(0.5.dp, palette.pillBorder, CircleShape)
                                                    .clickable { simDelta-- },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Remove,
                                                    contentDescription = "Decrease",
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = when {
                                                    simDelta > 0 -> "+$simDelta Attend"
                                                    simDelta < 0 -> "$simDelta Skip"
                                                    else -> "0 (Current)"
                                                },
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.14f))
                                                    .border(0.5.dp, accent.copy(alpha = 0.35f), CircleShape)
                                                    .clickable { simDelta++ },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = "Increase",
                                                    tint = accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = String.format(Locale.getDefault(), "%.2f%%", projectedPct),
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Black,
                                                color = if (simSafe) palette.positive else palette.critical
                                            )
                                            Text(
                                                text = if (simSafe) "Can skip $simCanSkip" else "Need $simNeed",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (simSafe) palette.textSecondary else palette.critical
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
}
