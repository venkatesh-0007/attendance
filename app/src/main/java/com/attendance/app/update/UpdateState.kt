package com.attendance.app.update

import java.io.File

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(
        val manifest: UpdateManifest,
        val isMandatory: Boolean,
        val dismissed: Boolean = false
    ) : UpdateState

    data class Downloading(
        val manifest: UpdateManifest,
        val isMandatory: Boolean,
        val progressPercent: Int?,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateState

    data class Verifying(
        val manifest: UpdateManifest,
        val isMandatory: Boolean
    ) : UpdateState

    data class ReadyToInstall(
        val manifest: UpdateManifest,
        val isMandatory: Boolean,
        val apkFile: File
    ) : UpdateState

    data class NeedsInstallPermission(
        val manifest: UpdateManifest,
        val isMandatory: Boolean,
        val apkFile: File
    ) : UpdateState

    data class Error(
        val message: String,
        val manifest: UpdateManifest? = null,
        val isMandatory: Boolean = false
    ) : UpdateState
}
