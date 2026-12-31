package com.attendance.app.data.api

import com.attendance.app.data.model.AttendanceResponse
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.net.ssl.SSLException

/**
 * Modular abstraction over the remote attendance provider.
 * Replacing the third-party backend with a custom server only requires
 * providing a different implementation of this interface in Hilt.
 */
interface AttendanceDataSource {
    suspend fun fetchAttendance(studentId: String, password: String): Result<AttendanceResponse>
}

class VercelAttendanceDataSource @Inject constructor(
    private val api: AttendanceApi,
    private val json: Json
) : AttendanceDataSource {

    override suspend fun fetchAttendance(studentId: String, password: String): Result<AttendanceResponse> {
        val cleanId = studentId.trim()
        if (cleanId.isEmpty() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Student ID and password are required."))
        }

        return try {
            val response = api.getAttendance(
                studentId = cleanId,
                password = password,
                code = ApiConfig.INSTITUTION_CODE
            )
            val bodyString = response.body()?.string() ?: response.errorBody()?.string()

            if (!response.isSuccessful) {
                val message = AttendanceParser.extractErrorMessage(bodyString, response.code(), json)
                return Result.failure(Exception(message))
            }

            if (bodyString == null) {
                return Result.failure(Exception("Empty response from attendance server."))
            }

            AttendanceParser.parse(bodyString, json)
        } catch (e: UnknownHostException) {
            Result.failure(Exception("No internet connection or server unreachable."))
        } catch (e: SocketTimeoutException) {
            Result.failure(Exception("Request timed out. The server may be waking up—please try again."))
        } catch (e: ConnectException) {
            Result.failure(Exception("Could not connect to the attendance server."))
        } catch (e: SSLException) {
            Result.failure(Exception("Secure HTTPS connection failed."))
        } catch (e: IOException) {
            Result.failure(Exception(AttendanceParser.sanitizeMessage(e.message)))
        } catch (e: Exception) {
            Result.failure(Exception(AttendanceParser.sanitizeMessage(e.message)))
        }
    }
}
