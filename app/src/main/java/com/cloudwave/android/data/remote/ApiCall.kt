package com.cloudwave.android.data.remote

import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.core.AppError
import com.cloudwave.android.data.remote.dto.ApiErrorDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

private val errorJson = Json { ignoreUnknownKeys = true }

/**
 * Runs a Retrofit call and turns anything thrown into an [AppError].
 *
 * The error body is *optional* on purpose: Spring Security answers 401 and 403 with
 * an empty body, so parsing must never be assumed to succeed.
 */
suspend fun <T> apiCall(block: suspend () -> T): ApiResult<T> = try {
    ApiResult.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    ApiResult.Failure(e.toAppError())
} catch (e: IOException) {
    ApiResult.Failure(AppError.Network("Нет связи с сервером"))
} catch (e: Exception) {
    ApiResult.Failure(AppError.Unknown(e.message ?: "Неизвестная ошибка"))
}

private fun HttpException.toAppError(): AppError = when (code()) {
    401 -> AppError.Unauthorized
    403 -> AppError.Forbidden
    else -> AppError.Http(code(), serverMessage() ?: defaultMessageFor(code()))
}

private fun HttpException.serverMessage(): String? = try {
    response()?.errorBody()?.string()
        ?.takeIf { it.isNotBlank() }
        ?.let { errorJson.decodeFromString<ApiErrorDto>(it).error }
        ?.takeIf { it.isNotBlank() }
} catch (_: Exception) {
    null
}

private fun defaultMessageFor(code: Int): String = when (code) {
    404 -> "Не найдено"
    409 -> "Уже занято"
    in 500..599 -> "Ошибка сервера"
    else -> "Запрос не выполнен ($code)"
}
