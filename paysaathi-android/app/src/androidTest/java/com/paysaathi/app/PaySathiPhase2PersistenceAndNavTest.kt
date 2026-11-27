package com.paysaathi.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paysaathi.app.data.local.PaySathiDatabase
import com.paysaathi.app.data.local.SessionStorage
import com.paysaathi.app.data.repository.AuthRepository
import com.paysaathi.app.data.repository.UserRepository
import com.paysaathi.app.domain.model.AuthResult
import com.paysaathi.app.ui.auth.AuthViewModel
import com.paysaathi.app.ui.navigation.PaySaathiNavHost
import com.paysaathi.app.ui.navigation.PaySaathiRoute
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase2PersistenceAndNavTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var database: PaySathiDatabase
    private lateinit var sessionStorage: TestSessionStorage
    private lateinit var authRepository: AuthRepository
    private lateinit var userRepository: UserRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, PaySathiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sessionStorage = TestSessionStorage()
        authRepository = AuthRepository(database.userDao(), sessionStorage, Dispatchers.IO)
        userRepository = UserRepository(database.userDao(), Dispatchers.IO)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun roomPersistence_registerLoginUpdateAndSessionRestore() = runBlocking {
        val regResult = authRepository.register(
            fullName = "Meera Nair",
            mobileNumber = "9820011223",
            email = "meera@example.com",
            password = "MeeraPass1",
            confirmPassword = "MeeraPass1",
        )
        assertTrue(regResult is AuthResult.Success)

        val duplicateResult = authRepository.register(
            fullName = "Meera Duplicate",
            mobileNumber = "9820011223",
            email = "dup@example.com",
            password = "MeeraPass1",
            confirmPassword = "MeeraPass1",
        )
        assertTrue(duplicateResult is AuthResult.Error)

        val loginResult = authRepository.login("9820011223", "MeeraPass1")
        assertTrue(loginResult is AuthResult.Success)
        assertNotNull(sessionStorage.getSessionUserId())

        val updateResult = userRepository.updateProfile(
            userId = (loginResult as AuthResult.Success).data.id,
            fullName = "Meera Menon",
            email = "meera.menon@example.com",
        )
        assertTrue(updateResult is AuthResult.Success)

        val restored = authRepository.restoreSession()
        assertNotNull(restored)
        assertEquals("Meera Menon", restored?.fullName)
        assertEquals("meera.menon@example.com", restored?.email)

        authRepository.logout()
        assertNull(authRepository.restoreSession())
    }

    @Test
    fun navigation_loginToDashboard_editProfile_andLogoutToWelcome() {
        val viewModel = AuthViewModel(authRepository, userRepository)
        lateinit var navController: NavHostController

        composeTestRule.setContent {
            val authState by viewModel.uiState.collectAsStateWithLifecycle()
            navController = rememberNavController()
            PaySaathiTheme(darkTheme = false) {
                PaySaathiNavHost(
                    navController = navController,
                    authState = authState,
                    onLoginSubmit = viewModel::login,
                    onRegisterSubmit = viewModel::register,
                    onClearLoginError = viewModel::clearLoginError,
                    onClearRegisterError = viewModel::clearRegisterError,
                    onClearProfileMessages = viewModel::clearProfileMessages,
                    onEditProfile = viewModel::updateProfile,
                    onLogout = viewModel::logout,
                )
            }
        }

        // Wait for Splash auto-navigation to Welcome
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            navController.currentDestination?.route == PaySaathiRoute.Welcome.route
        }

        // Navigate to Login
        composeTestRule.onNodeWithText("Already have an account? Login").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            navController.currentDestination?.route == PaySaathiRoute.Login.route
        }

        // Login with preloaded demo account
        composeTestRule.onNodeWithText("Mobile Number").performTextInput("9876543210")
        composeTestRule.onNodeWithText("Password").performTextInput("PaySathi1")
        composeTestRule.onNodeWithText("Login").performScrollTo().performClick()

        // Verify navigation after login lands on MainHome without Login on back stack
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            navController.currentDestination?.route == PaySaathiRoute.MainHome.route
        }
        composeTestRule.onNodeWithText("User!", substring = true).assertIsDisplayed()
        assertFalse(
            navController.currentBackStack.value.any { it.destination.route == PaySaathiRoute.Login.route }
        )

        // Open Profile tab and edit Full Name
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Edit Profile").performClick()
        composeTestRule.onNodeWithText("User").performTextClearance()
        composeTestRule.onNodeWithText("Full Name").performTextInput("Asha Verma")
        composeTestRule.onNodeWithText("Save").performClick()

        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            viewModel.uiState.value.currentUser?.fullName == "Asha Verma"
        }
        composeTestRule.onNodeWithText("Home").performClick()
        composeTestRule.onNodeWithText("Asha Verma!", substring = true).assertIsDisplayed()

        // Logout with confirmation dialog
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Logout").performClick()
        composeTestRule.onNodeWithText("Confirm Logout").performClick()

        // Verify navigation after logout returns to Welcome and MainHome is removed from back stack
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            navController.currentDestination?.route == PaySaathiRoute.Welcome.route
        }
        assertFalse(
            navController.currentBackStack.value.any { it.destination.route == PaySaathiRoute.MainHome.route }
        )
    }

    private class TestSessionStorage : SessionStorage {
        private val flow = MutableStateFlow<Long?>(null)
        override val sessionUserIdFlow: Flow<Long?> = flow.asStateFlow()
        override suspend fun getSessionUserId(): Long? = flow.value
        override suspend fun saveSessionUserId(userId: Long) {
            flow.value = userId
        }
        override suspend fun clearSession() {
            flow.value = null
        }
    }
}
