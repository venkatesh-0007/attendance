package com.attendance.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.attendance.app.BuildConfig
import com.attendance.app.data.api.ApiConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UpdateManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val json: Json
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    @Volatile
    private var activeDownloadJob: Job? = null

    @Volatile
    private var activeCall: Call? = null

    private var lastCheckedAtMs: Long = 0L

    val installedVersionCode: Int
        get() = BuildConfig.VERSION_CODE

    val installedVersionName: String
        get() = BuildConfig.VERSION_NAME

    fun checkForUpdates(force: Boolean = false) {
        val currentState = _state.value
        if (currentState is UpdateState.Checking ||
            currentState is UpdateState.Downloading ||
            currentState is UpdateState.Verifying
        ) {
            return
        }

        val now = System.currentTimeMillis()
        if (!force && now - lastCheckedAtMs < 5 * 60 * 1000L && currentState !is UpdateState.Idle) {
            return
        }

        scope.launch {
            _state.value = UpdateState.Checking
            try {
                val manifest = fetchManifest()
                lastCheckedAtMs = System.currentTimeMillis()

                when (val eval = UpdatePolicy.evaluateUpdate(installedVersionCode, manifest)) {
                    is UpdateEvaluation.UpToDate -> {
                        _state.value = UpdateState.UpToDate
                    }
                    is UpdateEvaluation.InvalidManifest -> {
                        _state.value = if (force) {
                            UpdateState.Error(eval.reason)
                        } else {
                            UpdateState.Idle
                        }
                    }
                    is UpdateEvaluation.UpdateAvailable -> {
                        val previouslyDismissed = (currentState as? UpdateState.Available)
                            ?.takeIf { it.manifest.versionCode == eval.manifest.versionCode }
                            ?.dismissed == true && !force && !eval.isMandatory

                        _state.value = UpdateState.Available(
                            manifest = eval.manifest,
                            isMandatory = eval.isMandatory,
                            dismissed = previouslyDismissed
                        )
                    }
                }
            } catch (e: Exception) {
                if (force) {
                    _state.value = UpdateState.Error(
                        message = "Unable to check for updates. Please verify your internet connection."
                    )
                } else {
                    // Fail silently on automatic launch checks so offline users aren't interrupted
                    _state.value = UpdateState.Idle
                }
            }
        }
    }

    fun startUpdate(manifest: UpdateManifest, isMandatory: Boolean) {
        if (!UpdatePolicy.isTrustedApkUrl(manifest.downloadUrl)) {
            _state.value = UpdateState.Error(
                message = "Blocked untrusted download URL.",
                manifest = manifest,
                isMandatory = isMandatory
            )
            return
        }
        if (!UpdatePolicy.isValidSha256Format(manifest.sha256)) {
            _state.value = UpdateState.Error(
                message = "Invalid update checksum metadata.",
                manifest = manifest,
                isMandatory = isMandatory
            )
            return
        }

        activeDownloadJob?.cancel()
        activeDownloadJob = scope.launch {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Clean previous APK files
            updatesDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".apk") || file.name.endsWith(".part")) {
                    runCatching { file.delete() }
                }
            }

            val safeFileName = "Attendance-v${manifest.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk"
            val partFile = File(updatesDir, "$safeFileName.part")
            val targetFile = File(updatesDir, safeFileName)

            try {
                _state.value = UpdateState.Downloading(
                    manifest = manifest,
                    isMandatory = isMandatory,
                    progressPercent = 0,
                    downloadedBytes = 0L,
                    totalBytes = -1L
                )

                val request = Request.Builder()
                    .url(manifest.downloadUrl)
                    .get()
                    .build()

                val call = okHttpClient.newCall(request)
                activeCall = call

                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Download failed with HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IOException("Empty download body")
                    val totalBytes = body.contentLength()

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastEmittedProgress = -1
                            var bytesRead = input.read(buffer)

                            while (bytesRead != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloaded += bytesRead

                                val percent = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else null

                                if (percent == null || percent != lastEmittedProgress) {
                                    lastEmittedProgress = percent ?: -1
                                    _state.value = UpdateState.Downloading(
                                        manifest = manifest,
                                        isMandatory = isMandatory,
                                        progressPercent = percent,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes
                                    )
                                }
                                bytesRead = input.read(buffer)
                            }
                            output.flush()
                        }
                    }
                }

                if (partFile.exists()) {
                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }
                }

                _state.value = UpdateState.Verifying(manifest, isMandatory)

                if (!UpdatePolicy.verifySha256(targetFile, manifest.sha256)) {
                    runCatching { targetFile.delete() }
                    _state.value = UpdateState.Error(
                        message = "APK integrity check failed (SHA-256 mismatch). Installation blocked for your safety.",
                        manifest = manifest,
                        isMandatory = isMandatory
                    )
                    return@launch
                }

                if (canRequestPackageInstalls()) {
                    _state.value = UpdateState.ReadyToInstall(manifest, isMandatory, targetFile)
                    withContext(Dispatchers.Main) {
                        launchInstaller(targetFile)
                    }
                } else {
                    _state.value = UpdateState.NeedsInstallPermission(manifest, isMandatory, targetFile)
                }
            } catch (_: CancellationException) {
                runCatching { partFile.delete() }
                _state.value = UpdateState.Available(manifest, isMandatory, dismissed = false)
            } catch (e: Exception) {
                runCatching { partFile.delete() }
                _state.value = UpdateState.Error(
                    message = "Download failed. Please check your connection and try again.",
                    manifest = manifest,
                    isMandatory = isMandatory
                )
            } finally {
                activeCall = null
            }
        }
    }

    fun cancelDownload() {
        activeCall?.cancel()
        activeDownloadJob?.cancel()
    }

    fun dismissOptionalUpdate() {
        val current = _state.value
        when (current) {
            is UpdateState.Available -> if (!current.isMandatory) {
                _state.value = current.copy(dismissed = true)
            }
            is UpdateState.Error -> if (!current.isMandatory) {
                _state.value = UpdateState.Idle
            }
            is UpdateState.ReadyToInstall -> if (!current.isMandatory) {
                _state.value = UpdateState.Idle
            }
            is UpdateState.NeedsInstallPermission -> if (!current.isMandatory) {
                _state.value = UpdateState.Idle
            }
            is UpdateState.UpToDate -> {
                _state.value = UpdateState.Idle
            }
            else -> Unit
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createInstallPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun onPermissionResultReturned() {
        val current = _state.value
        if (current is UpdateState.NeedsInstallPermission && canRequestPackageInstalls()) {
            _state.value = UpdateState.ReadyToInstall(current.manifest, current.isMandatory, current.apkFile)
            launchInstaller(current.apkFile)
        }
    }

    fun launchInstaller(apkFile: File) {
        if (!apkFile.exists()) {
            val current = _state.value
            val manifest = (current as? UpdateState.ReadyToInstall)?.manifest
            val isMandatory = (current as? UpdateState.ReadyToInstall)?.isMandatory ?: false
            _state.value = UpdateState.Error(
                message = "Downloaded APK file is missing. Please download again.",
                manifest = manifest,
                isMandatory = isMandatory
            )
            return
        }

        try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val current = _state.value
            val manifest = (current as? UpdateState.ReadyToInstall)?.manifest
            val isMandatory = (current as? UpdateState.ReadyToInstall)?.isMandatory ?: false
            _state.value = UpdateState.Error(
                message = "Unable to open Android package installer. Please try again.",
                manifest = manifest,
                isMandatory = isMandatory
            )
        }
    }

    private fun fetchManifest(): UpdateManifest {
        val request = Request.Builder()
            .url(ApiConfig.UPDATE_MANIFEST_URL)
            .header("Cache-Control", "no-cache")
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Manifest check returned HTTP ${response.code}")
            }
            val body = response.body?.string() ?: throw IOException("Empty manifest")
            return json.decodeFromString<UpdateManifest>(body)
        }
    }
}
