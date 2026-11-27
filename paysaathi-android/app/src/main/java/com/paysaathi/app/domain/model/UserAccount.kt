package com.paysaathi.app.domain.model

/**
 * Clean domain representation of an authenticated PaySathi user.
 * Password hashes and salts are intentionally excluded from this model.
 */
data class UserAccount(
    val id: Long,
    val fullName: String,
    val mobileNumber: String,
    val email: String,
    val isDemoAccount: Boolean = false,
    val createdAtMillis: Long = 0L,
)

sealed interface AuthResult<out T> {
    data class Success<T>(val data: T) : AuthResult<T>
    data class Error(val message: String) : AuthResult<Nothing>
}
