package com.paysaathi.app.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.local.UserDao
import com.paysaathi.app.data.local.UserEntity
import com.paysaathi.app.data.local.toDomainModel
import com.paysaathi.app.data.security.PasswordHasher
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.validation.AuthValidator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Local Demo Authentication Repository backed by Room (user accounts + salted PBKDF2 hashes)
 * and DataStore (Keystore-protected active user ID).
 */
class AuthRepository(
    private val userDao: UserDao,
    private val sessionStorage: SessionStorage,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) {

    suspend fun ensureDemoAccountInitialized() = withContext(ioDispatcher) {
        try {
            val existingDemo = userDao.getUserByMobile(DEMO_MOBILE)
            if (existingDemo == null) {
                val hashed = PasswordHasher.hashPassword(DEMO_INITIAL_KEY)
                val now = timeProvider()
                userDao.insertUser(
                    UserEntity(
                        fullName = DEMO_NAME,
                        mobileNumber = DEMO_MOBILE,
                        email = DEMO_EMAIL,
                        passwordHash = hashed.hashBase64,
                        passwordSalt = hashed.saltBase64,
                        isDemoAccount = true,
                        createdAtMillis = now,
                        updatedAtMillis = now,
                    )
                )
            }
        } catch (_: SQLiteConstraintException) {
            // Concurrent initialization guard — demo user already exists
        }
    }

    suspend fun register(
        fullName: String,
        mobileNumber: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): AuthResult<UserAccount> = withContext(ioDispatcher) {
        val nameErr = AuthValidator.validateFullName(fullName)
        val mobileErr = AuthValidator.validateMobileNumber(mobileNumber)
        val emailErr = AuthValidator.validateEmail(email)
        val passErr = AuthValidator.validatePassword(password)
        val confirmErr = AuthValidator.validateConfirmPassword(password, confirmPassword)

        val validationError = nameErr ?: mobileErr ?: emailErr ?: passErr ?: confirmErr
        if (validationError != null) {
            return@withContext AuthResult.Error(validationError)
        }

        val normalizedName = fullName.trim()
        val normalizedMobile = mobileNumber.trim()
        val normalizedEmail = email.trim()

        return@withContext try {
            val existing = userDao.getUserByMobile(normalizedMobile)
            if (existing != null) {
                return@withContext AuthResult.Error(
                    "This mobile number is already registered. Please login instead."
                )
            }

            val hashed = PasswordHasher.hashPassword(password)
            val now = timeProvider()
            val entity = UserEntity(
                fullName = normalizedName,
                mobileNumber = normalizedMobile,
                email = normalizedEmail,
                passwordHash = hashed.hashBase64,
                passwordSalt = hashed.saltBase64,
                isDemoAccount = false,
                createdAtMillis = now,
                updatedAtMillis = now,
            )

            val insertedId = userDao.insertUser(entity)
            if (insertedId <= 0L) {
                return@withContext AuthResult.Error("Unable to create account. Please try again.")
            }

            AuthResult.Success(entity.copy(id = insertedId).toDomainModel())
        } catch (_: SQLiteConstraintException) {
            AuthResult.Error("This mobile number is already registered. Please login instead.")
        } catch (_: Exception) {
            AuthResult.Error("Registration failed due to a local storage error. Please try again.")
        }
    }

    suspend fun login(
        mobileNumber: String,
        password: String,
    ): AuthResult<UserAccount> = withContext(ioDispatcher) {
        val mobileErr = AuthValidator.validateMobileNumber(mobileNumber)
        if (mobileErr != null) {
            return@withContext AuthResult.Error(mobileErr)
        }
        if (password.isBlank()) {
            return@withContext AuthResult.Error("Please enter your password.")
        }

        val normalizedMobile = mobileNumber.trim()

        return@withContext try {
            ensureDemoAccountInitialized()
            val user = userDao.getUserByMobile(normalizedMobile)
                ?: return@withContext AuthResult.Error(
                    "No account found with this mobile number. Please register first."
                )

            val passwordValid = PasswordHasher.verifyPassword(
                password = password,
                expectedHashBase64 = user.passwordHash,
                saltBase64 = user.passwordSalt,
            )

            if (!passwordValid) {
                return@withContext AuthResult.Error("Incorrect password. Please check and try again.")
            }

            sessionStorage.saveSessionUserId(user.id)
            AuthResult.Success(user.toDomainModel())
        } catch (_: Exception) {
            AuthResult.Error("Unable to sign in right now. Please try again.")
        }
    }

    suspend fun restoreSession(): UserAccount? = withContext(ioDispatcher) {
        return@withContext try {
            ensureDemoAccountInitialized()
            val storedUserId = sessionStorage.getSessionUserId() ?: return@withContext null
            val user = userDao.getUserById(storedUserId)
            if (user == null) {
                sessionStorage.clearSession()
                null
            } else {
                user.toDomainModel()
            }
        } catch (_: Exception) {
            try {
                sessionStorage.clearSession()
            } catch (_: Exception) {
                // Safe ignore on recovery
            }
            null
        }
    }

    suspend fun logout() = withContext(ioDispatcher) {
        sessionStorage.clearSession()
    }

    companion object {
        const val DEMO_MOBILE = "9876543210"
        const val DEMO_NAME = "User"
        const val DEMO_EMAIL = "demo.user@paysathi.local"
        private const val DEMO_INITIAL_KEY = "PaySathi1"
    }
}
