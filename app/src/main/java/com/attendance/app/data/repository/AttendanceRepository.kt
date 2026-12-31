package com.attendance.app.data.repository

import android.content.Context
import com.attendance.app.data.api.AttendanceDataSource
import com.attendance.app.data.api.AttendanceParser
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.model.AttendanceResponse
import com.attendance.app.data.model.UserAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class AttendanceRepository(
    private val dataSource: AttendanceDataSource,
    private val prefs: SecurePreferences,
    private val json: Json,
    private val context: Context? = null
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _attendance = MutableStateFlow<AttendanceResponse?>(null)
    val attendance: StateFlow<AttendanceResponse?> = _attendance.asStateFlow()

    private val _lastUpdated = MutableStateFlow<Long>(0L)
    val lastUpdated: StateFlow<Long> = _lastUpdated.asStateFlow()

    private val _isRefreshing = MutableStateFlow<Boolean>(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _refreshError = MutableStateFlow<String?>(null)
    val refreshError: StateFlow<String?> = _refreshError.asStateFlow()

    private val _currentAccount = MutableStateFlow<UserAccount?>(null)
    val currentAccount: StateFlow<UserAccount?> = _currentAccount.asStateFlow()

    private val _savedAccounts = MutableStateFlow<List<UserAccount>>(emptyList())
    val savedAccounts: StateFlow<List<UserAccount>> = _savedAccounts.asStateFlow()

    init {
        loadCachedData()
    }

    private fun updateStateFlows(studentId: String?) {
        val accounts = getSavedAccounts()
        _savedAccounts.value = accounts
        val id = studentId ?: prefs.studentId
        if (!id.isNullOrBlank()) {
            _lastUpdated.value = prefs.getLastUpdated(id)
            _currentAccount.value = accounts.find { it.studentId == id }
        } else {
            _lastUpdated.value = 0L
            _currentAccount.value = null
        }
    }

    private fun loadCachedData() {
        val studentId = prefs.studentId ?: run {
            updateStateFlows(null)
            return
        }
        updateStateFlows(studentId)
        val cachedJson = prefs.getAttendanceCache(studentId)
        if (!cachedJson.isNullOrBlank()) {
            runCatching {
                _attendance.value = json.decodeFromString<AttendanceResponse>(cachedJson)
            }
        }
    }

    fun getSavedAccounts(): List<UserAccount> {
        val jsonStr = prefs.accountsJson ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(UserAccount.serializer()), jsonStr)
        }.getOrDefault(emptyList())
    }

    private fun saveAccounts(accounts: List<UserAccount>) {
        val jsonStr = json.encodeToString(ListSerializer(UserAccount.serializer()), accounts)
        prefs.accountsJson = jsonStr
        updateStateFlows(prefs.studentId)
    }

    fun switchAccount(studentId: String) {
        val accounts = getSavedAccounts()
        val account = accounts.find { it.studentId == studentId } ?: return

        prefs.studentId = account.studentId
        prefs.password = account.password
        _attendance.value = null
        _refreshError.value = null
        loadCachedData()
        context?.let { ctx ->
            repoScope.launch {
                com.attendance.app.widget.WidgetUpdater.updateAll(ctx)
            }
        }
    }

    fun removeAccount(studentId: String) {
        val accounts = getSavedAccounts().toMutableList()
        accounts.removeAll { it.studentId == studentId }
        saveAccounts(accounts)
        prefs.removeAccountData(studentId)

        if (prefs.studentId == studentId) {
            val nextAccount = accounts.firstOrNull()
            if (nextAccount != null) {
                switchAccount(nextAccount.studentId)
            } else {
                logout()
            }
        } else {
            updateStateFlows(prefs.studentId)
        }
    }

    fun updateAccountCustomName(studentId: String, customName: String) {
        val accounts = getSavedAccounts().toMutableList()
        val idx = accounts.indexOfFirst { it.studentId == studentId }
        if (idx != -1) {
            val account = accounts[idx]
            accounts[idx] = account.copy(customName = customName.trim().ifBlank { null })
            saveAccounts(accounts)
        }
    }

    suspend fun fetchAttendance(
        studentId: String,
        password: String,
        makeActive: Boolean = (prefs.studentId == studentId.trim() || prefs.studentId.isNullOrBlank())
    ): Result<AttendanceResponse> = withContext(Dispatchers.IO) {
        val cleanId = studentId.trim()
        val shouldMakeActive = makeActive || (prefs.studentId == cleanId)
        if (shouldMakeActive) {
            _isRefreshing.value = true
            _refreshError.value = null
        }

        try {
            val result = dataSource.fetchAttendance(cleanId, password)
            val response = result.getOrElse { err ->
                val safeMsg = AttendanceParser.sanitizeMessage(err.message)
                if (shouldMakeActive) {
                    _refreshError.value = safeMsg
                }
                return@withContext Result.failure(Exception(safeMsg))
            }

            // Update saved accounts list
            val accounts = getSavedAccounts().toMutableList()
            val existingIdx = accounts.indexOfFirst { it.studentId == cleanId }
            val existingCustomName = if (existingIdx != -1) accounts[existingIdx].customName else null
            val name = response.studentName?.takeIf { it.isNotBlank() }
                ?: response.rollNumber?.trim()?.trimStart(':')?.trim()?.takeIf { it.isNotBlank() }
            val newAccount = UserAccount(
                studentId = cleanId,
                password = password,
                studentName = name,
                customName = existingCustomName
            )
            if (existingIdx != -1) {
                accounts[existingIdx] = newAccount
            } else {
                accounts.add(newAccount)
            }
            saveAccounts(accounts)

            // Save to encrypted preferences
            val jsonStr = json.encodeToString(AttendanceResponse.serializer(), response)
            val now = System.currentTimeMillis()
            prefs.setAttendanceCache(cleanId, jsonStr)
            prefs.setLastUpdated(cleanId, now)

            if (shouldMakeActive) {
                prefs.studentId = cleanId
                prefs.password = password
                _attendance.value = response
                _lastUpdated.value = now
                _refreshError.value = null
                updateStateFlows(cleanId)
            }

            context?.let { ctx ->
                com.attendance.app.widget.WidgetUpdater.updateAll(ctx)
            }

            Result.success(response)
        } catch (e: Exception) {
            val safeMsg = AttendanceParser.sanitizeMessage(e.message)
            if (shouldMakeActive) {
                _refreshError.value = safeMsg
            }
            Result.failure(Exception(safeMsg))
        } finally {
            if (shouldMakeActive) {
                _isRefreshing.value = false
            }
        }
    }

    fun logout() {
        prefs.clearCredentials()
        _attendance.value = null
        _refreshError.value = null
        updateStateFlows(null)
    }

    fun logoutAll() {
        val accounts = getSavedAccounts()
        accounts.forEach { prefs.removeAccountData(it.studentId) }
        prefs.accountsJson = null
        context?.let { ctx ->
            com.attendance.app.worker.SyncScheduler.cancelPeriodicSync(ctx)
        }
        logout()
    }

    fun clearCache() {
        val studentId = prefs.studentId ?: return
        prefs.removeAccountData(studentId)
        _attendance.value = null
        _lastUpdated.value = 0L
    }
}
