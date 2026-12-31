package com.attendance.app.data.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AttendanceApi {

    @GET("api/vercel/attendance")
    suspend fun getAttendance(
        @Query("student_id") studentId: String,
        @Query("password") password: String,
        @Query("code") code: String = ApiConfig.INSTITUTION_CODE
    ): Response<ResponseBody>
}
