package com.attendance.app.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.repository.AttendanceRepository
import com.attendance.app.update.UpdateManager
import com.attendance.app.update.UpdateState
import com.attendance.app.worker.SyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: AttendanceRepository,
    private val prefs: SecurePreferences,
    private val updateManager: UpdateManager
) : ViewModel() {

    val updateState: StateFlow<UpdateState> = updateManager.state
    val installedVersionName: String get() = updateManager.installedVersionName
    val installedVersionCode: Int get() = updateManager.installedVersionCode

    fun checkForUpdates() {
        updateManager.checkForUpdates(force = true)
    }

    var darkMode by mutableStateOf(prefs.darkMode)
        private set

    var accentColor by mutableStateOf(prefs.accentColor)
        private set

    var notificationThreshold by mutableStateOf(prefs.notificationThreshold)
        private set

    var refreshIntervalMinutes by mutableStateOf(prefs.refreshIntervalMinutes)
        private set

    var savedAccounts by mutableStateOf(repository.savedAccounts.value)
        private set

    var currentStudentId by mutableStateOf(prefs.studentId)
        private set

    var autoSyncEnabled by mutableStateOf(prefs.autoSyncEnabled)
        private set

    var autoSyncActiveHoursOnly by mutableStateOf(prefs.autoSyncActiveHoursOnly)
        private set

    var activeStartHour by mutableStateOf(prefs.activeStartHour)
        private set

    var activeEndHour by mutableStateOf(prefs.activeEndHour)
        private set

    init {
        viewModelScope.launch {
            repository.savedAccounts.collect { accounts ->
                savedAccounts = accounts
            }
        }
        viewModelScope.launch {
            repository.currentAccount.collect { account ->
                currentStudentId = account?.studentId ?: prefs.studentId
            }
        }
    }

    val attendanceStateFlow = repository.attendance
    val isRefreshing: StateFlow<Boolean> = repository.isRefreshing

    val lastUpdated: StateFlow<Long> = repository.lastUpdated

    fun updateDarkMode(mode: String, context: Context) {
        prefs.darkMode = mode
        darkMode = mode
        refreshWidgets(context)
    }

    fun updateAccentColor(hex: String?, context: Context) {
        prefs.accentColor = hex
        accentColor = hex
        refreshWidgets(context)
    }

    fun updateNotificationThreshold(threshold: Int, context: Context) {
        prefs.notificationThreshold = threshold
        notificationThreshold = threshold
        refreshWidgets(context)
    }

    fun updateRefreshInterval(minutes: Int, context: Context) {
        prefs.refreshIntervalMinutes = minutes
        refreshIntervalMinutes = minutes
        rescheduleWorker(context)
    }

    fun updateAutoSyncEnabled(enabled: Boolean, context: Context) {
        prefs.autoSyncEnabled = enabled
        autoSyncEnabled = enabled
        if (enabled) {
            rescheduleWorker(context)
        } else {
            SyncScheduler.cancelPeriodicSync(context.applicationContext)
        }
    }

    fun updateAutoSyncActiveHoursOnly(enabled: Boolean) {
        prefs.autoSyncActiveHoursOnly = enabled
        autoSyncActiveHoursOnly = enabled
    }

    fun updateActiveHours(startHour: Int, endHour: Int) {
        prefs.activeStartHour = startHour
        prefs.activeEndHour = endHour
        activeStartHour = startHour
        activeEndHour = endHour
    }

    private fun refreshWidgets(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                com.attendance.app.widget.WidgetUpdater.updateAll(context)
            }
        }
    }

    fun switchAccount(studentId: String, context: Context) {
        repository.switchAccount(studentId)
        currentStudentId = prefs.studentId
        savedAccounts = repository.getSavedAccounts()
        refreshWidgets(context)
        val pass = prefs.password
        if (!studentId.isNullOrBlank() && !pass.isNullOrBlank()) {
            viewModelScope.launch {
                repository.fetchAttendance(studentId, pass)
            }
        }
    }

    fun removeAccount(studentId: String, context: Context) {
        repository.removeAccount(studentId)
        savedAccounts = repository.getSavedAccounts()
        currentStudentId = prefs.studentId
        refreshWidgets(context)
    }

    fun updateAccountCustomName(studentId: String, customName: String, context: Context) {
        repository.updateAccountCustomName(studentId, customName)
        savedAccounts = repository.getSavedAccounts()
        refreshWidgets(context)
    }

    fun logout() {
        repository.logoutAll()
    }

    fun clearCache() {
        repository.clearCache()
    }

    fun refresh() {
        val studentId = prefs.studentId ?: return
        val password = prefs.password ?: return

        viewModelScope.launch {
            repository.fetchAttendance(studentId, password)
        }
    }

    private fun rescheduleWorker(context: Context) {
        SyncScheduler.schedulePeriodicSync(context.applicationContext, replaceExisting = true)
    }
}
