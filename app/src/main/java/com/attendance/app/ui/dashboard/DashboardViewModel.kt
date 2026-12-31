package com.attendance.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.model.UserAccount
import com.attendance.app.data.repository.AttendanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: AttendanceRepository,
    private val prefs: SecurePreferences
) : ViewModel() {

    val attendance = repository.attendance
    val isRefreshing: StateFlow<Boolean> = repository.isRefreshing
    val refreshError: StateFlow<String?> = repository.refreshError
    val lastUpdated: StateFlow<Long> = repository.lastUpdated
    val currentAccount: StateFlow<UserAccount?> = repository.currentAccount

    val savedAccounts: StateFlow<List<UserAccount>> = repository.savedAccounts

    val notificationThreshold: Int
        get() = prefs.notificationThreshold

    val currentAccountName: StateFlow<String?> = combine(
        repository.currentAccount,
        repository.attendance
    ) { account, attendance ->
        account?.displayName ?: attendance?.studentName ?: attendance?.rollNumber
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        // Automatically fetch if logged in with no cached data yet
        if (attendance.value == null && prefs.hasCredentials && !isRefreshing.value) {
            refresh()
        }
    }

    fun refresh() {
        val studentId = prefs.studentId ?: return
        val password = prefs.password ?: return

        viewModelScope.launch {
            repository.fetchAttendance(studentId, password)
        }
    }

    fun switchAccount(studentId: String) {
        repository.switchAccount(studentId)
        if (attendance.value == null) {
            refresh()
        }
    }
}
