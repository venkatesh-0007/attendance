package com.attendance.app.update

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.attendance.app.theme.LocalAppPalette
import java.util.Locale

@Composable
fun UpdateOverlay(
    updateManager: UpdateManager,
    modifier: Modifier = Modifier
) {
    val state by updateManager.state.collectAsState()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        updateManager.onPermissionResultReturned()
    }

    when (val current = state) {
        is UpdateState.Idle,
        is UpdateState.Checking,
        is UpdateState.UpToDate -> Unit

        is UpdateState.Available -> {
            if (current.dismissed && !current.isMandatory) return
            if (current.isMandatory) {
                MandatoryUpdateBlockingScreen(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = { updateManager.startUpdate(current.manifest, isMandatory = true) },
                    onCancelClick = {},
                    onInstallClick = {},
                    onGrantPermissionClick = {},
                    modifier = modifier
                )
            } else {
                OptionalUpdateDialog(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = { updateManager.startUpdate(current.manifest, isMandatory = false) },
                    onDismiss = { updateManager.dismissOptionalUpdate() },
                    onCancelDownload = { updateManager.cancelDownload() },
                    onInstallClick = {},
                    onGrantPermissionClick = {}
                )
            }
        }

        is UpdateState.Downloading -> {
            if (current.isMandatory) {
                MandatoryUpdateBlockingScreen(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onCancelClick = { updateManager.cancelDownload() },
                    onInstallClick = {},
                    onGrantPermissionClick = {},
                    modifier = modifier
                )
            } else {
                OptionalUpdateDialog(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onDismiss = { updateManager.cancelDownload() },
                    onCancelDownload = { updateManager.cancelDownload() },
                    onInstallClick = {},
                    onGrantPermissionClick = {}
                )
            }
        }

        is UpdateState.Verifying -> {
            if (current.isMandatory) {
                MandatoryUpdateBlockingScreen(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onCancelClick = {},
                    onInstallClick = {},
                    onGrantPermissionClick = {},
                    modifier = modifier
                )
            } else {
                OptionalUpdateDialog(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onDismiss = {},
                    onCancelDownload = {},
                    onInstallClick = {},
                    onGrantPermissionClick = {}
                )
            }
        }

        is UpdateState.NeedsInstallPermission -> {
            val launchPerm = { permissionLauncher.launch(updateManager.createInstallPermissionIntent()) }
            if (current.isMandatory) {
                MandatoryUpdateBlockingScreen(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onCancelClick = {},
                    onInstallClick = {},
                    onGrantPermissionClick = launchPerm,
                    modifier = modifier
                )
            } else {
                OptionalUpdateDialog(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onDismiss = { updateManager.dismissOptionalUpdate() },
                    onCancelDownload = {},
                    onInstallClick = {},
                    onGrantPermissionClick = launchPerm
                )
            }
        }

        is UpdateState.ReadyToInstall -> {
            val launchInstall = { updateManager.launchInstaller(current.apkFile) }
            if (current.isMandatory) {
                MandatoryUpdateBlockingScreen(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onCancelClick = {},
                    onInstallClick = launchInstall,
                    onGrantPermissionClick = {},
                    modifier = modifier
                )
            } else {
                OptionalUpdateDialog(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = {},
                    onDismiss = { updateManager.dismissOptionalUpdate() },
                    onCancelDownload = {},
                    onInstallClick = launchInstall,
                    onGrantPermissionClick = {}
                )
            }
        }

        is UpdateState.Error -> {
            if (current.manifest == null) return
            if (current.isMandatory) {
                MandatoryUpdateBlockingScreen(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = { updateManager.startUpdate(current.manifest, isMandatory = true) },
                    onCancelClick = {},
                    onInstallClick = {},
                    onGrantPermissionClick = {},
                    modifier = modifier
                )
            } else {
                OptionalUpdateDialog(
                    state = current,
                    installedVersionName = updateManager.installedVersionName,
                    onUpdateClick = { updateManager.startUpdate(current.manifest, isMandatory = false) },
                    onDismiss = { updateManager.dismissOptionalUpdate() },
                    onCancelDownload = {},
                    onInstallClick = {},
                    onGrantPermissionClick = {}
                )
            }
        }
    }
}

@Composable
private fun OptionalUpdateDialog(
    state: UpdateState,
    installedVersionName: String,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallClick: () -> Unit,
    onGrantPermissionClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    val accent = palette.accent
    val manifest = extractManifest(state) ?: return
    val isDownloading = state is UpdateState.Downloading
    val isVerifying = state is UpdateState.Verifying

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading && !isVerifying) onDismiss()
        },
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f))
                    .border(0.75.dp, accent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Update Available",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v$installedVersionName → v${manifest.versionName}",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        },
        text = {
            UpdateStateBody(
                state = state,
                releaseNotes = manifest.releaseNotes
            )
        },
        confirmButton = {
            when (state) {
                is UpdateState.Available, is UpdateState.Error -> {
                    Button(
                        onClick = onUpdateClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text(
                            text = if (state is UpdateState.Error) "Retry" else "Update Now",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                is UpdateState.NeedsInstallPermission -> {
                    Button(
                        onClick = onGrantPermissionClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("Allow & Install", fontWeight = FontWeight.Bold)
                    }
                }
                is UpdateState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("Install APK", fontWeight = FontWeight.Bold)
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            when (state) {
                is UpdateState.Downloading -> {
                    TextButton(onClick = onCancelDownload) {
                        Text("Cancel", color = palette.critical, fontWeight = FontWeight.Bold)
                    }
                }
                is UpdateState.Verifying -> Unit
                else -> {
                    TextButton(onClick = onDismiss) {
                        Text("Later", color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    )
}

@Composable
private fun MandatoryUpdateBlockingScreen(
    state: UpdateState,
    installedVersionName: String,
    onUpdateClick: () -> Unit,
    onCancelClick: () -> Unit,
    onInstallClick: () -> Unit,
    onGrantPermissionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {}

    val palette = LocalAppPalette.current
    val accent = palette.accent
    val manifest = extractManifest(state) ?: return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(palette.bgGradient))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(palette.surface)
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(palette.borderTop, palette.borderMid, palette.borderBottom)),
                    RoundedCornerShape(26.dp)
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(palette.critical.copy(alpha = 0.14f))
                    .border(1.dp, palette.critical.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = palette.critical,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Update Required",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v$installedVersionName → v${manifest.versionName}",
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "A critical update is required to continue using Attendance Tracker.",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
            }

            UpdateStateBody(
                state = state,
                releaseNotes = manifest.releaseNotes
            )

            when (state) {
                is UpdateState.Available, is UpdateState.Error -> {
                    Button(
                        onClick = onUpdateClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state is UpdateState.Error) "Retry Update" else "Update Now",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                is UpdateState.Downloading -> {
                    OutlinedButton(
                        onClick = onCancelClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel Download", color = palette.critical, fontWeight = FontWeight.Bold)
                    }
                }
                is UpdateState.NeedsInstallPermission -> {
                    Button(
                        onClick = onGrantPermissionClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("Grant Install Permission", fontWeight = FontWeight.Bold)
                    }
                }
                is UpdateState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = palette.onAccent
                        )
                    ) {
                        Text("Install Update", fontWeight = FontWeight.Bold)
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun UpdateStateBody(
    state: UpdateState,
    releaseNotes: String
) {
    val palette = LocalAppPalette.current
    val accent = palette.accent

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (releaseNotes.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 150.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.pillBg)
                    .border(0.5.dp, palette.pillBorder, RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "WHAT'S NEW",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    color = palette.textMuted
                )
                Text(
                    text = releaseNotes,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = palette.textPrimary
                )
            }
        }

        when (state) {
            is UpdateState.Downloading -> {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.progressPercent != null) {
                        LinearProgressIndicator(
                            progress = { state.progressPercent / 100f },
                            color = accent,
                            trackColor = palette.pillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    } else {
                        LinearProgressIndicator(
                            color = accent,
                            trackColor = palette.pillBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Downloading APK...",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                        val progressLabel = state.progressPercent?.let { "$it%" }
                            ?: String.format(Locale.US, "%.1f MB", state.downloadedBytes / (1024f * 1024f))
                        Text(
                            text = progressLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
            }

            is UpdateState.Verifying -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Verifying SHA-256 checksum...",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                }
            }

            is UpdateState.NeedsInstallPermission -> {
                Text(
                    text = "Allow Attendance to install app updates in Android Settings, then confirm installation.",
                    fontSize = 12.5.sp,
                    color = palette.textSecondary
                )
            }

            is UpdateState.ReadyToInstall -> {
                Text(
                    text = "Checksum verified. Tap Install to open the Android installer.",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.positive
                )
            }

            is UpdateState.Error -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = palette.critical,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.message,
                        fontSize = 12.5.sp,
                        color = palette.critical
                    )
                }
            }

            else -> Unit
        }
    }
}

private fun extractManifest(state: UpdateState): UpdateManifest? {
    return when (state) {
        is UpdateState.Available -> state.manifest
        is UpdateState.Downloading -> state.manifest
        is UpdateState.Verifying -> state.manifest
        is UpdateState.NeedsInstallPermission -> state.manifest
        is UpdateState.ReadyToInstall -> state.manifest
        is UpdateState.Error -> state.manifest
        else -> null
    }
}
