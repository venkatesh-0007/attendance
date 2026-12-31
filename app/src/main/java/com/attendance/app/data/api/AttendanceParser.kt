package com.attendance.app.data.api

import com.attendance.app.data.model.AttendanceResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Parses and validates raw attendance JSON payloads safely, handling:
 * - double-encoded JSON strings
 * - alternative backend error keys (error, message, detail)
 * - missing or malformed optional fields
 */
object AttendanceParser {

    fun parse(rawBody: String, json: Json): Result<AttendanceResponse> {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(Exception("Empty response received from attendance server"))
        }

        // Handle double-encoded JSON string payloads (e.g. "\"{\\\"roll_number\\\":...}\"")
        val unwrappedJson = if (trimmed.startsWith("\"")) {
            runCatching { json.decodeFromString<String>(trimmed) }.getOrDefault(trimmed).trim()
        } else {
            trimmed
        }

        if (!unwrappedJson.startsWith("{")) {
            return Result.failure(Exception("Unexpected server response format"))
        }

        val parsed = runCatching {
            json.decodeFromString<AttendanceResponse>(unwrappedJson)
        }.getOrElse {
            return Result.failure(Exception("Unable to parse attendance data"))
        }

        val serverError = parsed.error?.takeIf { it.isNotBlank() }
            ?: extractFallbackErrorMessage(unwrappedJson, json)

        if (serverError != null && parsed.totalInfo == null && parsed.subjectwiseSummary.isNullOrEmpty()) {
            return Result.failure(Exception(sanitizeMessage(serverError)))
        }

        val hasData = parsed.totalInfo != null ||
            !parsed.subjectwiseSummary.isNullOrEmpty() ||
            (parsed.attendanceTable?.rows?.isNotEmpty() == true)

        if (!hasData) {
            return Result.failure(Exception("No attendance records returned for this account"))
        }

        return Result.success(parsed)
    }

    fun extractErrorMessage(rawBody: String?, statusCode: Int, json: Json): String {
        if (!rawBody.isNullOrBlank()) {
            val trimmed = rawBody.trim()
            val unwrapped = if (trimmed.startsWith("\"")) {
                runCatching { json.decodeFromString<String>(trimmed) }.getOrDefault(trimmed).trim()
            } else {
                trimmed
            }
            if (unwrapped.startsWith("{")) {
                extractFallbackErrorMessage(unwrapped, json)?.let {
                    return sanitizeMessage(it)
                }
            }
        }
        return when (statusCode) {
            400 -> "Invalid request parameters. Check your Student ID."
            401, 403 -> "Invalid Student ID or password."
            404 -> "Attendance service endpoint not found."
            429 -> "Too many requests. Please wait a moment and try again."
            in 500..599 -> "Attendance server is temporarily unavailable ($statusCode)."
            else -> "Request failed with status $statusCode."
        }
    }

    private fun extractFallbackErrorMessage(jsonText: String, json: Json): String? {
        val obj = runCatching { json.parseToJsonElement(jsonText) as? JsonObject }.getOrNull() ?: return null
        for (key in listOf("error", "detail", "message")) {
            val element = obj[key] ?: continue
            if (element is JsonPrimitive) {
                val value = element.contentOrNull?.trim()
                if (!value.isNullOrBlank()) return value
            } else if (element is kotlinx.serialization.json.JsonArray) {
                val firstMsg = element.firstNotNullOfOrNull { item ->
                    ((item as? JsonObject)?.get("msg") as? JsonPrimitive)?.contentOrNull?.trim()
                }
                if (!firstMsg.isNullOrBlank()) return firstMsg
            }
        }
        return null
    }

    /**
     * Ensures error text never leaks credentials or full request URLs.
     */
    fun sanitizeMessage(raw: String?): String {
        if (raw.isNullOrBlank()) return "Unable to fetch attendance data."
        val lower = raw.lowercase()
        return if (lower.contains("password=") || lower.contains("student_id=") || lower.contains("http://") || lower.contains("https://")) {
            "Network request failed. Please check your connection and try again."
        } else {
            raw.take(240)
        }
    }
}
