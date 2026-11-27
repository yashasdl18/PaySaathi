package com.paysaathi.app.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class HashedPassword(
    val hashBase64: String,
    val saltBase64: String,
)

/**
 * Salted PBKDF2-HMAC-SHA256 password hashing utility for local demo authentication.
 * Never logs credentials, salts, or derived hashes.
 */
object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)

        val derived = deriveKey(password, salt)
        return try {
            HashedPassword(
                hashBase64 = Base64.getEncoder().encodeToString(derived),
                saltBase64 = Base64.getEncoder().encodeToString(salt),
            )
        } finally {
            Arrays.fill(derived, 0.toByte())
            Arrays.fill(salt, 0.toByte())
        }
    }

    fun verifyPassword(
        password: String,
        expectedHashBase64: String,
        saltBase64: String,
    ): Boolean {
        if (password.isEmpty() || expectedHashBase64.isBlank() || saltBase64.isBlank()) {
            return false
        }

        val salt = try {
            Base64.getDecoder().decode(saltBase64)
        } catch (_: IllegalArgumentException) {
            return false
        }

        val expectedHash = try {
            Base64.getDecoder().decode(expectedHashBase64)
        } catch (_: IllegalArgumentException) {
            Arrays.fill(salt, 0.toByte())
            return false
        }

        val actualHash = deriveKey(password, salt)
        return try {
            MessageDigest.isEqual(expectedHash, actualHash)
        } finally {
            Arrays.fill(salt, 0.toByte())
            Arrays.fill(expectedHash, 0.toByte())
            Arrays.fill(actualHash, 0.toByte())
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val chars = password.toCharArray()
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            Arrays.fill(chars, '\u0000')
        }
    }
}
