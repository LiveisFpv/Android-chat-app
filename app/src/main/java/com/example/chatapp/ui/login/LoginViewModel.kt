package com.example.chatapp.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.usecase.SignInUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false
)

sealed interface LoginEvent {
    data object Success : LoginEvent
    data class Error(val message: String) : LoginEvent
}

class LoginViewModel(
    private val signIn: SignInUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onLoginClicked(email: String, password: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val result = signIn(email, password)) {
                is Result.Success -> {
                    _state.update { it.copy(isLoading = false) }
                    _events.send(LoginEvent.Success)
                }
                is Result.Error -> {
                    val message = result.throwable.message ?: "Не удалось войти"
                    _state.update { it.copy(isLoading = false) }
                    _events.send(LoginEvent.Error(message))
                }
                else -> _state.update { it.copy(isLoading = false) }
            }
        }
    }
}
