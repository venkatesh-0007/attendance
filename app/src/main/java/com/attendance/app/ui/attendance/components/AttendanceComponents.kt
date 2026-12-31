package com.attendance.app.ui.attendance.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.app.data.model.SimulationResult
import com.attendance.app.data.model.SubjectSummary
import com.attendance.app.theme.LocalAppPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubjectCard(subject: SubjectSummary, threshold: Int, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    val percentage = subject.percentageDouble
    val isSafe = percentage >= threshold.toDouble()
    val statusColor = if (isSafe) palette.positive else palette.critical
    val progressGradient = Brush.horizontalGradient(
        listOf(statusColor.copy(alpha = 0.8f), statusColor)
    )
    val canSkip = subject.canSkipForThreshold(threshold.toDouble())
    val needAttend = subject.needToAttendForThreshold(threshold.toDouble())

    val targetProgress = (percentage / 100f).coerceIn(0.0, 1.0).toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 800),
        label = "SubjectProgressAnimation"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "SubjectCardPress"
    )
    val shadowAlpha = if (palette.isDark) 0.4f else 0.07f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (palette.isDark) 6.dp else 3.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(palette.borderTop, palette.borderMid, palette.borderBottom)
                ),
                RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.textPrimary.copy(alpha = 0.14f)),
                onClick = onClick
            )
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject.subjectName,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
                Text(
                    text = subject.displayPercentage,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.3).sp,
                    color = if (isSafe) palette.textPrimary else palette.critical,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
            ) {
                val totalWidth = maxWidth
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(palette.pillBg)
                        .border(0.5.dp, palette.hairlineBorder, RoundedCornerShape(3.5.dp))
                )
                Box(
                    modifier = Modifier
                        .width(totalWidth * animatedProgress)
                        .height(7.dp)
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(progressGradient)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.pillBg)
                        .border(0.5.dp, palette.pillBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Attended: ${subject.attended} / ${subject.held}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(0.5.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    val badgeText = when {
                        isSafe && canSkip > 0 -> "Skip $canSkip"
                        isSafe -> "On Track"
                        needAttend > 0 -> "Need $needAttend"
                        else -> "Low Attendance"
                    }
                    Text(
                        text = badgeText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }
        }
    }
}

@Composable
fun AttendanceSimulatorCard(
    simResult: SimulationResult,
    simulatedLeaves: List<Long>,
    simulatedHolidays: List<Long>,
    additionalSkippedPeriods: Int,
    onAddLeaveClick: () -> Unit,
    onRemoveDate: (Long) -> Unit,
    onIncrementSkipped: () -> Unit,
    onDecrementSkipped: () -> Unit,
    onResetClick: () -> Unit,
    threshold: Double = 75.0,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val isSafe = simResult.simulatedPercentage >= threshold
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val accent = palette.accent
    val statusColor = if (isSafe) palette.positive else palette.critical
    val shadowAlpha = if (palette.isDark) 0.45f else 0.08f
    val hasChanges = simulatedLeaves.isNotEmpty() || simulatedHolidays.isNotEmpty() || additionalSkippedPeriods > 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 6.dp else 4.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(palette.borderTop, palette.borderMid, palette.borderBottom)
                ),
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = "Leave Simulator",
                            tint = accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "Leave & Bunk Simulator",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }

                if (hasChanges) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.critical.copy(alpha = 0.14f))
                            .border(0.5.dp, palette.critical.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .clickable { onResetClick() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Reset",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.critical
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(0.75.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (simResult.simulatedCanSkip > 0) "${simResult.simulatedCanSkip} Periods" else "${simResult.simulatedNeedToAttend} Needed",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = statusColor
                        )
                        Text(
                            text = if (simResult.simulatedCanSkip > 0) "Safe to Skip" else "Classes Required",
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.pillBg)
                        .border(0.75.dp, palette.pillBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = String.format(Locale.US, "%.1f%%", simResult.simulatedPercentage),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = statusColor
                        )
                        Text(
                            text = if (!hasChanges) "Current Attendance" else "Projected Attendance",
                            fontSize = 11.sp,
                            color = palette.textSecondary
                        )
                    }
                }
            }

            // Quick period bunk stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.pillBg)
                    .border(0.5.dp, palette.hairlineBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bunk Upcoming Periods",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .border(0.5.dp, palette.pillBorder, CircleShape)
                            .clickable(enabled = additionalSkippedPeriods > 0) { onDecrementSkipped() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease skipped periods",
                            tint = if (additionalSkippedPeriods > 0) palette.textPrimary else palette.textMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "$additionalSkippedPeriods",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f))
                            .border(0.5.dp, accent.copy(alpha = 0.35f), CircleShape)
                            .clickable { onIncrementSkipped() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase skipped periods",
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (simulatedLeaves.isNotEmpty() || simulatedHolidays.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Planned Dates:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        simulatedLeaves.forEach { millis ->
                            DateChip(
                                label = "Leave · ${dateFormat.format(Date(millis))}",
                                tint = palette.critical,
                                onRemove = { onRemoveDate(millis) }
                            )
                        }
                        simulatedHolidays.forEach { millis ->
                            DateChip(
                                label = "Holiday · ${dateFormat.format(Date(millis))}",
                                tint = accent,
                                onRemove = { onRemoveDate(millis) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent)
                    .clickable { onAddLeaveClick() },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add Leave or Holiday Date",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun DateChip(
    label: String,
    tint: Color,
    onRemove: () -> Unit
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(0.5.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove date",
                tint = palette.textSecondary,
                modifier = Modifier
                    .size(14.dp)
                    .clickable { onRemove() }
            )
        }
    }
}
