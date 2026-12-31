package com.attendance.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.attendance.app.data.model.UserAccount
import com.attendance.app.theme.AppAccentColor
import com.attendance.app.theme.AppAccentPresets
import com.attendance.app.theme.LocalAppPalette
import com.attendance.app.theme.accentContentColor
import com.attendance.app.ui.dashboard.components.LiquidGlassCard
import com.attendance.app.update.UpdateState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onAddAccount: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val attendanceState by viewModel.attendanceStateFlow.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val palette = LocalAppPalette.current
    val accent = palette.accent
    var editingAccountForName by remember { mutableStateOf<UserAccount?>(null) }

    editingAccountForName?.let { accountToEdit ->
        EditAccountNameDialog(
            account = accountToEdit,
            onDismiss = { editingAccountForName = null },
            onConfirm = { newCustomName ->
                viewModel.updateAccountCustomName(accountToEdit.studentId, newCustomName, context)
                editingAccountForName = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings & Preferences",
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp)
            ) {
                // 1. ACTIVE PROFILE HEADER
                item {
                    val activeAccount = viewModel.savedAccounts.find { it.studentId == viewModel.currentStudentId }
                    val studentName = activeAccount?.displayName ?: attendanceState?.studentName ?: "Account (${viewModel.currentStudentId ?: "N/A"})"
                    val rawRoll = attendanceState?.rollNumber ?: viewModel.currentStudentId ?: "N/A"
                    val rollNumber = rawRoll.trim().removePrefix(":").trim().uppercase()
                    val firstLetter = studentName.trim().take(1).uppercase()

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderBrush = Brush.linearGradient(
                            listOf(palette.borderTop, accent.copy(alpha = 0.3f), palette.borderBottom)
                        ),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                                    .border(1.dp, palette.pillBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = firstLetter,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    color = palette.onAccent
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = studentName,
                                    fontSize = 17.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.pillBg)
                                        .border(0.5.dp, palette.pillBorder, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = rollNumber,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            IconButton(
                                onClick = { viewModel.refresh() },
                                enabled = !isRefreshing
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = accent)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = accent)
                                }
                            }
                        }
                    }
                }

                // 2. MONOCHROME THEME & CUSTOM ACCENT COLOR
                item {
                    SectionHeader("Appearance & Accent")
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Text(
                            text = "Monochrome Surface",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val themeModes = listOf("SYSTEM" to "System", "DARK" to "Dark", "LIGHT" to "Light")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            themeModes.forEach { (modeKey, label) ->
                                val isSelected = viewModel.darkMode == modeKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) accent else palette.pillBg)
                                        .border(
                                            0.75.dp,
                                            if (isSelected) accent else palette.pillBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { viewModel.updateDarkMode(modeKey, context) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) palette.onAccent else palette.textSecondary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Custom Accent Color",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Customizes buttons, progress bars, indicators, and active highlights across monochrome surfaces",
                            fontSize = 11.5.sp,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppAccentPresets.take(4).forEach { preset ->
                                    val isSelected = (viewModel.accentColor == preset.hex) || (viewModel.accentColor == null && preset.id == "blue")
                                    AccentPresetChip(
                                        preset = preset,
                                        isSelected = isSelected,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.updateAccentColor(preset.hex, context) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppAccentPresets.drop(4).forEach { preset ->
                                    val isSelected = viewModel.accentColor == preset.hex
                                    AccentPresetChip(
                                        preset = preset,
                                        isSelected = isSelected,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.updateAccentColor(preset.hex, context) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. MULTI-ACCOUNT MANAGEMENT
                item {
                    SectionHeader("Linked Student Accounts")
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            viewModel.savedAccounts.forEach { account ->
                                val isCurrent = account.studentId == viewModel.currentStudentId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isCurrent) accent.copy(alpha = 0.12f) else palette.pillBg)
                                        .border(
                                            0.75.dp,
                                            if (isCurrent) accent.copy(alpha = 0.4f) else palette.hairlineBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { viewModel.switchAccount(account.studentId, context) }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = account.displayName,
                                            fontSize = 14.5.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = account.studentId,
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.textSecondary
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { editingAccountForName = account }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Name", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                        }
                                        if (isCurrent) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Active", tint = palette.onAccent, modifier = Modifier.size(14.dp))
                                            }
                                        } else {
                                            IconButton(onClick = { viewModel.removeAccount(account.studentId, context) }) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove", tint = palette.critical, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.pillBg)
                                    .border(1.dp, palette.pillBorder, RoundedCornerShape(12.dp))
                                    .clickable { onAddAccount() },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                    Text("+ Add Another Student", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                // 4. ATTENDANCE TARGET THRESHOLD
                item {
                    SectionHeader("Attendance Goal")
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Threshold", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("${viewModel.notificationThreshold}%", fontSize = 13.5.sp, fontWeight = FontWeight.Black, color = accent)
                            }
                        }

                        Slider(
                            value = viewModel.notificationThreshold.toFloat(),
                            onValueChange = { viewModel.updateNotificationThreshold(it.toInt(), context) },
                            valueRange = 50f..95f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = palette.pillBorder
                            ),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        Text(
                            text = "Used to compute Safe to Skip periods and highlight target alerts across the app.",
                            fontSize = 11.5.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                // 5. AUTO-SYNC SCHEDULE
                item {
                    SectionHeader("Background Sync")
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Automatic Sync", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text(
                                    if (viewModel.autoSyncEnabled) "Automatically refresh attendance in the background"
                                    else "Turned off — refresh manually from app or widgets",
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = viewModel.autoSyncEnabled,
                                onCheckedChange = { viewModel.updateAutoSyncEnabled(it, context) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = accent
                                )
                            )
                        }

                        if (viewModel.autoSyncEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Active Hours Sync Only", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text("Only fetch in background during college hours", fontSize = 11.5.sp, color = palette.textSecondary)
                                }
                                Switch(
                                    checked = viewModel.autoSyncActiveHoursOnly,
                                    onCheckedChange = { viewModel.updateAutoSyncActiveHoursOnly(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.onAccent,
                                        checkedTrackColor = accent
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Sync Frequency", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            Spacer(modifier = Modifier.height(6.dp))

                            val intervals = listOf(60 to "1h", 120 to "2h", 180 to "3h", 360 to "6h", 1440 to "1d")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                intervals.forEach { (mins, label) ->
                                    val isSelected = viewModel.refreshIntervalMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) accent else palette.pillBg)
                                            .border(0.75.dp, if (isSelected) accent else palette.pillBorder, RoundedCornerShape(8.dp))
                                            .clickable { viewModel.updateRefreshInterval(mins, context) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) palette.onAccent else palette.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. APP UPDATES
                item {
                    val updateState by viewModel.updateState.collectAsState()
                    val isChecking = updateState is UpdateState.Checking
                    SectionHeader("App Updates")
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Version ${viewModel.installedVersionName} (${viewModel.installedVersionCode})",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                val statusText = when (val st = updateState) {
                                    is UpdateState.Checking -> "Checking GitHub Releases..."
                                    is UpdateState.UpToDate -> "You are on the latest version"
                                    is UpdateState.Available -> "Update v${st.manifest.versionName} available"
                                    is UpdateState.Error -> st.message
                                    else -> "Check for new signed releases"
                                }
                                Text(
                                    text = statusText,
                                    fontSize = 11.5.sp,
                                    color = if (updateState is UpdateState.Error) palette.critical else palette.textSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.14f))
                                    .border(0.75.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .clickable(enabled = !isChecking) { viewModel.checkForUpdates() }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = accent
                                    )
                                } else {
                                    Text(
                                        text = "Check Now",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. SYSTEM MAINTENANCE
                item {
                    SectionHeader("Maintenance")
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.pillBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.clearCache() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Clear Cache", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.critical.copy(alpha = 0.14f))
                                .border(1.dp, palette.critical.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable { viewModel.logout(); onLogout() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Log Out All", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.critical)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val palette = LocalAppPalette.current
    Text(
        text = title.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        color = palette.textMuted,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(start = 2.dp, top = 4.dp, bottom = 2.dp)
    )
}

@Composable
private fun AccentPresetChip(
    preset: AppAccentColor,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val chipAccent = if (!palette.isDark && preset.hex == "#E4E4E7") Color(0xFF18181B) else preset.color

    Box(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) chipAccent.copy(alpha = 0.16f) else palette.pillBg)
            .border(
                if (isSelected) 1.5.dp else 0.5.dp,
                if (isSelected) chipAccent else palette.hairlineBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(chipAccent)
                    .border(1.dp, palette.pillBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = accentContentColor(chipAccent),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            Text(
                text = preset.name.split(" ").last(),
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) palette.textPrimary else palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EditAccountNameDialog(
    account: UserAccount,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var customName by remember { mutableStateOf(account.customName ?: "") }
    val palette = LocalAppPalette.current
    val accent = palette.accent

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text("Edit Account Name", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Set a custom display nickname for student ID ${account.studentId}.",
                    fontSize = 12.sp,
                    color = palette.textSecondary
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = palette.pillBorder,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(customName) }) {
                Text("Save", color = accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
