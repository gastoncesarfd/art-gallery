package com.gastoncesarfd.artgallery.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gastoncesarfd.artgallery.data.repository.AuthRepository
import com.gastoncesarfd.artgallery.data.repository.LoginResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LoginError { EmptyFields, InvalidCredentials, Network, Unknown }

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: LoginError? = null,
    val loggedIn: Boolean = false,
)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun onLoginClick() {
        val current = _state.value
        if (current.isLoading) return
        if (current.username.isBlank() || current.password.isBlank()) {
            _state.update { it.copy(error = LoginError.EmptyFields) }
            return
        }
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = repository.login(current.username.trim(), current.password)
            _state.update {
                when (result) {
                    LoginResult.Success -> it.copy(isLoading = false, loggedIn = true)
                    LoginResult.InvalidCredentials -> it.copy(isLoading = false, error = LoginError.InvalidCredentials)
                    LoginResult.NetworkError -> it.copy(isLoading = false, error = LoginError.Network)
                    LoginResult.UnknownError -> it.copy(isLoading = false, error = LoginError.Unknown)
                }
            }
        }
    }
}
