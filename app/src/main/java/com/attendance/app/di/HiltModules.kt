package com.attendance.app.di

import android.content.Context
import com.attendance.app.data.api.ApiConfig
import com.attendance.app.data.api.AttendanceApi
import com.attendance.app.data.api.AttendanceDataSource
import com.attendance.app.data.api.VercelAttendanceDataSource
import com.attendance.app.data.local.SecurePreferences
import com.attendance.app.data.repository.AttendanceRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HiltModules {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideSecurePreferences(@ApplicationContext context: Context): SecurePreferences {
        return SecurePreferences.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val httpsOnlyInterceptor = Interceptor { chain ->
            val request = chain.request()
            if (!request.url.isHttps) {
                throw IOException("Insecure HTTP requests are blocked.")
            }
            chain.proceed(request)
        }

        return OkHttpClient.Builder()
            .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
            .addInterceptor(httpsOnlyInterceptor)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Provides
    @Singleton
    fun provideAttendanceApi(okHttpClient: OkHttpClient, json: Json): AttendanceApi {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(ApiConfig.ATTENDANCE_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(AttendanceApi::class.java)
    }

    @Provides
    @Singleton
    fun provideAttendanceDataSource(
        api: AttendanceApi,
        json: Json
    ): AttendanceDataSource {
        return VercelAttendanceDataSource(api, json)
    }

    @Provides
    @Singleton
    fun provideAttendanceRepository(
        @ApplicationContext context: Context,
        dataSource: AttendanceDataSource,
        prefs: SecurePreferences,
        json: Json
    ): AttendanceRepository {
        return AttendanceRepository(dataSource, prefs, json, context)
    }
}
