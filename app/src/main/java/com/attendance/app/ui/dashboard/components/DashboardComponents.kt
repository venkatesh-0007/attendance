package com.attendance.app.ui.dashboard.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.app.data.model.*
import com.attendance.app.theme.LocalAppPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    backgroundColor: Color = LocalAppPalette.current.surface,
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppPalette.current
    val resolvedBorder = borderBrush ?: Brush.linearGradient(
        listOf(palette.borderTop, palette.borderMid, palette.borderBottom)
    )
    val shadowAlpha = if (palette.isDark) 0.45f else 0.08f

    Box(
        modifier = modifier
            .shadow(
                elevation = if (palette.isDark) 6.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = shadowAlpha),
                spotColor = Color.Black.copy(alpha = shadowAlpha)
            )
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, resolvedBorder, shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

@Composable
fun PresentAttendanceGlassCard(
    attendance: AttendanceResponse,
    targetThreshold: Double = 75.0,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val overallPct = attendance.overallPercentage.toFloat()
    val isSafe = overallPct >= targetThreshold

    val animatedPct by animateFloatAsState(
        targetValue = overallPct,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "ExpressivePercentageAnim"
    )

    val statusColor = if (isSafe) palette.positive else palette.critical
    val progressGradient = Brush.horizontalGradient(
        listOf(statusColor.copy(alpha = 0.8f), statusColor)
    )

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        borderBrush = Brush.linearGradient(
            listOf(
                palette.borderTop,
                statusColor.copy(alpha = 0.28f),
                palette.borderBottom
            )
        ),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = String.format(Locale.US, "%.1f%%", animatedPct),
                fontSize = 36.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.0).sp,
                color = if (isSafe) palette.textPrimary else palette.critical
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.pillBg)
                    .border(0.75.dp, palette.pillBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${attendance.attendedCount}/${attendance.heldCount}",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val totalWidth = maxWidth

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.pillBg)
                    .border(0.5.dp, palette.hairlineBorder, RoundedCornerShape(4.dp))
            )

            val progressFraction = (animatedPct / 100f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(progressGradient)
            )

            val targetFraction = (targetThreshold / 100.0).coerceIn(0.0, 1.0).toFloat()
            val targetOffset = totalWidth * targetFraction - 1.dp
            Box(
                modifier = Modifier
                    .offset(x = targetOffset)
                    .width(2.dp)
                    .height(13.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(palette.textPrimary.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
fun SafeToSkipGlassCard(
    attendance: AttendanceResponse,
    targetThreshold: Double = 75.0,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val percentage = attendance.overallPercentage
    val attended = attendance.attendedCount
    val held = attendance.heldCount
    val targetFactor = targetThreshold / 100.0

    val periodsCanSkip = if (held > 0 && percentage >= targetThreshold) {
        val calculated = kotlin.math.floor((attended - targetFactor * held) / targetFactor).toInt()
        maxOf(0, calculated)
    } else 0

    val periodsNeedToAttend = if (held > 0 && percentage < targetThreshold) {
        val divisor = 1.0 - targetFactor
        val calculated = if (divisor > 0.0) {
            kotlin.math.ceil((targetFactor * held - attended) / divisor).toInt()
        } else 0
        maxOf(0, calculated)
    } else 0

    val isSafe = percentage >= targetThreshold
    val statusColor = if (isSafe) palette.accent else palette.critical
    val labelText = if (isSafe) "Safe to Skip:" else "Must Attend:"
    val countText = if (isSafe) "$periodsCanSkip Periods" else "$periodsNeedToAttend Periods"

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderBrush = Brush.linearGradient(
            listOf(
                palette.borderTop,
                statusColor.copy(alpha = 0.25f),
                palette.borderBottom
            )
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
    ) {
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
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .border(0.75.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSafe) Icons.Default.Shield else Icons.Default.Warning,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Text(
                    text = labelText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.15f))
                    .border(0.75.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = countText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
            }
        }
    }
}

@Composable
fun TodayAttendanceGlassCard(
    attendance: AttendanceResponse,
    modifier: Modifier = Modifier,
    onNavigateToGrid: () -> Unit
) {
    val palette = LocalAppPalette.current
    val todayDate = SimpleDateFormat("dd/MM", Locale.US).format(Date())
    val gridData = attendance.getTodayGridAttendance(todayDate)
    val timeline = gridData?.timeline?.takeIf { it.isNotEmpty() } ?: attendance.getTodayAttendanceTimeline(todayDate)
    val records = gridData?.records ?: emptyList()

    val (presentCount, absentCount) = if (gridData != null && gridData.timeline.isNotEmpty()) {
        gridData.presentCount to gridData.absentCount
    } else if (timeline.isNotEmpty()) {
        timeline.count { it == AttendanceStatus.PRESENT } to timeline.count { it == AttendanceStatus.ABSENT }
    } else {
        val p = records.sumOf { rec -> rec.statusString.uppercase().count { it == 'P' } }
        val a = records.sumOf { rec -> rec.statusString.uppercase().count { it == 'A' } }
        p to a
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1.0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "TodayCardPress"
    )

    LiquidGlassCard(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.textPrimary.copy(alpha = 0.12f)),
                onClick = onNavigateToGrid
            ),
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(15.dp)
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
                Text(
                    text = "TODAY'S ATTENDANCE",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.textSecondary,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "(${gridData?.dateHeader ?: todayDate})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textMuted
                )
            }

            if (presentCount > 0 || absentCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.pillBg)
                        .border(0.5.dp, palette.pillBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                ) {
                    Text(
                        text = "${presentCount}P",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = if (presentCount > 0) palette.positive else palette.textMuted
                    )
                    Text(
                        text = "•",
                        fontSize = 10.sp,
                        color = palette.textMuted
                    )
                    Text(
                        text = "${absentCount}A",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        color = if (absentCount > 0) palette.critical else palette.textMuted
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "View Grid",
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (timeline.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                timeline.forEachIndexed { index, status ->
                    val dotColor = when (status) {
                        AttendanceStatus.PRESENT -> palette.positive
                        AttendanceStatus.ABSENT -> palette.critical
                        AttendanceStatus.HOLIDAY -> palette.textSecondary
                        AttendanceStatus.LEAVE -> palette.textSecondary
                        else -> palette.textMuted.copy(alpha = 0.45f)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(dotColor.copy(alpha = 0.12f))
                            .border(0.5.dp, dotColor.copy(alpha = 0.25f), RoundedCornerShape(7.dp))
                            .padding(horizontal = 6.dp, vertical = 3.5.dp)
                    ) {
                        Text(
                            text = "P${index + 1}",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textSecondary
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
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (records.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                records.forEach { record ->
                    val isP = record.status == AttendanceStatus.PRESENT || record.statusString.contains("P", ignoreCase = true)
                    val isA = record.status == AttendanceStatus.ABSENT || (record.statusString.contains("A", ignoreCase = true) && !record.statusString.contains("P", ignoreCase = true))
                    val recColor = when {
                        isP -> palette.positive
                        isA -> palette.critical
                        else -> palette.textSecondary
                    }
                    val statusText = if (isP) "Present" else if (isA) "Absent" else record.status.title

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.pillBg)
                            .border(0.5.dp, palette.hairlineBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(recColor.copy(alpha = 0.14f))
                                .border(0.5.dp, recColor.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = record.statusString.uppercase(),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = recColor
                            )
                        }

                        Text(
                            text = record.subjectName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = recColor
                        )
                    }
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "No attendance marks recorded in grid for today yet",
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
fun GlassMenuCard(
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: Color,
    iconBgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1.0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
        label = "GlassCardPressAnim"
    )
    val shadowAlpha = if (palette.isDark) 0.4f else 0.07f

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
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
            .padding(14.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBgColor)
                    .border(0.75.dp, iconTint.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
