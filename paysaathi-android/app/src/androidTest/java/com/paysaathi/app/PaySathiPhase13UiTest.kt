package com.paysaathi.app

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.paysaathi.app.data.export.AndroidExportHelper
import com.paysaathi.app.data.local.RealPaymentAttemptDao
import com.paysaathi.app.data.local.RealPaymentAttemptEntity
import com.paysaathi.app.data.local.SettingsStorage
import com.paysaathi.app.data.repository.RealPaymentRepository
import com.paysaathi.app.data.upi.UpiAppLaunchPreparation
import com.paysaathi.app.data.upi.UpiIntentLauncher
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.payment.RealPaymentIntentBuilder
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.qr.QrCodeGenerationResult
import com.paysaathi.app.domain.qr.QrCodeGenerator
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator
import com.paysaathi.app.domain.upi.PersonalUpiQrBuildResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuilder
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase13UiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testUser = UserAccount(
        id = 77L,
        fullName = "Asha Patil",
        mobileNumber = "9876543210",
        email = "asha@example.com",
        isDemoAccount = false,
    )

    @Test
    fun dashboard_payByUpiId_validationHighRiskGate_andRealUpiPreviewFlow() {
        val fakeSettings = UiFakeSettingsStorage()
        val fakeRealRepo = RealPaymentRepository(UiFakeRealAttemptDao())
        val fakeLauncher = object : UpiIntentLauncher {
            override fun resolveCompatibleAppCount(): Int = 1
            override fun prepareLaunch(request: RealPaymentRequest): UpiAppLaunchPreparation =
                UpiAppLaunchPreparation.Ready(
                    chooserIntent = Intent(),
                    uriString = RealPaymentIntentBuilder.buildUriString(request),
                    compatibleAppCount = 1,
                )
        }

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, cb -> cb(null) },
                    onLogout = {},
                    settingsStorage = fakeSettings,
                    realPaymentRepository = fakeRealRepo,
                    upiIntentLauncher = fakeLauncher,
                )
            }
        }

        // Dashboard shows Pay by UPI ID and Receive Money shortcuts
        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_pay_by_upi_id"))
        composeTestRule.onNodeWithTag("dashboard_pay_by_upi_id").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_receive_money").assertIsDisplayed()

        // Navigate to Pay by UPI ID
        composeTestRule.onNodeWithTag("dashboard_pay_by_upi_id").performClick()
        composeTestRule.onNodeWithText("Pay by UPI ID").assertIsDisplayed()
        composeTestRule.onNodeWithText(ManualUpiPaymentValidator.UNVERIFIED_RECIPIENT_DISCLAIMER)
            .assertIsDisplayed()

        // Invalid UPI URI scheme rejected cleanly
        composeTestRule.onNodeWithTag("manual_upi_id_input")
            .performTextInput("https://evil.com/fake@okaxis")
        composeTestRule.onNodeWithTag("manual_amount_input").performTextInput("150")
        composeTestRule.onNodeWithTag("manual_pay_real_upi_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText(
            "Enter only a UPI ID (for example, name@bank), not a link or URI scheme."
        ).assertIsDisplayed()

        // High-risk details trigger checkbox gate before enabling real UPI handoff
        composeTestRule.onNodeWithTag("manual_upi_id_input").performTextClearance()
        composeTestRule.onNodeWithTag("manual_upi_id_input").performTextInput("helpdesk.refund@upi")
        composeTestRule.onNodeWithTag("manual_recipient_name_input").performTextInput("Bank Support")
        composeTestRule.onNodeWithTag("manual_amount_input").performTextClearance()
        composeTestRule.onNodeWithTag("manual_amount_input").performTextInput("65000")
        composeTestRule.onNodeWithTag("manual_note_input").performTextInput("Urgent OTP KYC fee")

        composeTestRule.onNodeWithTag("manual_pay_real_upi_button").performScrollTo()
            .assertIsNotEnabled()
        composeTestRule.onNodeWithTag("manual_high_risk_checkbox").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("manual_pay_real_upi_button").performScrollTo()
            .assertIsEnabled()
            .performClick()

        // Lands inside existing Phase 11 Real UPI Preview screen
        composeTestRule.onNodeWithText("Authorization Required in Your UPI App").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue to UPI App").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profile_myUpiDetails_saveEditRemove_andReceiveMoneyQrGeneration() {
        val fakeSettings = UiFakeSettingsStorage()

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, cb -> cb(null) },
                    onLogout = {},
                    settingsStorage = fakeSettings,
                )
            }
        }

        // Open Receive Money before saving profile -> shows setup prompt
        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_receive_money"))
        composeTestRule.onNodeWithTag("dashboard_receive_money").performClick()
        composeTestRule.onNodeWithText("Set Up My UPI Details First").assertIsDisplayed()
        composeTestRule.onNodeWithTag("receive_setup_profile_button").performClick()

        // Profile tab -> My UPI Details
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasText("My UPI Details"))
        composeTestRule.onNodeWithText("My UPI Details").assertIsDisplayed()
        composeTestRule.onNodeWithText(PersonalUpiQrBuilder.PROFILE_OWNERSHIP_DISCLAIMER)
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_add_upi_button"))
        composeTestRule.onNodeWithTag("profile_add_upi_button").performClick()

        composeTestRule.onNodeWithTag("profile_upi_id_input").performTextInput("asha.patil@okaxis")
        composeTestRule.onNodeWithTag("profile_upi_save_button").performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasText("Personal UPI ID: asha.patil@okaxis"))
        composeTestRule.onNodeWithText("Personal UPI ID: asha.patil@okaxis").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_generate_receive_qr_button"))
        composeTestRule.onNodeWithTag("profile_generate_receive_qr_button").performClick()

        // Receive Money screen renders QR + controls + incoming payment disclaimer
        composeTestRule.onNodeWithText("Receive Money").assertIsDisplayed()
        composeTestRule.onNodeWithText("asha.patil@okaxis").assertIsDisplayed()
        composeTestRule.onNodeWithTag("receive_qr_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithText(PersonalUpiQrBuilder.INCOMING_VERIFICATION_DISCLAIMER)
            .performScrollTo()
            .assertIsDisplayed()

        // Optional requested amount shows fixed-amount warning
        composeTestRule.onNodeWithTag("receive_amount_input").performScrollTo().performTextInput("250")
        composeTestRule.onNodeWithText("FIXED REQUESTED AMOUNT: ₹250.00")
            .performScrollTo()
            .assertIsDisplayed()

        // Copy & Regenerate actions
        composeTestRule.onNodeWithTag("receive_copy_upi_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Copied asha.patil@okaxis to clipboard.").assertIsDisplayed()

        composeTestRule.onNodeWithTag("receive_regenerate_qr_button").performScrollTo().performClick()
        composeTestRule.onNodeWithText("QR code regenerated from your saved UPI details.")
            .assertIsDisplayed()

        // Navigate back to Profile -> Edit and Remove My UPI Details
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_edit_upi_button"))
        composeTestRule.onNodeWithTag("profile_edit_upi_button").performClick()
        composeTestRule.onNodeWithTag("profile_upi_id_input").performTextClearance()
        composeTestRule.onNodeWithTag("profile_upi_id_input").performTextInput("asha.new@ybl")
        composeTestRule.onNodeWithTag("profile_upi_save_button").performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasText("Personal UPI ID: asha.new@ybl"))
        composeTestRule.onNodeWithText("Personal UPI ID: asha.new@ybl").assertIsDisplayed()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_remove_upi_button"))
        composeTestRule.onNodeWithTag("profile_remove_upi_button").performClick()
        composeTestRule.onNodeWithText("Remove My UPI Details?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_confirm_remove_upi_button").performClick()

        composeTestRule.onNodeWithTag("profile_list")
            .performScrollToNode(hasTestTag("profile_add_upi_button"))
        composeTestRule.onNodeWithTag("profile_add_upi_button").assertIsDisplayed()
    }

    @Test
    fun receiveMoneyQr_pngCacheExport_writesValidImageFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val qrBuild = PersonalUpiQrBuilder.buildReceivePaymentUri(
            personalUpiId = "asha@okaxis",
            personalDisplayName = "Asha Patil",
            optionalAmountInput = "120",
        ) as PersonalUpiQrBuildResult.Valid
        val matrix = (QrCodeGenerator.generate(qrBuild.upiUriString) as QrCodeGenerationResult.Success).matrix
        val bitmap = AndroidExportHelper.renderQrMatrixToBitmap(matrix)
        val file = AndroidExportHelper.writeQrPngToCache(
            context = context,
            filename = AndroidExportHelper.buildSuggestedReceiveQrFilename(qrBuild.payeeUpiId),
            bitmap = bitmap,
        )
        bitmap.recycle()

        assertTrue(file.exists())
        assertTrue(file.length() > 200L)
        assertTrue(file.name.endsWith(".png"))
    }

    private class UiFakeSettingsStorage : SettingsStorage {
        private val state = MutableStateFlow(AppSettings())
        override val settingsFlow: Flow<AppSettings> = state.asStateFlow()
        override suspend fun getSettings(): AppSettings = state.first()
        override suspend fun setThemeMode(themeMode: ThemeMode) {
            state.value = state.value.copy(themeMode = themeMode)
        }
        override suspend fun setTextScaleMode(textScaleMode: TextScaleMode) {
            state.value = state.value.copy(textScaleMode = textScaleMode)
        }
        override suspend fun setPaymentNotificationsEnabled(enabled: Boolean) {
            state.value = state.value.copy(paymentNotificationsEnabled = enabled)
        }
        override suspend fun setHighRiskAlertsEnabled(enabled: Boolean) {
            state.value = state.value.copy(highRiskAlertsEnabled = enabled)
        }
        override suspend fun setSystemNotificationsEnabled(enabled: Boolean) {
            state.value = state.value.copy(systemNotificationsEnabled = enabled)
        }
        override suspend fun setShowSecurityPreCheckTips(enabled: Boolean) {
            state.value = state.value.copy(showSecurityPreCheckTips = enabled)
        }
        override suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
            state.value = state.value.copy(hapticFeedbackEnabled = enabled)
        }
        override suspend fun savePersonalUpiDetails(upiId: String, displayName: String) {
            state.value = state.value.copy(
                personalUpiId = upiId.trim(),
                personalDisplayName = displayName.trim(),
            )
        }
        override suspend fun clearPersonalUpiDetails() {
            state.value = state.value.copy(
                personalUpiId = "",
                personalDisplayName = "",
            )
        }
        override suspend fun resetToDefaults() {
            state.value = AppSettings()
        }
    }

    private class UiFakeRealAttemptDao : RealPaymentAttemptDao {
        private val attempts = MutableStateFlow<List<RealPaymentAttemptEntity>>(emptyList())
        override suspend fun insertAttempt(attempt: RealPaymentAttemptEntity) {
            attempts.value = listOf(attempt) + attempts.value
        }
        override suspend fun updateAttemptOutcome(
            attemptId: String,
            status: String,
            updatedAtMillis: Long,
            rawResponseSummary: String?,
            externalTxnRef: String?,
            allowedCurrentStatuses: List<String>,
        ): Int {
            var count = 0
            attempts.value = attempts.value.map { existing ->
                if (existing.id == attemptId && existing.status in allowedCurrentStatuses) {
                    count++
                    existing.copy(
                        status = status,
                        updatedAtMillis = updatedAtMillis,
                        rawResponseSummary = rawResponseSummary,
                        externalTxnRef = externalTxnRef,
                    )
                } else {
                    existing
                }
            }
            return count
        }
        override suspend fun recoverInterruptedAttempts(
            interruptedStatus: String,
            updatedAtMillis: Long,
            initialHandoffSummary: String,
            recoverySummary: String,
            expectedStatus: String,
            excludeAttemptId: String?,
        ): Int = 0
        override suspend fun updateUserReportedObservation(
            attemptId: String,
            checkedUpiApp: Boolean,
            checkedBankStatement: Boolean,
            userReportedStatus: String?,
            userReportedAtMillis: Long?,
        ): Int = 0
        override suspend fun getAttemptById(attemptId: String): RealPaymentAttemptEntity? =
            attempts.value.firstOrNull { it.id == attemptId }
        override fun observeAttemptById(attemptId: String): Flow<RealPaymentAttemptEntity?> =
            attempts.map { list -> list.firstOrNull { it.id == attemptId } }
        override fun observeAllAttempts(): Flow<List<RealPaymentAttemptEntity>> = attempts
        override suspend fun getAllAttemptsOnce(): List<RealPaymentAttemptEntity> = attempts.value
        override fun observeAttemptsByStatus(status: String): Flow<List<RealPaymentAttemptEntity>> =
            attempts.map { list -> list.filter { it.status == status } }
        override suspend fun deleteAllAttempts(): Int = 0
    }
}
