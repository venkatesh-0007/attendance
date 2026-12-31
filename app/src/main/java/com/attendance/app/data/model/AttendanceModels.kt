package com.attendance.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

@Serializable
data class SimulationResult(
    val originalPercentage: Double = 0.0,
    val simulatedPercentage: Double = 0.0,
    val originalAttended: Int = 0,
    val simulatedAttended: Int = 0,
    val originalHeld: Int = 0,
    val simulatedHeld: Int = 0,
    val originalCanSkip: Int = 0,
    val simulatedCanSkip: Int = 0,
    val originalNeedToAttend: Int = 0,
    val simulatedNeedToAttend: Int = 0,
    val addedLeavesCount: Int = 0,
    val addedHolidaysCount: Int = 0
)

@Serializable
enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    HOLIDAY,
    LEAVE,
    UPCOMING
}

val AttendanceStatus.title: String
    get() = when (this) {
        AttendanceStatus.PRESENT -> "Present"
        AttendanceStatus.ABSENT -> "Absent"
        AttendanceStatus.HOLIDAY -> "Holiday"
        AttendanceStatus.LEAVE -> "Leave"
        AttendanceStatus.UPCOMING -> "Upcoming"
    }

@Serializable
enum class OverallAttendanceStatus {
    SAFE,
    WARNING,
    CRITICAL
}

@Serializable
data class AttendanceWidgetState(
    val attendancePercentage: Double = 0.0,
    val attendanceStatus: OverallAttendanceStatus = OverallAttendanceStatus.SAFE,
    val periodsCanSkip: Int = 0,
    val periodsNeedToAttend: Int = 0,
    val todayAttendanceTimeline: List<AttendanceStatus> = emptyList(),
    val attendedClasses: Int = 0,
    val heldClasses: Int = 0,
    val lastUpdated: String = "",
    val studentName: String = "",
    val targetMargin: String = ""
)

@Serializable
data class UserAccount(
    val studentId: String,
    val password: String,
    val studentName: String? = null,
    val customName: String? = null
) {
    val displayName: String
        get() = when {
            !customName.isNullOrBlank() -> customName
            !studentName.isNullOrBlank() -> studentName
            else -> "Account ($studentId)"
        }
}

@Serializable
data class TotalInfo(
    @Serializable(with = FlexibleIntSerializer::class)
    @SerialName("total_attended") val totalAttended: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    @SerialName("total_held") val totalHeld: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("total_percentage") val totalPercentage: String = "0.0%",
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("hours_can_skip") val hoursCanSkip: Int? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("additional_hours_needed") val additionalHoursNeeded: Int? = null
)

@Serializable
data class SubjectSummary(
    @Serializable(with = FlexibleStringSerializer::class)
    @SerialName("subject_name") val subjectName: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    val attended: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    val held: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    val percentage: String = "0.0%",
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("hours_can_skip") val hoursCanSkip: Int? = null,
    @Serializable(with = FlexibleNullableIntSerializer::class)
    @SerialName("hours_needed") val hoursNeeded: Int? = null
) {
    val percentageDouble: Double
        get() {
            val parsed = percentage.replace("%", "").trim().toDoubleOrNull()
            return parsed ?: if (held > 0) (attended.toDouble() / held.toDouble()) * 100.0 else 0.0
        }

    val displayPercentage: String
        get() {
            val trimmed = percentage.trim()
            return when {
                trimmed.isEmpty() -> String.format(Locale.US, "%.2f%%", percentageDouble)
                trimmed.endsWith("%") -> trimmed
                else -> "$trimmed%"
            }
        }

    fun canSkipForThreshold(targetThreshold: Double = 75.0): Int {
        if (targetThreshold == 75.0 && hoursCanSkip != null) {
            return maxOf(0, hoursCanSkip)
        }
        if (held <= 0 || percentageDouble < targetThreshold) return 0
        val factor = targetThreshold / 100.0
        if (factor <= 0.0) return 0
        return maxOf(0, floor((attended - factor * held) / factor).toInt())
    }

    fun needToAttendForThreshold(targetThreshold: Double = 75.0): Int {
        if (targetThreshold == 75.0 && hoursNeeded != null) {
            return maxOf(0, hoursNeeded)
        }
        if (held <= 0 || percentageDouble >= targetThreshold) return 0
        val factor = targetThreshold / 100.0
        val divisor = 1.0 - factor
        if (divisor <= 0.0) return 0
        return maxOf(0, ceil((factor * held - attended) / divisor).toInt())
    }
}

@Serializable
data class AttendanceTable(
    @Serializable(with = FlexibleStringListSerializer::class)
    val headers: List<String>? = null,
    @Serializable(with = FlexibleTableRowsSerializer::class)
    val rows: List<List<String>>? = null
)

@Serializable
data class TimetableDay(
    val day: String = "",
    val classes: List<TimetableClass> = emptyList()
)

@Serializable
data class TimetableClass(
    val subject: String = "",
    val time: String = "",
    val room: String? = null,
    val faculty: String? = null
)

@Serializable
data class FacultyInfo(
    val name: String = "",
    val subject: String? = null,
    val email: String? = null,
    val phone: String? = null
)
