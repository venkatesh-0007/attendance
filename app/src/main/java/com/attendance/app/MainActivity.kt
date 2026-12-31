package com.attendance.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.repository.AttendanceRepository
import com.attendance.app.theme.AttendanceTheme
import com.attendance.app.update.UpdateManager
import com.attendance.app.update.UpdateOverlay
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var repository: AttendanceRepository

    @Inject
    lateinit var prefs: SecurePreferences

    @Inject
    lateinit var updateManager: UpdateManager

    private var targetScreenState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleWidgetIntent(intent)
        updateManager.checkForUpdates(force = false)

        setContent {
            var darkModeSetting by remember { mutableStateOf(prefs.darkMode) }
            var accentColorHex by remember { mutableStateOf(prefs.accentColor) }

            DisposableEffect(prefs) {
                val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    when (key) {
                        "dark_mode" -> darkModeSetting = prefs.darkMode
                        "accent_color_hex" -> accentColorHex = prefs.accentColor
                    }
                }
                prefs.registerChangeListener(listener)
                onDispose {
                    prefs.unregisterChangeListener(listener)
                }
            }

            val darkTheme = when (darkModeSetting) {
                "LIGHT" -> false
                "DARK" -> true
                else -> isSystemInDarkTheme()
            }

            SideEffect {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            val accentColor = remember(accentColorHex) {
                accentColorHex?.let { hex ->
                    try {
                        Color(android.graphics.Color.parseColor(hex))
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            AttendanceTheme(
                darkTheme = darkTheme,
                accentColor = accentColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MainNavigation(initialTarget = targetScreenState)
                        UpdateOverlay(updateManager = updateManager)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        val studentId = intent.getStringExtra("selected_student_id")
        val targetScreen = intent.getStringExtra("target_screen")

        if (!studentId.isNullOrBlank()) {
            repository.switchAccount(studentId)
        }
        if (!targetScreen.isNullOrBlank()) {
            targetScreenState = targetScreen
        }
    }
}
