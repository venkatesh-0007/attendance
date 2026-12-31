package com.attendance.app.worker

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.model.UserAccount
import com.attendance.app.data.repository.AttendanceRepository
import com.attendance.app.util.NotificationHelper
import com.attendance.app.widget.WidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted params: WorkerParameters,
    private val repository: AttendanceRepository,
    private val prefs: SecurePreferences
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val isForceSync = inputData.getBoolean("FORCE_SYNC", false)

        try {
            if (!isNetworkAvailable()) {
                return@withContext Result.retry()
            }

            if (!isForceSync && !prefs.autoSyncEnabled) {
                return@withContext Result.success()
            }

            if (!isForceSync && !prefs.isCurrentlyInActiveHours()) {
                return@withContext Result.success()
            }

            val accounts = repository.getSavedAccounts()
            val accountsToSync = if (accounts.isNotEmpty()) accounts else {
                val id = prefs.studentId
                val pass = prefs.password
                if (!id.isNullOrBlank() && !pass.isNullOrBlank()) {
                    listOf(UserAccount(id, pass))
                } else emptyList()
            }

            if (accountsToSync.isEmpty()) {
                return@withContext Result.failure()
            }

            var anySuccess = false
            for (account in accountsToSync) {
                val isCurrentActive = (account.studentId == prefs.studentId)
                val result = repository.fetchAttendance(
                    account.studentId,
                    account.password,
                    makeActive = isCurrentActive
                )
                if (result.isSuccess) {
                    anySuccess = true
                    val response = result.getOrNull()
                    response?.overallPercentage?.let { percentage ->
                        val threshold = prefs.notificationThreshold
                        if (percentage < threshold && isCurrentActive) {
                            NotificationHelper.showLowAttendanceNotification(context, percentage, threshold)
                        }
                    }
                }
            }

            if (anySuccess) Result.success() else Result.retry()
        } finally {
            // Always update widgets so the refresh indicator never gets stuck spinning
            runCatching { WidgetUpdater.updateAll(context) }
        }
    }

    private fun isNetworkAvailable(): Boolean {
        return runCatching {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNetwork = connectivityManager?.activeNetwork ?: return@runCatching false
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        }.getOrDefault(true)
    }
}
