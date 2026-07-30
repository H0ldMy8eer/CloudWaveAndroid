package com.cloudwave.android.core

/** Everything that can go wrong talking to the CloudWave backend. */
sealed class AppError(open val message: String) {

    /** No connectivity, DNS failure, timeout — the request never reached the server. */
    data class Network(override val message: String) : AppError(message)

    /** The token is missing, expired or rejected. Clears the session. */
    data object Unauthorized : AppError("Сессия истекла — войдите заново")

    /**
     * Authenticated but not allowed. Deliberately distinct from [Unauthorized]:
     * the web client logs out on 403, which is a bug we are not reproducing.
     */
    data object Forbidden : AppError("Недостаточно прав")

    data class Http(val code: Int, override val message: String) : AppError(message)

    data class Unknown(override val message: String) : AppError(message)
}

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Failure(val error: AppError) : ApiResult<Nothing>()
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Failure -> this
}

fun <T> ApiResult<T>.getOrNull(): T? = (this as? ApiResult.Success)?.data
