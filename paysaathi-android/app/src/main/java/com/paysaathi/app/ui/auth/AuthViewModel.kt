package com.paysaathi.app.ui.auth

import androidx.lifecycle.ViewModel
import com.paysaathi.app.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DemoUserProfile(
    val fullName: String,
    val mobileNumber: String,
    val email: String,
)

data class AuthUiState(
    val currentUser: DemoUserProfile? = null,
    val registeredMobile: String = "9876543210",
    val registeredName: String = "User",
    val registeredEmail: String = "user@paysathi.demo",
    // Demo-only password stored strictly in memory for Phase 1 UI flow
    val registeredDemoPassphrase: String = "PaySathi1",
    val registrationSuccessBanner: String? = null,
    val loginError: String? = null,
    val registerError: String? = null,
)

class AuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun clearLoginError() {
        _uiState.update { it.copy(loginError = null) }
    }

    fun clearRegistrationSuccessBanner() {
        _uiState.update { it.copy(registrationSuccessBanner = null) }
    }

    fun loginDemo(mobileNumber: String, password: String): Boolean {
        val mobileErr = AuthValidator.validateMobileNumber(mobileNumber)
        if (mobileErr != null) {
            _uiState.update { it.copy(loginError = mobileErr) }
            return false
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(loginError = "Please enter your password.") }
            return false
        }

        val state = _uiState.value
        val trimmedMobile = mobileNumber.trim()
        val matchesRegistered =
            trimmedMobile == state.registeredMobile && password == state.registeredDemoPassphrase

        return if (matchesRegistered) {
            _uiState.update {
                it.copy(
                    currentUser = DemoUserProfile(
                        fullName = state.registeredName,
                        mobileNumber = state.registeredMobile,
                        email = state.registeredEmail,
                    ),
                    loginError = null,
                    registrationSuccessBanner = null,
                )
            }
            true
        } else {
            _uiState.update {
                it.copy(
                    loginError = "Invalid demo credentials. Use your registered details or demo account 9876543210 / PaySathi1."
                )
            }
            false
        }
    }

    fun registerDemo(
        fullName: String,
        mobileNumber: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): Boolean {
        val nameErr = AuthValidator.validateFullName(fullName)
        val mobileErr = AuthValidator.validateMobileNumber(mobileNumber)
        val emailErr = AuthValidator.validateEmail(email)
        val passErr = AuthValidator.validatePassword(password)
        val confirmErr = AuthValidator.validateConfirmPassword(password, confirmPassword)

        val firstError = nameErr ?: mobileErr ?: emailErr ?: passErr ?: confirmErr
        if (firstError != null) {
            _uiState.update { it.copy(registerError = firstError) }
            return false
        }

        _uiState.update {
            it.copy(
                registeredName = fullName.trim(),
                registeredMobile = mobileNumber.trim(),
                registeredEmail = email.trim(),
                registeredDemoPassphrase = password,
                registerError = null,
                loginError = null,
                registrationSuccessBanner = "Demo registration successful! Please login with your mobile number.",
            )
        }
        return true
    }

    fun updateProfileDemo(fullName: String, email: String): String? {
        val nameErr = AuthValidator.validateFullName(fullName)
        if (nameErr != null) return nameErr
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) return emailErr

        _uiState.update { state ->
            val updatedUser = state.currentUser?.copy(
                fullName = fullName.trim(),
                email = email.trim(),
            )
            state.copy(
                currentUser = updatedUser,
                registeredName = fullName.trim(),
                registeredEmail = email.trim(),
            )
        }
        return null
    }

    fun logoutDemo() {
        _uiState.update {
            it.copy(
                currentUser = null,
                loginError = null,
                registrationSuccessBanner = null,
            )
        }
    }
}
