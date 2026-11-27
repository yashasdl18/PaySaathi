package com.paysaathi.app

import com.paysaathi.app.data.security.PasswordHasher
import com.paysaathi.app.domain.validation.AuthValidator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
    fun passwordHasher_usesUniqueRandomSaltAndConstantTimeVerify() {
        val hash1 = PasswordHasher.hashPassword("PaySathi1")
        val hash2 = PasswordHasher.hashPassword("PaySathi1")

        assertNotEquals("PaySathi1", hash1.hashBase64)
        assertNotEquals(hash1.saltBase64, hash2.saltBase64)
        assertNotEquals(hash1.hashBase64, hash2.hashBase64)

        assertTrue(PasswordHasher.verifyPassword("PaySathi1", hash1.hashBase64, hash1.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("WrongPass1", hash1.hashBase64, hash1.saltBase64))
        assertFalse(PasswordHasher.verifyPassword("PaySathi1", hash1.hashBase64, hash2.saltBase64))
    }
}
