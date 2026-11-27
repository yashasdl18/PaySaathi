package com.paysaathi.app

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.rule.GrantPermissionRule
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.ui.auth.AuthUiState
import com.paysaathi.app.ui.screens.LoginScreen
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.screens.RegistrationScreen
import com.paysaathi.app.ui.screens.WelcomeScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PaySathiPhase1UiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val cameraPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @Test
    fun welcomeScreen_displaysHeadlineAndTriggersActions() {
        var getStartedClicked = false
        var loginClicked = false

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                WelcomeScreen(
                    onGetStarted = { getStartedClicked = true },
                    onLogin = { loginClicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Your Money. Your Safety. Your Control.")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Get Started").performScrollTo().performClick()
        assertTrue(getStartedClicked)

        composeTestRule.onNodeWithText("Already have an account? Login").performScrollTo().performClick()
        assertTrue(loginClicked)
    }

    @Test
    fun loginScreen_emptySubmitShowsValidationErrors() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                LoginScreen(
                    authState = AuthUiState(),
                    onLoginSubmit = { _, _ -> },
                    onClearError = {},
                    onNavigateToRegister = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Login").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Please enter your mobile number.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Please enter your password.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun registrationScreen_emptySubmitShowsValidationErrors() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                RegistrationScreen(
                    onRegisterSubmit = { _, _, _, _, _ -> },
                    onNavigateToLogin = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Register").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Please enter your full name.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Please enter your mobile number.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Please enter your email address.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun mainHomeShell_displaysDashboardAndSwitchesBottomTabsAndConfirmsLogout() {
        var logoutConfirmed = false
        val demoUser = UserAccount(
            id = 1L,
            fullName = "User",
            mobileNumber = "9876543210",
            email = "demo.user@paysathi.local",
            isDemoAccount = true,
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = demoUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = { logoutConfirmed = true },
                )
            }
        }

        composeTestRule.onNodeWithText("User!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("PaySathi Safety Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safety Guides Available").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO MODE").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("Scan & Pay"))
        composeTestRule.onNodeWithText("Scan & Pay").performClick()
        composeTestRule.onNodeWithText("Scan UPI QR").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("User!", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithText("Security").performClick()
        composeTestRule.onNodeWithText("Security Center").assertIsDisplayed()

        composeTestRule.onNodeWithText("History").performClick()
        composeTestRule.onNodeWithText("Transaction History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your transactions will appear here.").assertIsDisplayed()

        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("+91 9876543210").assertIsDisplayed()
        composeTestRule.onNodeWithText("Logout").performClick()
        composeTestRule.onNodeWithText("Logout of PaySathi?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirm Logout").performClick()
        assertTrue(logoutConfirmed)
    }
}
