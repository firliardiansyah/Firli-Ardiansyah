package com.firli.modulku.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.firli.modulku.data.local.ModulKuDatabase
import com.firli.modulku.data.preferences.AppSessionSettings
import com.firli.modulku.data.preferences.SessionPreferences
import com.firli.modulku.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val session: AppSessionSettings) : SessionState
}

data class AuthFormState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionPrefs: SessionPreferences
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = authRepository.sessionFlow
        .map { settings ->
            if (settings.userId.isBlank()) SessionState.Unauthenticated
            else SessionState.Authenticated(settings)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = SessionState.Loading
        )

    val appThemeSettings: StateFlow<AppSessionSettings> = authRepository.sessionFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppSessionSettings()
        )

    private val _formState = MutableStateFlow(AuthFormState())
    val formState: StateFlow<AuthFormState> = _formState.asStateFlow()

    val isSupabaseConfigured: Boolean
        get() = authRepository.isSupabaseConfigured

    fun clearMessages() {
        _formState.value = _formState.value.copy(errorMessage = null, successMessage = null)
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _formState.value = AuthFormState(isLoading = true)
            val result = authRepository.login(email, password)
            _formState.value = result.fold(
                onSuccess = { AuthFormState(successMessage = it) },
                onFailure = { AuthFormState(errorMessage = it.localizedMessage ?: "Gagal masuk.") }
            )
        }
    }

    fun register(
        fullName: String,
        email: String,
        password: String,
        university: String,
        major: String,
        semester: Int
    ) {
        viewModelScope.launch {
            _formState.value = AuthFormState(isLoading = true)
            val result = authRepository.register(fullName, email, password, university, major, semester)
            _formState.value = result.fold(
                onSuccess = { AuthFormState(successMessage = it) },
                onFailure = { AuthFormState(errorMessage = it.localizedMessage ?: "Gagal mendaftar.") }
            )
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _formState.value = AuthFormState(isLoading = true)
            val result = authRepository.sendPasswordReset(email)
            _formState.value = result.fold(
                onSuccess = { AuthFormState(successMessage = it) },
                onFailure = { AuthFormState(errorMessage = it.localizedMessage ?: "Gagal reset password.") }
            )
        }
    }

    fun logout(accessToken: String) {
        viewModelScope.launch {
            authRepository.logout(accessToken)
            _formState.value = AuthFormState()
        }
    }

    fun setThemeMode(darkOverride: Boolean?) {
        viewModelScope.launch { sessionPrefs.setThemeMode(darkOverride) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = ModulKuDatabase.getInstance(app)
                val prefs = SessionPreferences(app)
                AuthViewModel(AuthRepository(app, db.modulKuDao(), prefs), prefs)
            }
        }
    }
}
