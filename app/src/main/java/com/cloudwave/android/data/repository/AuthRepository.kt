package com.cloudwave.android.data.repository

import com.cloudwave.android.GuestCredentials
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.local.TokenStore
import com.cloudwave.android.data.remote.CloudWaveApi
import com.cloudwave.android.data.remote.apiCall
import com.cloudwave.android.data.remote.dto.LoginRequest
import com.cloudwave.android.data.remote.dto.RegisterRequest
import com.cloudwave.android.data.toDomain
import com.cloudwave.android.domain.SessionManager
import com.cloudwave.android.domain.model.UserProfile

class AuthRepository(
    private val api: CloudWaveApi,
    private val tokenStore: TokenStore,
    private val sessionManager: SessionManager,
    private val baseUrl: String,
    private val guestCredentials: GuestCredentials?,
) {
    /** Null when no guest account is configured — the button is then never shown. */
    val guestAvailable: Boolean get() = guestCredentials != null

    suspend fun login(email: String, password: String): ApiResult<UserProfile> =
        apiCall { api.login(LoginRequest(email.trim(), password)) }
            .also { if (it is ApiResult.Success) tokenStore.save(it.data.token) }
            .let { result ->
                when (result) {
                    is ApiResult.Success -> ApiResult.Success(result.data.toDomain(baseUrl))
                    is ApiResult.Failure -> result
                }
            }

    /**
     * Temporary shortcut: signs in with a normal pre-registered account whose
     * credentials are baked into BuildConfig. See secrets.properties.example.
     */
    suspend fun loginAsGuest(): ApiResult<UserProfile> {
        val creds = guestCredentials
            ?: return ApiResult.Failure(
                com.cloudwave.android.core.AppError.Unknown("Гостевой вход не настроен"),
            )
        return login(creds.email, creds.password)
    }

    suspend fun register(
        username: String,
        email: String,
        password: String,
    ): ApiResult<UserProfile> =
        apiCall { api.register(RegisterRequest(username.trim(), email.trim(), password)) }
            .also { if (it is ApiResult.Success) tokenStore.save(it.data.token) }
            .let { result ->
                when (result) {
                    is ApiResult.Success -> ApiResult.Success(result.data.toDomain(baseUrl))
                    is ApiResult.Failure -> result
                }
            }

    suspend fun signOut() {
        tokenStore.clear()
        sessionManager.onSignedOut()
    }

    suspend fun clearSession() {
        tokenStore.clear()
    }
}
