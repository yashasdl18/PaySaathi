package com.paysaathi.app.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.local.SessionDataStore
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.UserRepository
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.domain.model.UserAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isInitializingSession: Boolean = true,
    val isLoading: Boolean = false,
    val currentUser: UserAccount? = null,
    val prefilledMobileAfterRegister: String = "",
    val registrationSuccessBanner: String? = null,
    val loginError: String? = null,
    val registerError: String? = null,
    val profileStatusMessage: String? = null,
    val profileError: String? = null,
) {
    val isAuthenticated: Boolean
        get() = currentUser != null
}

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        restoreSession()
    }

    fun restoreSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitializingSession = true) }
            val restoredUser = authRepository.restoreSession()
            _uiState.update {
                it.copy(
                    isInitializingSession = false,
                    currentUser = restoredUser,
                )
            }
        }
    }

    fun clearLoginError() {
        _uiState.update { it.copy(loginError = null) }
    }

    fun clearRegisterError() {
        _uiState.update { it.copy(registerError = null) }
    }

    fun clearProfileMessages() {
        _uiState.update { it.copy(profileStatusMessage = null, profileError = null) }
    }

    fun clearRegistrationSuccessBanner() {
        _uiState.update { it.copy(registrationSuccessBanner = null) }
    }

    fun login(
        mobileNumber: String,
        password: String,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loginError = null) }
            when (val result = authRepository.login(mobileNumber, password)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = result.data,
                            loginError = null,
                            registrationSuccessBanner = null,
                            prefilledMobileAfterRegister = "",
                            profileStatusMessage = null,
                            profileError = null,
                        )
                    }
                    onSuccess()
                }

                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loginError = result.message,
                        )
                    }
                }
            }
        }
    }

    fun register(
        fullName: String,
        mobileNumber: String,
        email: String,
        password: String,
        confirmPassword: String,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, registerError = null) }
            when (
                val result = authRepository.register(
                    fullName = fullName,
                    mobileNumber = mobileNumber,
                    email = email,
                    password = password,
                    confirmPassword = confirmPassword,
                )
            ) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            registerError = null,
                            loginError = null,
                            prefilledMobileAfterRegister = result.data.mobileNumber,
                            registrationSuccessBanner =
                                "Registration successful! Please login with your registered mobile number.",
                        )
                    }
                    onSuccess()
                }

                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            registerError = result.message,
                        )
                    }
                }
            }
        }
    }

    fun updateProfile(
        fullName: String,
        email: String,
        onResult: (errorMessage: String?) -> Unit = {},
    ) {
        val activeUser = _uiState.value.currentUser
        if (activeUser == null) {
            val err = "Session expired. Please login again."
            _uiState.update { it.copy(profileError = err) }
            onResult(err)
            return
        }
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    profileError = null,
                    profileStatusMessage = null,
                )
            }
            when (val result = userRepository.updateProfile(activeUser.id, fullName, email)) {
                is AuthResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUser = result.data,
                            profileStatusMessage = "Profile updated successfully.",
                            profileError = null,
                        )
                    }
                    onResult(null)
                }

                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            profileError = result.message,
                        )
                    }
                    onResult(result.message)
                }
            }
        }
    }

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.logout()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    currentUser = null,
                    loginError = null,
                    registerError = null,
                    registrationSuccessBanner = null,
                    prefilledMobileAfterRegister = "",
                    profileStatusMessage = null,
                    profileError = null,
                )
            }
            onComplete()
        }
    }

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val database = PaySathiDatabase.getInstance(appContext)
                    val userDao = database.userDao()
                    val sessionStorage = SessionDataStore(appContext)
                    val authRepository = AuthRepository(userDao, sessionStorage)
                    val userRepository = UserRepository(userDao)
                    return AuthViewModel(authRepository, userRepository) as T
                }
            }
        }
    }
}
