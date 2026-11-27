package com.paysaathi.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.paysaathi.app.data.security.AndroidKeystoreSessionCipher
import com.paysaathi.app.data.security.SessionCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "paysathi_session_prefs",
)

interface SessionStorage {
    val sessionUserIdFlow: Flow<Long?>
    suspend fun getSessionUserId(): Long?
    suspend fun saveSessionUserId(userId: Long)
    suspend fun clearSession()
}

/**
 * Persists only the encrypted authenticated user ID in Jetpack DataStore.
 * Passwords, password hashes, and salts are never written to DataStore.
 */
class SessionDataStore(
    context: Context,
    private val sessionCipher: SessionCipher = AndroidKeystoreSessionCipher(),
) : SessionStorage {

    private val dataStore = context.applicationContext.sessionDataStore

    override val sessionUserIdFlow: Flow<Long?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val encrypted = prefs[KEY_ENCRYPTED_USER_ID] ?: return@map null
            val decrypted = sessionCipher.decrypt(encrypted)
            decrypted?.toLongOrNull()?.takeIf { it > 0L }
        }

    override suspend fun getSessionUserId(): Long? {
        val rawStored = dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .first()[KEY_ENCRYPTED_USER_ID]
            ?: return null

        val decryptedId = sessionCipher.decrypt(rawStored)?.toLongOrNull()?.takeIf { it > 0L }
        if (decryptedId == null) {
            clearSession()
        }
        return decryptedId
    }

    override suspend fun saveSessionUserId(userId: Long) {
        if (userId <= 0L) return
        val encrypted = sessionCipher.encrypt(userId.toString()) ?: return
        dataStore.edit { prefs ->
            prefs[KEY_ENCRYPTED_USER_ID] = encrypted
        }
    }

    override suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_ENCRYPTED_USER_ID)
        }
    }

    private companion object {
        val KEY_ENCRYPTED_USER_ID = stringPreferencesKey("encrypted_session_user_id")
    }
}
