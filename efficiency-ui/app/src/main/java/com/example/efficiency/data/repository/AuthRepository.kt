package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.AuthResponseDto
import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.LoginRequest
import com.example.efficiency.data.remote.RegisterRequest
import com.example.efficiency.data.session.Session
import com.example.efficiency.data.session.SessionManager

class AuthRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
    private val sessionManager: SessionManager,
) {

    suspend fun login(username: String, password: String): Result<Unit> =
        errors.safeApiCall { api.login(LoginRequest(username, password)) }
            .map(::startSession)

    suspend fun register(name: String, username: String, email: String, password: String): Result<Unit> =
        errors.safeApiCall { api.register(RegisterRequest(name, username, email, password)) }
            .map(::startSession)

    fun logout() = sessionManager.clear()

    private fun startSession(response: AuthResponseDto) {
        sessionManager.start(
            Session(
                accessToken = response.accessToken,
                member = response.member,
                permissions = response.permissions.toSet(),
            ),
        )
    }
}
