package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.EfficiencyApi
import com.example.efficiency.data.remote.ErrorMessageMapper
import com.example.efficiency.data.remote.LoginRequest
import com.example.efficiency.data.session.Session
import com.example.efficiency.data.session.SessionManager

class AuthRepository(
    private val api: EfficiencyApi,
    private val errors: ErrorMessageMapper,
    private val sessionManager: SessionManager,
) {

    suspend fun login(username: String, password: String): Result<Unit> =
        errors.safeApiCall { api.login(LoginRequest(username, password)) }
            .map { response -> sessionManager.start(Session(response.accessToken, response.member)) }

    fun logout() = sessionManager.clear()
}
