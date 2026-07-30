package com.cloudwave.android.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val username: String = "",
    val mode: Mode = Mode.SignIn,
    val busy: Boolean = false,
    val error: String? = null,
    val guestAvailable: Boolean = false,
) {
    enum class Mode { SignIn, Register }

    val canSubmit: Boolean
        get() = !busy && email.isNotBlank() && password.isNotBlank() &&
            (mode == Mode.SignIn || username.isNotBlank())
}

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val onAuthenticated: () -> Unit,
) : ViewModel() {

    private val _state = MutableStateFlow(
        LoginUiState(guestAvailable = authRepository.guestAvailable),
    )
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }
    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }

    fun toggleMode() = _state.update {
        it.copy(
            mode = if (it.mode == LoginUiState.Mode.SignIn) {
                LoginUiState.Mode.Register
            } else {
                LoginUiState.Mode.SignIn
            },
            error = null,
        )
    }

    fun submit() {
        val snapshot = _state.value
        if (!snapshot.canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val result = if (snapshot.mode == LoginUiState.Mode.SignIn) {
                authRepository.login(snapshot.email, snapshot.password)
            } else {
                authRepository.register(snapshot.username, snapshot.email, snapshot.password)
            }
            handle(result)
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            handle(authRepository.loginAsGuest())
        }
    }

    private fun handle(result: ApiResult<*>) {
        when (result) {
            is ApiResult.Success -> {
                _state.update { it.copy(busy = false) }
                onAuthenticated()
            }

            is ApiResult.Failure -> _state.update {
                // The server answers a bad login with a bodyless 401, so spell the
                // message out here rather than hoping for one from the wire.
                val message = when (result.error) {
                    is com.cloudwave.android.core.AppError.Unauthorized ->
                        "Неверный email или пароль"

                    else -> result.error.message
                }
                it.copy(busy = false, error = message)
            }
        }
    }
}
