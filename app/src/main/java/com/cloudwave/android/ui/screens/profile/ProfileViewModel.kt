package com.cloudwave.android.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.local.SettingsStore
import com.cloudwave.android.data.repository.AccountRepository
import com.cloudwave.android.data.repository.AuthRepository
import com.cloudwave.android.domain.model.UserProfile
import com.cloudwave.android.ui.theme.Accent
import com.cloudwave.android.ui.theme.AppearanceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Minimum the backend accepts; checked here so a typo doesn't cost a round trip. */
const val MIN_PASSWORD_LENGTH = 6

data class ProfileUiState(
    val profile: UserProfile? = null,
    val appearance: AppearanceMode = AppearanceMode.Default,
    val accent: Accent = Accent.Default,
    val isGuest: Boolean = false,
    val cacheBytes: Long = 0L,
    val busy: Boolean = false,
)

class ProfileViewModel(
    private val accountRepository: AccountRepository,
    private val authRepository: AuthRepository,
    private val settingsStore: SettingsStore,
    private val readCacheBytes: suspend () -> Long,
    private val clearCaches: suspend () -> Unit,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    /** One-shot user-facing outcomes; the screen shows them as a snackbar. */
    private val _messages = MutableStateFlow<String?>(null)
    val messages: StateFlow<String?> = _messages.asStateFlow()

    init {
        viewModelScope.launch {
            accountRepository.profile.collect { profile ->
                _state.value = _state.value.copy(profile = profile)
            }
        }
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                _state.value = _state.value.copy(
                    appearance = settings.appearance,
                    accent = settings.accent,
                    isGuest = settings.isGuest,
                )
            }
        }
        viewModelScope.launch { accountRepository.refresh() }
        refreshCacheSize()
    }

    fun consumeMessage() {
        _messages.value = null
    }

    fun setAppearance(mode: AppearanceMode) {
        viewModelScope.launch { settingsStore.setAppearance(mode) }
    }

    fun setAccent(accent: Accent) {
        viewModelScope.launch { settingsStore.setAccent(accent) }
    }

    fun updateProfile(username: String, email: String, onDone: () -> Unit) =
        run(onDone, "Профиль обновлён") { accountRepository.update(username, email) }

    fun changePassword(current: String, new: String, onDone: () -> Unit) =
        run(onDone, "Пароль изменён") { accountRepository.changePassword(current, new) }

    fun uploadAvatar(bytes: ByteArray, mimeType: String) =
        run({}, "Аватар обновлён") { accountRepository.uploadAvatar(bytes, mimeType) }

    fun signOut() {
        viewModelScope.launch { authRepository.signOut() }
    }

    fun clearCache() {
        viewModelScope.launch {
            clearCaches()
            refreshCacheSize()
            _messages.value = "Кэш очищен"
        }
    }

    private fun refreshCacheSize() {
        viewModelScope.launch {
            _state.value = _state.value.copy(cacheBytes = readCacheBytes())
        }
    }

    /**
     * Every account mutation is the same shape: block the form, call, report. The
     * dialog only closes on success, so a rejected password stays on screen with
     * what the user typed.
     */
    private fun run(
        onSuccess: () -> Unit,
        successMessage: String,
        block: suspend () -> ApiResult<*>,
    ) {
        if (_state.value.busy) return
        _state.value = _state.value.copy(busy = true)
        viewModelScope.launch {
            val result = block()
            _state.value = _state.value.copy(busy = false)
            when (result) {
                is ApiResult.Success -> {
                    _messages.value = successMessage
                    onSuccess()
                }

                is ApiResult.Failure -> _messages.value = result.error.message
            }
        }
    }
}
