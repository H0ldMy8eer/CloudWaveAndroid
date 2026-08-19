package com.cloudwave.android.data.repository

import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.local.TokenStore
import com.cloudwave.android.data.remote.CloudWaveApi
import com.cloudwave.android.data.remote.apiCall
import com.cloudwave.android.data.remote.dto.ChangePasswordRequest
import com.cloudwave.android.data.remote.dto.ProfileDto
import com.cloudwave.android.data.remote.dto.UpdateProfileRequest
import com.cloudwave.android.data.toDomain
import com.cloudwave.android.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * The signed-in user. Nothing else in the app knows who that is — the token alone
 * carries no name, so this is what the greeting, the avatar and the profile screen
 * all read from.
 */
class AccountRepository(
    private val api: CloudWaveApi,
    private val tokenStore: TokenStore,
    private val baseUrl: String,
) {
    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    suspend fun refresh(): ApiResult<UserProfile> = apiCall { api.profile() }.store()

    suspend fun update(username: String, email: String): ApiResult<UserProfile> =
        apiCall {
            api.updateProfile(
                UpdateProfileRequest(username = username.trim(), email = email.trim()),
            )
        }.store()

    suspend fun changePassword(current: String, new: String): ApiResult<Unit> =
        apiCall { api.changePassword(ChangePasswordRequest(current, new)) }

    suspend fun uploadAvatar(bytes: ByteArray, mimeType: String): ApiResult<UserProfile> {
        val part = MultipartBody.Part.createFormData(
            name = "file",
            filename = "avatar.${mimeType.substringAfterLast('/', "jpg")}",
            body = bytes.toRequestBody(mimeType.toMediaTypeOrNull()),
        )
        return apiCall { api.uploadAvatar(part) }.store()
    }

    fun clear() {
        _profile.value = null
    }

    /**
     * Changing the email re-issues the JWT. Missing that write is a delayed 401 on
     * the *next* request, long after the screen that caused it has closed.
     */
    private suspend fun ApiResult<ProfileDto>.store(): ApiResult<UserProfile> {
        if (this !is ApiResult.Success) return this as ApiResult.Failure
        data.token?.let { tokenStore.save(it) }
        val profile = data.toDomain(baseUrl)
        _profile.value = profile
        return ApiResult.Success(profile)
    }
}
