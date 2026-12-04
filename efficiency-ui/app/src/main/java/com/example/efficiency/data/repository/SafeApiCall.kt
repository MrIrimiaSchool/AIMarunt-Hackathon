package com.example.efficiency.data.repository

import com.example.efficiency.data.remote.ErrorMessageMapper
import kotlin.coroutines.cancellation.CancellationException

class ApiException(message: String) : Exception(message)

internal suspend fun <T> ErrorMessageMapper.safeApiCall(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(ApiException(messageFor(e)))
    }
