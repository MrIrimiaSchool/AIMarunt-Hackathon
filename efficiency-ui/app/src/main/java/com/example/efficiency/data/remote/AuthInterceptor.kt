package com.example.efficiency.data.remote

import com.example.efficiency.data.session.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessionManager: SessionManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sessionManager.session.value?.accessToken
        val request = chain.request().let { original ->
            if (token == null) original
            else original.newBuilder().header("Authorization", "Bearer $token").build()
        }
        val response = chain.proceed(request)
        if (response.code == 401 && !request.url.encodedPath.startsWith("/api/auth/")) {
            sessionManager.clear()
        }
        return response
    }
}
