package com.attendance.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest

class UpdatePolicyTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val validSha = "a".repeat(64)
    private val validUrl = "https://github.com/venkatesh-0007/attendance/releases/download/v1.10/Attendance-v1.10-release.apk"

    @Test
    fun testOptionalUpdateDetected() {
        val manifest = UpdateManifest(
            versionCode = 110,
            versionName = "1.10",
            downloadUrl = validUrl,
            sha256 = validSha,
            forceUpdate = false,
            minSupportedVersionCode = 100,
            releaseNotes = "Bug fixes"
        )
        val result = UpdatePolicy.evaluateUpdate(installedVersionCode = 109, manifest = manifest)
        assertTrue(result is UpdateEvaluation.UpdateAvailable)
        val available = result as UpdateEvaluation.UpdateAvailable
        assertFalse(available.isMandatory)
        assertEquals(110, available.manifest.versionCode)
    }

    @Test
    fun testMandatoryUpdateViaForceFlagOrMinSupported() {
        val forced = UpdateManifest(
            versionCode = 110,
            versionName = "1.10",
            downloadUrl = validUrl,
            sha256 = validSha,
            forceUpdate = true,
            minSupportedVersionCode = 100
        )
        val res1 = UpdatePolicy.evaluateUpdate(109, forced) as UpdateEvaluation.UpdateAvailable
        assertTrue(res1.isMandatory)

        val minSupported = forced.copy(forceUpdate = false, minSupportedVersionCode = 109)
        val res2 = UpdatePolicy.evaluateUpdate(108, minSupported) as UpdateEvaluation.UpdateAvailable
        assertTrue(res2.isMandatory)
    }

    @Test
    fun testUpToDateWhenSameOrOlderVersion() {
        val manifest = UpdateManifest(
            versionCode = 110,
            versionName = "1.10",
            downloadUrl = validUrl,
            sha256 = validSha
        )
        assertEquals(UpdateEvaluation.UpToDate, UpdatePolicy.evaluateUpdate(110, manifest))
        assertEquals(UpdateEvaluation.UpToDate, UpdatePolicy.evaluateUpdate(111, manifest))
    }

    @Test
    fun testUntrustedUrlAndBadChecksumRejected() {
        val untrustedRepo = UpdateManifest(
            versionCode = 110,
            versionName = "1.10",
            downloadUrl = "https://evil.example.com/app.apk",
            sha256 = validSha
        )
        assertTrue(UpdatePolicy.evaluateUpdate(109, untrustedRepo) is UpdateEvaluation.InvalidManifest)

        val httpUrl = untrustedRepo.copy(
            downloadUrl = "http://github.com/venkatesh-0007/attendance/releases/download/v1.10/app.apk"
        )
        assertTrue(UpdatePolicy.evaluateUpdate(109, httpUrl) is UpdateEvaluation.InvalidManifest)

        val badSha = untrustedRepo.copy(downloadUrl = validUrl, sha256 = "not-a-sha256")
        assertTrue(UpdatePolicy.evaluateUpdate(109, badSha) is UpdateEvaluation.InvalidManifest)
    }

    @Test
    fun testSha256FileVerification() {
        val file = tempFolder.newFile("test.apk")
        val content = "sample-apk-bytes-for-checksum-verification".toByteArray()
        file.writeBytes(content)

        val expected = MessageDigest.getInstance("SHA-256")
            .digest(content)
            .joinToString("") { "%02x".format(it) }

        assertEquals(expected, UpdatePolicy.computeSha256(file))
        assertTrue(UpdatePolicy.verifySha256(file, expected.uppercase()))
        assertFalse(UpdatePolicy.verifySha256(file, "0".repeat(64)))
    }
}
