package com.paysaathi.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE mobileNumber = :mobileNumber LIMIT 1")
    suspend fun getUserByMobile(mobileNumber: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUserById(userId: Long): Flow<UserEntity?>

    @Query(
        "UPDATE users SET fullName = :fullName, email = :email, updatedAtMillis = :updatedAtMillis WHERE id = :userId"
    )
    suspend fun updateProfile(
        userId: Long,
        fullName: String,
        email: String,
        updatedAtMillis: Long,
    ): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int
}
