package com.attendance.app

import com.attendance.app.data.api.AttendanceParser
import com.attendance.app.data.model.AttendanceResponse
import com.attendance.app.data.model.OverallAttendanceStatus
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AttendanceSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        isLenient = true
    }

    @Test
    fun testAttendanceResponseDeserialization() {
        val payload = """
            {
                "roll_number": ":24L31A4461",
                "total_info": {
                    "total_attended": 137,
                    "total_held": 179,
                    "total_percentage": "76.54%",
                    "hours_can_skip": 3,
                    "additional_hours_needed": 0
                },
                "subjectwise_summary": [
                    {
                        "subject_name": "CNA \u0026 P",
                        "attended": 12,
                        "held": 16,
                        "percentage": "75.0%",
                        "hours_can_skip": 0,
                        "hours_needed": 0
                    }
                ],
                "attendance_table": {
                    "headers": ["Sl.No", "Subject"],
                    "rows": [["1", "CNA \u0026 P"]]
                }
            }
        """.trimIndent()

        val response = json.decodeFromString<AttendanceResponse>(payload)

        assertNotNull(response)
        assertEquals(":24L31A4461", response.rollNumber)
        assertNotNull(response.totalInfo)
        assertEquals(137, response.totalInfo?.totalAttended)
        assertEquals(179, response.totalInfo?.totalHeld)
        assertEquals("76.54%", response.totalInfo?.totalPercentage)
        assertEquals(76.54, response.overallPercentage, 0.001)

        assertEquals(1, response.subjectwiseSummary?.size)
        val subject = response.subjectwiseSummary!![0]
        assertEquals("CNA \u0026 P", subject.subjectName)
        assertEquals("75.0%", subject.percentage)
        assertEquals(75.0, subject.percentageDouble, 0.001)

        assertNotNull(response.attendanceTable)
        assertEquals(2, response.attendanceTable?.headers?.size)
        assertEquals(1, response.attendanceTable?.rows?.size)
    }

    @Test
    fun testFlexibleTypesAndMissingFieldsParsing() {
        val payload = """
            {
                "roll_number": "24L31A4461",
                "unknown_extra_field": {"nested": true},
                "total_info": {
                    "total_attended": "90",
                    "total_held": 100.0,
                    "total_percentage": 90.0,
                    "hours_can_skip": null,
                    "additional_hours_needed": null
                },
                "subjectwise_summary": [
                    {
                        "subject_name": "Operating Systems",
                        "attended": 18,
                        "held": 20,
                        "percentage": 90.0
                    }
                ],
                "attendance_table": {
                    "headers": ["Sl.No", "Subject", "23/07", "Atted/Held", "%"],
                    "rows": [[1, "Operating Systems", "PP", "18/20", 90.0]]
                }
            }
        """.trimIndent()

        val result = AttendanceParser.parse(payload, json)
        assertTrue(result.isSuccess)
        val response = result.getOrThrow()

        assertEquals(90, response.attendedCount)
        assertEquals(100, response.heldCount)
        assertEquals(90.0, response.overallPercentage, 0.001)
        val subject = response.subjectwiseSummary!!.first()
        assertEquals("90.0%", subject.displayPercentage)
        assertEquals(4, subject.canSkipForThreshold(75.0))
        assertEquals(2, subject.canSkipForThreshold(80.0))
        assertEquals("1", response.attendanceTable?.rows?.first()?.get(0))
    }

    @Test
    fun testDoubleEncodedJsonParsing() {
        val inner = """{"roll_number":"24L31A4461","total_info":{"total_attended":75,"total_held":100,"total_percentage":"75.0%"}}"""
        val wrapped = json.encodeToString(kotlinx.serialization.serializer<String>(), inner)
        val result = AttendanceParser.parse(wrapped, json)
        assertTrue(result.isSuccess)
        assertEquals(75.0, result.getOrThrow().overallPercentage, 0.001)
    }

    @Test
    fun testErrorResponsesAndSanitization() {
        val errorPayload = """{"error": "Attendance table not found"}"""
        val result = AttendanceParser.parse(errorPayload, json)
        assertTrue(result.isFailure)
        assertEquals("Attendance table not found", result.exceptionOrNull()?.message)

        val detailPayload = """{"detail": "Invalid credentials"}"""
        val extracted = AttendanceParser.extractErrorMessage(detailPayload, 401, json)
        assertEquals("Invalid credentials", extracted)

        val validationPayload = """{"detail":[{"type":"missing","loc":["query","student_id"],"msg":"Field required"}]}"""
        assertEquals("Field required", AttendanceParser.extractErrorMessage(validationPayload, 422, json))

        // Verify encodeDefaults=true round-trip with null fields does not crash or corrupt JSON
        val minimalPayload = """
            {
                "roll_number": "24L31A4461",
                "total_info": {
                    "total_attended": 40,
                    "total_held": 50,
                    "total_percentage": "80.0%"
                }
            }
        """.trimIndent()
        val parsedMinimal = AttendanceParser.parse(minimalPayload, json).getOrThrow()
        val reEncoded = json.encodeToString(AttendanceResponse.serializer(), parsedMinimal)
        val reDecoded = json.decodeFromString<AttendanceResponse>(reEncoded)
        assertEquals(40, reDecoded.attendedCount)
        assertEquals(80.0, reDecoded.overallPercentage, 0.001)

        val leakyMessage = "timeout for https://attendancetracker-six.vercel.app/api/vercel/attendance?student_id=123&password=secret"
        val sanitized = AttendanceParser.sanitizeMessage(leakyMessage)
        assertFalse(sanitized.contains("secret"))
        assertFalse(sanitized.contains("password="))
    }

    @Test
    fun testTodaySummaryCalculation() {
        val payload = """
            {
                "attendance_table": {
                    "headers": ["Sl.No", "Subject", "23/07"],
                    "rows": [
                        ["1", "Math", "P"],
                        ["2", "Physics", "A"],
                        ["3", "Chemistry", "PP"]
                    ]
                }
            }
        """.trimIndent()
        val response = json.decodeFromString<AttendanceResponse>(payload)
        val summary = response.getTodaySummary("23/07")
        assertEquals(3, summary.first)
        assertEquals(1, summary.second)
    }

    @Test
    fun testTodayColumnIndexWithDateHeaders() {
        val payload = """
            {
                "attendance_table": {
                    "headers": ["Sl.No", "Subject", "22/06", "24/07", "25/07", "27/07", "Atted/Held", "%"],
                    "rows": [
                        ["1", "Math", "P", "A", "H", "L", "17/19", "89.47%"]
                    ]
                }
            }
        """.trimIndent()
        val response = json.decodeFromString<AttendanceResponse>(payload)

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.MONTH, Calendar.JULY)
        calendar.set(Calendar.DAY_OF_MONTH, 27)

        assertEquals(5, response.getTodayColumnIndex("27/07"))
        assertEquals(4, response.getTodayColumnIndex("25/07"))
        assertEquals(-1, response.getTodayColumnIndex("28/07"))
    }

    @Test
    fun testSimulationWithHolidaysAndExtraPeriods() {
        val payload = """
            {
                "total_info": {
                    "total_attended": 80,
                    "total_held": 100,
                    "total_percentage": "80.00%"
                }
            }
        """.trimIndent()
        val response = json.decodeFromString<AttendanceResponse>(payload)
        val day1 = 1700000000000L
        val day2 = 1700086400000L

        // day1 is marked as BOTH leave and holiday -> holiday takes precedence, 0 extra held
        val simHolidayOverride = response.calculateSimulation(
            leaveDates = setOf(day1),
            holidayDates = setOf(day1),
            targetThreshold = 75.0
        )
        assertEquals(80.0, simHolidayOverride.simulatedPercentage, 0.001)

        // day2 leave (6 periods default) + 4 extra skipped = +10 held -> 80/110 = 72.73%
        val simWithLeaveAndSkip = response.calculateSimulation(
            leaveDates = setOf(day2),
            holidayDates = setOf(day1),
            targetThreshold = 75.0,
            additionalSkippedPeriods = 4
        )
        assertEquals(110, simWithLeaveAndSkip.simulatedHeld)
        assertEquals(72.727, simWithLeaveAndSkip.simulatedPercentage, 0.01)
    }

    @Test
    fun testWidgetStateMappingRespectsCustomThresholdAndName() {
        val payload = """
            {
                "student_name": "Venkatesh",
                "roll_number": ":24L31A4461",
                "total_info": {
                    "total_attended": 80,
                    "total_held": 100,
                    "total_percentage": "80.00%",
                    "hours_can_skip": 6,
                    "additional_hours_needed": 0
                }
            }
        """.trimIndent()
        val response = json.decodeFromString<AttendanceResponse>(payload)

        val safeWidget = response.toWidgetState(targetThreshold = 75.0, lastUpdatedMillis = 1000L, customName = "My Acc")
        assertEquals("My Acc", safeWidget.studentName)
        assertEquals(6, safeWidget.periodsCanSkip)
        assertEquals(OverallAttendanceStatus.SAFE, safeWidget.attendanceStatus)

        val criticalWidget = response.toWidgetState(targetThreshold = 85.0, lastUpdatedMillis = 1000L)
        assertEquals("Venkatesh", criticalWidget.studentName)
        assertEquals(OverallAttendanceStatus.CRITICAL, criticalWidget.attendanceStatus)
        assertEquals(34, criticalWidget.periodsNeedToAttend)
    }
}
