package com.attendance.app.data.api

/**
 * Centralized API and update endpoint configuration.
 * Keeping base URL and backend-specific parameters isolated allows
 * replacing the third-party backend without changing app logic.
 */
object ApiConfig {
    const val ATTENDANCE_BASE_URL = "https://attendancetracker-six.vercel.app/"
    const val INSTITUTION_CODE = "viit"

    // Official GitHub repository used for release manifest checks and APK downloads.
    const val GITHUB_OWNER = "venkatesh-0007"
    const val GITHUB_REPO = "attendance"
    const val UPDATE_MANIFEST_URL =
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/main/version.json"
    const val TRUSTED_RELEASE_PREFIX =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/download/"
}
