package com.paysaathi.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.paysaathi.app.domain.model.UserAccount

@Entity(
    tableName = "users",
    indices = [Index(value = ["mobileNumber"], unique = true)],
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val fullName: String,
    val mobileNumber: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val isDemoAccount: Boolean = false,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
)

fun UserEntity.toDomainModel(): UserAccount = UserAccount(
    id = id,
    fullName = fullName,
    mobileNumber = mobileNumber,
    email = email,
    isDemoAccount = isDemoAccount,
    createdAtMillis = createdAtMillis,
)
