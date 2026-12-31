package com.attendance.app.update

import com.attendance.app.data.api.ApiConfig
import java.io.File
import java.security.MessageDigest

sealed interface UpdateEvaluation {
    data object UpToDate : UpdateEvaluation
    data class UpdateAvailable(
        val manifest: UpdateManifest,
        val isMandatory: Boolean
    ) : UpdateEvaluation
    data class InvalidManifest(val reason: String) : UpdateEvaluation
}

object UpdatePolicy {

    private val sha256Regex = Regex("^[a-fA-F0-9]{64}$")

    fun evaluateUpdate(
        installedVersionCode: Int,
        manifest: UpdateManifest,
        trustedPrefix: String = ApiConfig.TRUSTED_RELEASE_PREFIX
    ): UpdateEvaluation {
        if (manifest.versionCode <= 0 || manifest.versionName.isBlank()) {
            return UpdateEvaluation.InvalidManifest("Invalid version metadata in update manifest.")
        }

        if (manifest.versionCode <= installedVersionCode) {
            return UpdateEvaluation.UpToDate
        }

        if (!isTrustedApkUrl(manifest.downloadUrl, trustedPrefix)) {
            return UpdateEvaluation.InvalidManifest("Update download URL is not from the trusted GitHub Releases repository.")
        }

        if (!isValidSha256Format(manifest.sha256)) {
            return UpdateEvaluation.InvalidManifest("Update manifest is missing a valid SHA-256 checksum.")
        }

        val isMandatory = manifest.forceUpdate || installedVersionCode < manifest.minSupportedVersionCode
        return UpdateEvaluation.UpdateAvailable(
            manifest = manifest,
            isMandatory = isMandatory
        )
    }

    fun isTrustedApkUrl(
        url: String,
        trustedPrefix: String = ApiConfig.TRUSTED_RELEASE_PREFIX
    ): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://")) return false
        if (!trimmed.startsWith(trustedPrefix)) return false
        if (trimmed.contains("..")) return false
        val pathWithoutQuery = trimmed.substringBefore("?")
        return pathWithoutQuery.endsWith(".apk", ignoreCase = true)
    }

    fun isValidSha256Format(sha256: String): Boolean {
        return sha256Regex.matches(sha256.trim())
    }

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(file: File, expectedSha256: String): Boolean {
        if (!file.exists() || !isValidSha256Format(expectedSha256)) return false
        val actual = computeSha256(file)
        return actual.equals(expectedSha256.trim(), ignoreCase = true)
    }
}
