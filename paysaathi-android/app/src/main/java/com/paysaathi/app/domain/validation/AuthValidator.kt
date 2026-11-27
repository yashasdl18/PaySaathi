package com.paysaathi.app.domain.validation

object AuthValidator {

    private val MOBILE_REGEX = Regex("^[6-9]\\d{9}$")
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateFullName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Please enter your full name."
            trimmed.length < 2 -> "Name must be at least 2 characters."
            else -> null
        }
    }

    fun validateMobileNumber(mobile: String): String? {
        val digits = mobile.trim()
        return when {
            digits.isEmpty() -> "Please enter your mobile number."
            !digits.all { it.isDigit() } -> "Mobile number must contain digits only."
            digits.length != 10 -> "Mobile number must be exactly 10 digits."
            !MOBILE_REGEX.matches(digits) -> "Enter a valid 10-digit Indian mobile number."
            else -> null
        }
    }

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Please enter your email address."
            !EMAIL_REGEX.matches(trimmed) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.isEmpty() -> "Please enter a password."
            password.length < 6 -> "Password must be at least 6 characters."
            !password.any { it.isLetter() } || !password.any { it.isDigit() } ->
                "Password must include at least 1 letter and 1 number."
            else -> null
        }
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            confirmPassword != password -> "Passwords do not match."
            else -> null
        }
    }
}
