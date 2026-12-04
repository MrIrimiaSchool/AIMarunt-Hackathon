package com.example.efficiency.di

import android.content.Context
import com.example.efficiency.data.remote.AuthInterceptor
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.repository.AuthRepository
import com.example.efficiency.data.repository.GroupRepository
import com.example.efficiency.data.repository.MemberRepository
import com.example.efficiency.data.repository.TaskRepository
import com.example.efficiency.data.session.SessionManager
import com.example.efficiency.data.settings.ThemePreferences
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

const val BASE_URL = "https://10.0.2.2:5443/"

class AppContainer(context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    val sessionManager = SessionManager()
    val themePreferences = ThemePreferences(context)

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor(sessionManager))
        .build()

    private val api: EfficiencyApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(EfficiencyApi::class.java)

    private val errorMessageMapper = ErrorMessageMapper(json, context.resources)

    val authRepository = AuthRepository(api, errorMessageMapper, sessionManager)
    val taskRepository = TaskRepository(api, errorMessageMapper)
    val memberRepository = MemberRepository(api, errorMessageMapper)
    val groupRepository = GroupRepository(api, errorMessageMapper)
}
