package com.kiperku.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kiperku.app.data.repository.AuthRepository
import com.kiperku.app.utils.ErrorMapper
import com.kiperku.app.utils.UiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data object Success : AuthUiState
    data class Error(val message: UiText) : AuthUiState
}

class AuthViewModel : ViewModel() {

    private val repository = AuthRepository()

    private val _state = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String) {
        if (_state.value is AuthUiState.Loading) return
        _state.value = AuthUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                repository.login(email.trim(), password)
                AuthUiState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AuthUiState.Error(ErrorMapper.message(e))
            }
        }
    }

    fun register(email: String, password: String) {
        if (_state.value is AuthUiState.Loading) return
        _state.value = AuthUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                repository.register(email.trim(), password)
                AuthUiState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AuthUiState.Error(ErrorMapper.message(e))
            }
        }
    }
}
