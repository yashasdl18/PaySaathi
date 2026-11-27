package com.paysaathi.app.data.repository

import com.paysaathi.app.data.local.UserDao
import com.paysaathi.app.data.local.toDomainModel
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.validation.AuthValidator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Handles reading and updating persisted profile fields in Room.
 */
class UserRepository(
    private val userDao: UserDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) {

    suspend fun getUserById(userId: Long): UserAccount? = withContext(ioDispatcher) {
        userDao.getUserById(userId)?.toDomainModel()
    }

    fun observeUser(userId: Long): Flow<UserAccount?> =
        userDao.observeUserById(userId).map { it?.toDomainModel() }

    suspend fun updateProfile(
        userId: Long,
        fullName: String,
        email: String,
    ): AuthResult<UserAccount> = withContext(ioDispatcher) {
        val nameErr = AuthValidator.validateFullName(fullName)
        if (nameErr != null) {
            return@withContext AuthResult.Error(nameErr)
        }
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) {
            return@withContext AuthResult.Error(emailErr)
        }

        val normalizedName = fullName.trim()
        val normalizedEmail = email.trim()

        return@withContext try {
            val updatedRows = userDao.updateProfile(
                userId = userId,
                fullName = normalizedName,
                email = normalizedEmail,
                updatedAtMillis = timeProvider(),
            )
            if (updatedRows <= 0) {
                return@withContext AuthResult.Error("Account record not found. Please login again.")
            }

            val updatedUser = userDao.getUserById(userId)?.toDomainModel()
                ?: return@withContext AuthResult.Error("Unable to reload updated profile.")

            AuthResult.Success(updatedUser)
        } catch (_: Exception) {
            AuthResult.Error("Failed to save profile changes. Please try again.")
        }
    }
}
