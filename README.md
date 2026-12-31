# Attendance Tracker

![Kotlin](https://img.shields.io/badge/Kotlin-2.3-blue?style=flat-square&logo=kotlin)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%26%20M3-4285F4?style=flat-square&logo=android)
![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20Hilt-orange?style=flat-square)
![MinSDK](https://img.shields.io/badge/MinSDK-24-green?style=flat-square)

**Attendance Tracker** is a native Android application built with Kotlin, Jetpack Compose, Material 3, Hilt, WorkManager, and Jetpack Glance Home Screen Widgets. It tracks overall and subject-wise attendance, provides a full attendance register grid, monthly calendar history, leave/holiday/bunk simulation, multi-account encrypted storage, and automated GitHub Releases self-updates.

---

## Features

- **Dashboard**: Overall attendance percentage, attended/held counts, safe-to-skip / must-attend period calculator, today's attendance timeline, last sync timestamp, quick account switcher, and offline/retry error handling.
- **Subject-Wise Attendance**: Individual subject breakdown with skip/required badges, search filtering, and sorting (alphabetical, ascending %, descending %).
- **Leave, Holiday & Bunk Simulator**: Simulate future leave dates, holidays, and extra bunked periods globally or per subject.
- **Attendance History & Grid**: Full attendance register table with sticky subject column and an interactive monthly calendar with month navigation, status indicators (`P`, `A`, `H`, `L`), and per-date breakdown.
- **Weekly Timetable & Faculty Directory**: Day-by-day class schedule with live ongoing class highlights and expandable faculty contact cards.
- **Home Screen Widgets (Jetpack Glance)**: 4x2 Dashboard, 2x2 Attendance Overview, and 2x1 Minimal Badge widgets with per-widget account selection and battery-friendly WorkManager refresh.
- **Multi-Account & Security**: `EncryptedSharedPreferences` credential storage, HTTPS-only OkHttp enforcement, sanitized error messages, and custom account display names.
- **PDF Export & Alerts**: Generate and share PDF attendance reports via `FileProvider`, plus configurable low-attendance notifications.
- **Automated In-App Updates**: Checks `version.json` on launch and from Settings, supports optional (dismissible) and mandatory (blocking) updates, verifies APK SHA-256 checksums, and delegates installation to the Android Package Installer.

---

## Project Setup

### Prerequisites
- **Android Studio** (Ladybug / Koala or newer)
- **JDK 17**
- **Android SDK 36** (`minSdk = 24`, `targetSdk = 36`)
- **Application ID**: `com.attendance.app`

### Clone & Open
```bash
git clone https://github.com/venkatesh-0007/attendance.git
cd attendance
```
Open the project in Android Studio or build from the terminal using the Gradle Wrapper (`./gradlew`).

---

## Build Instructions

```bash
# Run all JVM unit tests
./gradlew testDebugUnitTest --no-daemon

# Build debug APK
./gradlew assembleDebug --no-daemon

# Install debug APK on a connected device/emulator
./gradlew installDebug

# Build a locally signed release APK (requires signing env vars)
ANDROID_KEYSTORE_PATH=/path/to/keystore.jks \
ANDROID_KEYSTORE_PASSWORD=your_store_password \
ANDROID_KEY_ALIAS=your_alias \
ANDROID_KEY_PASSWORD=your_key_password \
./gradlew assembleRelease --no-daemon
```

You can also override version metadata via Gradle properties (used automatically by CI):
```bash
./gradlew assembleRelease -PversionCode=110 -PversionName=1.10
```

---

## API Configuration

API settings are centralized in `app/src/main/java/com/attendance/app/data/api/ApiConfig.kt` and abstracted behind the `AttendanceDataSource` interface (`app/src/main/java/com/attendance/app/data/api/AttendanceDataSource.kt`).

- **Base URL**: `https://attendancetracker-six.vercel.app/`
- **Endpoint**: `GET /api/vercel/attendance`
- **Query Parameters**:
  - `student_id`
  - `password`
  - `code=viit`
- **Security**:
  - `HiltModules.provideOkHttpClient()` blocks non-HTTPS traffic.
  - Credentials are stored only in `EncryptedSharedPreferences` (`secure_attendance_prefs.xml`, excluded from cloud backup).
  - Error messages are sanitized by `AttendanceParser.sanitizeMessage()` so URLs and passwords are never exposed in UI or logs.

> **Replacing the Backend Later**: Implement `AttendanceDataSource` for your own backend and swap the binding in `HiltModules.provideAttendanceDataSource()`. No ViewModel, Repository, or UI code needs to change.

---

## GitHub Repository Setup

1. Ensure the repository (`venkatesh-0007/attendance`) has **Actions** enabled (`Settings -> Actions -> General`).
2. Under `Settings -> Actions -> General -> Workflow permissions`, verify **Read and write permissions** is enabled so `.github/workflows/release.yml` can push updated `version.json` commits and publish GitHub Releases.
3. If you fork or rename the repository, update `GITHUB_OWNER` and `GITHUB_REPO` in `app/src/main/java/com/attendance/app/data/api/ApiConfig.kt`.

---

## Signing Key Setup (One-Time)

> **Important Upgrade Compatibility Note**:  
> Previously distributed builds (`v1.6`–`v1.9`, including `Attendance-v1.9-debug.apk` and `attendance-app.apk`) were signed with the local Android debug keystore (`~/.android/debug.keystore`, alias `androiddebugkey`, SHA-256 `6e657ee2d3eb93dbd45d0a84aa1c821f9c2298d2805cad3a8e1ce770ff004c83`).  
> Android requires an update APK to have the **exact same signing certificate** as the installed app.

You have two options:

### Option A — Seamless In-Place Updates for Existing v1.9 Users
Use your existing `~/.android/debug.keystore` for GitHub Actions signing so existing users can update directly from `v1.9` to `v1.10+` without uninstalling:

1. Base64-encode the existing keystore on macOS:
   ```bash
   base64 -i ~/.android/debug.keystore | pbcopy
   ```
2. Add the following **Repository Secrets** in GitHub (`Settings -> Secrets and variables -> Actions -> New repository secret`):
   - `KEYSTORE_BASE64`: Paste the base64 output
   - `KEYSTORE_PASSWORD`: `android`
   - `KEY_ALIAS`: `androiddebugkey`
   - `KEY_PASSWORD`: `android`

### Option B — Dedicated Production Release Keystore (Recommended Long-Term)
Generate a new private release keystore (`keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias attendance`), encode it with `base64 -i release.jks | pbcopy`, and store its base64, passwords, and alias in the four GitHub Secrets above.

- **Consequence**: Existing `v1.9` users must **uninstall `v1.9` once** (clearing saved accounts/settings) and install the new release APK manually. Every release after that will update seamlessly in-place.

Never commit `.jks` / `.keystore` files or passwords to Git.

---

## Release Instructions

Releases are automated by `.github/workflows/release.yml`.

1. Commit and push all changes to `main`:
   ```bash
   git add .
   git commit -m "Prepare release v1.10"
   git push origin main
   ```
2. Create and push a semantic version tag (`vMAJOR.MINOR`, e.g. `v1.10` -> `versionCode 110`):
   ```bash
   git tag v1.10
   git push origin v1.10
   ```
3. GitHub Actions automatically:
   - Derives `versionCode` (`MAJOR * 100 + MINOR`) and `versionName`
   - Runs `./gradlew testDebugUnitTest`
   - Builds the signed release APK (`Attendance-v1.10-release.apk`)
   - Verifies the signature with `apksigner` and computes the SHA-256 checksum
   - Updates `version.json` on `main`
   - Creates and publishes the GitHub Release with the `.apk` and `.apk.sha256` files attached

You can also trigger a release manually from GitHub **Actions -> Android Release & Auto-Update -> Run workflow**, where you can toggle `forceUpdate` and `minSupportedVersionCode`.

---

## Automated In-App Update Architecture

The app reads `version.json` from:
```text
https://raw.githubusercontent.com/venkatesh-0007/attendance/main/version.json
```

Manifest structure:
```json
{
  "versionCode": 110,
  "versionName": "1.10",
  "downloadUrl": "https://github.com/venkatesh-0007/attendance/releases/download/v1.10/Attendance-v1.10-release.apk",
  "sha256": "<64-char-hex>",
  "forceUpdate": false,
  "minSupportedVersionCode": 100,
  "releaseNotes": "Performance improvements and bug fixes."
}
```

### How It Works
1. `MainActivity` triggers `UpdateManager.checkForUpdates(force = false)` on launch (and users can manually check in **Settings -> App Updates**).
2. `UpdatePolicy` verifies `manifest.versionCode > BuildConfig.VERSION_CODE`, checks that `downloadUrl` starts with `https://github.com/venkatesh-0007/attendance/releases/download/` and ends in `.apk`, and validates the 64-char SHA-256 format.
3. Optional updates show a dismissible **Update Available** dialog; mandatory updates (`forceUpdate == true` or `installedVersionCode < minSupportedVersionCode`) show a blocking **Update Required** screen.
4. Tapping **Update Now** downloads the APK with live progress and cancellation support, verifies the SHA-256 hash against `manifest.sha256`, requests `REQUEST_INSTALL_PACKAGES` permission if needed, and launches the standard Android Package Installer via `FileProvider`.

---

## Troubleshooting

- **"App not installed as package conflicts with an existing package"**: The new APK was signed with a different certificate than the currently installed version. Either sign with the original certificate (Option A) or uninstall the old app once before installing the new release.
- **In-app update says "Blocked untrusted download URL" or "Invalid update checksum metadata"**: Confirm `version.json` has a 64-character `sha256` (generated automatically by CI) and `downloadUrl` points to `https://github.com/venkatesh-0007/attendance/releases/download/...`.
- **Update check still shows an older version right after release**: GitHub raw CDN caches files briefly; wait ~1–2 minutes and tap **Settings -> App Updates -> Check Now**.
- **Gradle `assembleRelease` produces an unsigned APK locally**: Release signing only activates when `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` environment variables are all set and valid.
- **PDF export doesn't open share sheet**: Make sure a PDF viewer or sharing app is installed and verify `app/src/main/res/xml/file_paths.xml` includes `<cache-path name="pdf" path="pdf/" />`.
