package com.attendance.app.update

import kotlinx.serialization.Serializable

@Serializable
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val sha256: String,
    val forceUpdate: Boolean = false,
    val minSupportedVersionCode: Int = 1,
    val releaseNotes: String = ""
)
