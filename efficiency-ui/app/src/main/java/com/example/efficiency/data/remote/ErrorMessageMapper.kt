package com.example.efficiency.data.remote

import android.content.res.Resources
import android.util.Log
import androidx.annotation.StringRes
import com.example.efficiency.R
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

private const val TAG = "EfficiencyApi"

class ErrorMessageMapper(
    private val json: Json,
    private val resources: Resources,
) {

    fun messageFor(throwable: Throwable): String {
        Log.w(TAG, "API request failed", throwable)
        return when (throwable) {
            is HttpException -> messageFromErrorBody(
                body = throwable.response()?.errorBody()?.string(),
                fallback = if (throwable.code() == 403) R.string.error_forbidden else R.string.error_generic,
            )
            is IOException -> resources.getString(R.string.error_server_unreachable)
            else -> resources.getString(R.string.error_generic)
        }
    }

    private fun messageFromErrorBody(body: String?, @StringRes fallback: Int): String {
        val problem = body
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString<ProblemDetailsDto>(it) }.getOrNull() }

        return problem?.detail?.takeIf { it.isNotBlank() }
            ?: problem?.errors?.values?.flatten()?.firstOrNull { it.isNotBlank() }
            ?: problem?.title?.takeIf { it.isNotBlank() }
            ?: resources.getString(fallback)
    }
}
