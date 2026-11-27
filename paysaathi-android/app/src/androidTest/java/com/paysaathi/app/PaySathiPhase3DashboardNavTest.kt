package com.paysaathi.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.screens.PlaceholderFeature
import com.paysaathi.app.ui.theme.PaySaathiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase3DashboardNavTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testUser = UserAccount(
        id = 10L,
        fullName = "Ramesh Kumar",
        mobileNumber = "9876500111",
        email = "ramesh@example.com",
        isDemoAccount = false,
    )

    @Test
    fun homeDashboard_showsUserName_notifications_securityCenter_andAllShortcuts() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                )
            }
        }

        // Greeting shows user's real name & honest Safety Center status
        composeTestRule.onNodeWithText("Ramesh Kumar!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("PaySathi Safety Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safety Guides Available").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO MODE").assertIsDisplayed()

        // Notification icon opens dedicated NotificationsScreen and returns cleanly
        composeTestRule.onNodeWithContentDescription("Notifications").performClick()
        composeTestRule.onNodeWithText("Notifications").assertIsDisplayed()
        composeTestRule.waitUntil(timeoutMillis = 3_000) {
            composeTestRule.onAllNodesWithText("Security Tip").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Security Tip").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()

        // View Security Center button switches to Security tab
        composeTestRule.onNodeWithText("View Security Center").performClick()
        composeTestRule.onNodeWithText("Security Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("PaySathi Safety Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safety Guides Available").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO MODE").assertIsDisplayed()
        composeTestRule.onNodeWithText("Available Safety Guidance").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safe Payment Checklist").assertIsDisplayed()

        // Return to Home tab and test feature shortcuts
        composeTestRule.onNodeWithText("Home").performClick()

        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("AI Scam Detector"))
        composeTestRule.onNodeWithText("AI Scam Detector").performClick()
        composeTestRule.onNodeWithText(PlaceholderFeature.AI_SCAM_DETECTOR.description).assertIsDisplayed()
        composeTestRule.onNodeWithText("Coming Soon").assertIsDisplayed()
        composeTestRule.onNodeWithText("Go Back").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("Emergency Security Kit"))
        composeTestRule.onNodeWithText("Emergency Security Kit").performClick()
        composeTestRule.onNodeWithText(PlaceholderFeature.EMERGENCY_KIT.description).assertIsDisplayed()
        composeTestRule.onNodeWithText("Go Back").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("Send Money"))
        composeTestRule.onNodeWithText("Send Money").performClick()
        composeTestRule.onNodeWithText(PlaceholderFeature.SEND_MONEY.description).assertIsDisplayed()
        composeTestRule.onNodeWithText("Coming Soon").assertIsDisplayed()
        composeTestRule.onNodeWithText("Go Back").performScrollTo().performClick()

        // Quick action Pay Guard
        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("Pay Guard"))
        composeTestRule.onAllNodesWithText("Pay Guard")[0].performClick()
        composeTestRule.onNodeWithText(PlaceholderFeature.PAY_GUARD.description).assertIsDisplayed()
        composeTestRule.onNodeWithText("Coming Soon").assertIsDisplayed()
        composeTestRule.onNodeWithText("Go Back").performScrollTo().performClick()

        // History tab shows search, filters, and empty state
        composeTestRule.onNodeWithText("History").performClick()
        composeTestRule.onNodeWithText("Transaction History").assertIsDisplayed()
        composeTestRule.onNodeWithText("Search transactions or UPI IDs").performTextInput("test")
        composeTestRule.onNodeWithText("Simulated Success").performClick()
        composeTestRule.onNodeWithText("Your transactions will appear here.").assertIsDisplayed()

        // Profile tab shows persisted details and Settings opens real SettingsScreen
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Ramesh Kumar").assertIsDisplayed()
        composeTestRule.onNodeWithText("ramesh@example.com").assertIsDisplayed()
        composeTestRule.onNodeWithText("Settings").performClick()
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Theme Mode").assertIsDisplayed()
        composeTestRule.onNodeWithText("Logout").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("Ramesh Kumar").assertIsDisplayed()
    }
}
