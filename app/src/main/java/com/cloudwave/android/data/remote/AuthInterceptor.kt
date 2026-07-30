package com.cloudwave.android.data.remote

import com.cloudwave.android.data.local.TokenStore
import com.cloudwave.android.domain.SessionManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches the current JWT to every non-public request and reports rejections.
 *
 * Because the token is read per-call rather than snapshotted, a re-issued token
 * (which `PUT /api/account` hands out when the email changes) takes effect on the
 * very next request — including the Range requests ExoPlayer makes mid-track.
 */
class AuthInterceptor(
    private val tokenStore: TokenStore,
    private val sessionManager: SessionManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath

        // Covers and avatars are served unauthenticated and are also fetched by Coil;
        // the auth endpoints obviously precede having a token.
        val isPublic = path.startsWith("/api/covers/") ||
            path.startsWith("/api/avatars/") ||
            path.startsWith("/api/auth/")

        val token = if (isPublic) null else tokenStore.current

        val authed = if (token == null) {
            request
        } else {
            request.newBuilder().header("Authorization", "Bearer $token").build()
        }

        val response = chain.proceed(authed)

        // 401 only. A 403 means "signed in but not allowed" and must not sign the
        // user out — the web client conflates the two and that is a bug.
        if (response.code == 401 && !isPublic) {
            sessionManager.onUnauthorized()
        }
        return response
    }
}
