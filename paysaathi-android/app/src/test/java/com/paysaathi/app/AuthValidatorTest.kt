package com.paysaathi.app

import com.paysaathi.app.domain.validation.AuthValidator
import com.paysaathi.app.ui.auth.AuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun validateFullName_rejectsBlankAndSingleChar() {
        assertNotNull(AuthValidator.validateFullName(""))
        assertNotNull(AuthValidator.validateFullName("   "))
        assertNotNull(AuthValidator.validateFullName("A"))
        assertNull(AuthValidator.validateFullName("Ramesh Kumar"))
    }

    @Test
    fun validateMobileNumber_acceptsValidIndianNumberOnly() {
        assertNotNull(AuthValidator.validateMobileNumber(""))
        assertNotNull(AuthValidator.validateMobileNumber("12345"))
        assertNotNull(AuthValidator.validateMobileNumber("1234567890"))
        assertNotNull(AuthValidator.validateMobileNumber("98765abc10"))
        assertNull(AuthValidator.validateMobileNumber("9876543210"))
        assertNull(AuthValidator.validateMobileNumber("6000000001"))
    }

    @Test
    fun validateEmail_validatesFormat() {
        assertNotNull(AuthValidator.validateEmail(""))
        assertNotNull(AuthValidator.validateEmail("not-an-email"))
        assertNotNull(AuthValidator.validateEmail("user@domain"))
        assertNull(AuthValidator.validateEmail("ramesh.kumar@example.com"))
    }

    @Test
    fun validatePassword_requiresLengthLetterAndDigit() {
        assertNotNull(AuthValidator.validatePassword(""))
        assertNotNull(AuthValidator.validatePassword("abc1"))
        assertNotNull(AuthValidator.validatePassword("abcdef"))
        assertNotNull(AuthValidator.validatePassword("123456"))
        assertNull(AuthValidator.validatePassword("PaySathi1"))
    }

    @Test
    fun validateConfirmPassword_mustMatchPassword() {
        assertNotNull(AuthValidator.validateConfirmPassword("PaySathi1", ""))
        assertNotNull(AuthValidator.validateConfirmPassword("PaySathi1", "PaySathi2"))
        assertNull(AuthValidator.validateConfirmPassword("PaySathi1", "PaySathi1"))
    }

    @Test
    fun authViewModel_demoRegisterLoginEditLogoutLifecycle() {
        val viewModel = AuthViewModel()

        // Default demo account login works
        assertTrue(viewModel.loginDemo("9876543210", "PaySathi1"))
        assertEquals("User", viewModel.uiState.value.currentUser?.fullName)

        // Logout clears active user
        viewModel.logoutDemo()
        assertNull(viewModel.uiState.value.currentUser)

        // Invalid password fails
        assertFalse(viewModel.loginDemo("9876543210", "Wrong123"))
        assertNotNull(viewModel.uiState.value.loginError)

        // Register a new demo user
        val registered = viewModel.registerDemo(
            fullName = "Lakshmi Devi",
            mobileNumber = "9123456789",
            email = "lakshmi@example.com",
            password = "SafeUser9",
            confirmPassword = "SafeUser9",
        )
        assertTrue(registered)
        assertNotNull(viewModel.uiState.value.registrationSuccessBanner)

        // Login with newly registered demo user
        assertTrue(viewModel.loginDemo("9123456789", "SafeUser9"))
        assertEquals("Lakshmi Devi", viewModel.uiState.value.currentUser?.fullName)

        // Update profile
        val editError = viewModel.updateProfileDemo("Lakshmi Sharma", "lakshmi.s@example.com")
        assertNull(editError)
        assertEquals("Lakshmi Sharma", viewModel.uiState.value.currentUser?.fullName)
    }
}
