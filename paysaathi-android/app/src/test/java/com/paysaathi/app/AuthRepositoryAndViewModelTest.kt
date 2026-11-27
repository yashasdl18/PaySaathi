package com.paysaathi.app

import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.local.UserDao
import com.paysaathi.app.data.local.UserEntity
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.UserRepository
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.ui.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeDao: InMemoryUserDao
    private lateinit var fakeSessionStorage: InMemorySessionStorage
    private lateinit var authRepository: AuthRepository
    private lateinit var userRepository: UserRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = InMemoryUserDao()
        fakeSessionStorage = InMemorySessionStorage()
        authRepository = AuthRepository(
            userDao = fakeDao,
            sessionStorage = fakeSessionStorage,
            ioDispatcher = testDispatcher,
        )
        userRepository = UserRepository(
            userDao = fakeDao,
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun successfulRegistration_storesHashedCredentialsNeverPlaintext() = runTest(testDispatcher) {
        val result = authRepository.register(
            fullName = "Ramesh Kumar",
            mobileNumber = "9123456789",
            email = "ramesh@example.com",
            password = "SafeUser9",
            confirmPassword = "SafeUser9",
        )

        assertTrue(result is AuthResult.Success)
        val user = (result as AuthResult.Success).data
        assertEquals("Ramesh Kumar", user.fullName)
        assertEquals("9123456789", user.mobileNumber)

        val storedEntity = fakeDao.getUserByMobile("9123456789")
        assertNotNull(storedEntity)
        assertNotEquals("SafeUser9", storedEntity!!.passwordHash)
        assertTrue(storedEntity.passwordSalt.isNotBlank())
    }

    @Test
    fun duplicateMobileNumberRegistration_isRejected() = runTest(testDispatcher) {
        val first = authRepository.register(
            "User One", "9888877777", "one@example.com", "SafePass1", "SafePass1"
        )
        assertTrue(first is AuthResult.Success)

        val duplicate = authRepository.register(
            "User Two", "9888877777", "two@example.com", "SafePass2", "SafePass2"
        )
        assertTrue(duplicate is AuthResult.Error)
        assertTrue((duplicate as AuthResult.Error).message.contains("already registered"))
    }

    @Test
    fun invalidInputsDuringRegistration_areRejectedBeforeDatabaseWrite() = runTest(testDispatcher) {
        assertTrue(
            authRepository.register("Ramesh", "12345", "a@b.com", "SafePass1", "SafePass1")
                is AuthResult.Error
        )
        assertTrue(
            authRepository.register("Ramesh", "9876543211", "bad-email", "SafePass1", "SafePass1")
                is AuthResult.Error
        )
        assertTrue(
            authRepository.register("Ramesh", "9876543211", "a@b.com", "weak", "weak")
                is AuthResult.Error
        )
        assertTrue(
            authRepository.register("Ramesh", "9876543211", "a@b.com", "SafePass1", "Different2")
                is AuthResult.Error
        )
        assertEquals(0, fakeDao.countUsers())
    }

    @Test
    fun login_validAndInvalidCases_andDemoAccountLogin() = runTest(testDispatcher) {
        // Demo account auto-initializes and logs in
        val demoLogin = authRepository.login("9876543210", "PaySathi1")
        assertTrue(demoLogin is AuthResult.Success)
        assertTrue((demoLogin as AuthResult.Success).data.isDemoAccount)

        // Unknown mobile rejected
        val unknown = authRepository.login("9999900000", "PaySathi1")
        assertTrue(unknown is AuthResult.Error)

        // Incorrect password rejected
        val wrongPass = authRepository.login("9876543210", "WrongPass9")
        assertTrue(wrongPass is AuthResult.Error)

        // Registered user login works
        authRepository.register("Lakshmi Devi", "9876501234", "lakshmi@example.com", "SafeUser9", "SafeUser9")
        val regLogin = authRepository.login("9876501234", "SafeUser9")
        assertTrue(regLogin is AuthResult.Success)
        assertEquals("Lakshmi Devi", (regLogin as AuthResult.Success).data.fullName)
    }

    @Test
    fun sessionRestorationAndLogoutAndDeletedUserCleanup() = runTest(testDispatcher) {
        authRepository.register("Suresh Rao", "9845012345", "suresh@example.com", "SafePass1", "SafePass1")
        authRepository.login("9845012345", "SafePass1")

        // Simulated app restart: new repository + new ViewModel reading same DAO & SessionStorage
        val restartedViewModel = AuthViewModel(
            AuthRepository(fakeDao, fakeSessionStorage, testDispatcher),
            UserRepository(fakeDao, testDispatcher),
        )
        advanceUntilIdle()

        assertFalse(restartedViewModel.uiState.value.isInitializingSession)
        assertEquals("Suresh Rao", restartedViewModel.uiState.value.currentUser?.fullName)

        // Logout clears session
        restartedViewModel.logout()
        advanceUntilIdle()
        assertNull(restartedViewModel.uiState.value.currentUser)
        assertNull(fakeSessionStorage.getSessionUserId())

        // Stale session pointing to deleted/missing user ID is cleared safely
        fakeSessionStorage.saveSessionUserId(99999L)
        val restoredInvalid = authRepository.restoreSession()
        assertNull(restoredInvalid)
        assertNull(fakeSessionStorage.getSessionUserId())
    }

    @Test
    fun profileUpdate_persistsAcrossRestart_andDemoReinitDoesNotOverwriteEdits() = runTest(testDispatcher) {
        val viewModel = AuthViewModel(authRepository, userRepository)
        advanceUntilIdle()

        var loginNavCalled = false
        viewModel.login("9876543210", "PaySathi1") { loginNavCalled = true }
        advanceUntilIdle()
        assertTrue(loginNavCalled)

        var editErr: String? = "unset"
        viewModel.updateProfile("Mohan Lal", "mohan.lal@example.com") { editErr = it }
        advanceUntilIdle()
        assertNull(editErr)
        assertEquals("Mohan Lal", viewModel.uiState.value.currentUser?.fullName)

        // Simulated restart should restore updated name & email without demo init overwriting them
        val restartedViewModel = AuthViewModel(
            AuthRepository(fakeDao, fakeSessionStorage, testDispatcher),
            UserRepository(fakeDao, testDispatcher),
        )
        advanceUntilIdle()
        assertEquals("Mohan Lal", restartedViewModel.uiState.value.currentUser?.fullName)
        assertEquals("mohan.lal@example.com", restartedViewModel.uiState.value.currentUser?.email)
        assertEquals("9876543210", restartedViewModel.uiState.value.currentUser?.mobileNumber)
    }

    private class InMemoryUserDao : UserDao {
        private val usersFlow = MutableStateFlow<List<UserEntity>>(emptyList())
        private var nextId = 1L

        override suspend fun insertUser(user: UserEntity): Long {
            if (usersFlow.value.any { it.mobileNumber == user.mobileNumber }) {
                throw android.database.sqlite.SQLiteConstraintException("UNIQUE constraint failed")
            }
            val assignedId = if (user.id == 0L) nextId++ else user.id
            val saved = user.copy(id = assignedId)
            usersFlow.value = usersFlow.value + saved
            return assignedId
        }

        override suspend fun getUserByMobile(mobileNumber: String): UserEntity? =
            usersFlow.value.firstOrNull { it.mobileNumber == mobileNumber }

        override suspend fun getUserById(userId: Long): UserEntity? =
            usersFlow.value.firstOrNull { it.id == userId }

        override fun observeUserById(userId: Long): Flow<UserEntity?> =
            usersFlow.map { list -> list.firstOrNull { it.id == userId } }

        override suspend fun updateProfile(
            userId: Long,
            fullName: String,
            email: String,
            updatedAtMillis: Long,
        ): Int {
            var count = 0
            usersFlow.value = usersFlow.value.map { user ->
                if (user.id == userId) {
                    count++
                    user.copy(fullName = fullName, email = email, updatedAtMillis = updatedAtMillis)
                } else {
                    user
                }
            }
            return count
        }

        override suspend fun countUsers(): Int = usersFlow.value.size
    }

    private class InMemorySessionStorage : SessionStorage {
        private val state = MutableStateFlow<Long?>(null)
        override val sessionUserIdFlow: Flow<Long?> = state.asStateFlow()

        override suspend fun getSessionUserId(): Long? = state.value

        override suspend fun saveSessionUserId(userId: Long) {
            state.value = userId
        }

        override suspend fun clearSession() {
            state.value = null
        }
    }
}
