package com.paysaathi.app

import android.Manifest
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.scanner.CameraPermissionRequiredView
import com.paysaathi.app.ui.scanner.QrScannerHost
import com.paysaathi.app.ui.scanner.ScannerStatusMessageView
import com.paysaathi.app.ui.scanner.UpiPaymentPreviewScreen
import com.paysaathi.app.ui.screens.MainHomeShell
import com.paysaathi.app.ui.screens.SecurityCenterScreen
import com.paysaathi.app.ui.theme.PaySaathiTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaySathiPhase4ScannerAndPreviewTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @get:Rule
    val cameraPermissionRule: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val testUser = UserAccount(
        id = 12L,
        fullName = "Meera Devi",
        mobileNumber = "9811122233",
        email = "meera@example.com",
        isDemoAccount = false,
    )

    @Test
    fun dashboard_scanAndPay_navigatesToScannerAndBack() {
        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                MainHomeShell(
                    user = testUser,
                    onEditProfile = { _, _, onResult -> onResult(null) },
                    onLogout = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasText("Scan & Pay"))
        composeTestRule.onNodeWithText("Scan & Pay").performClick()

        composeTestRule.onNodeWithText("Scan UPI QR").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").performClick()

        composeTestRule.onNodeWithText("Meera Devi!", substring = true).assertIsDisplayed()
    }

    @Test
    fun scanValidQr_scanAgainAndSystemBack_resumesScannerAndShowsNewQrDetails() {
        val qrPayloads = MutableSharedFlow<String>(extraBufferCapacity = 4)
        var backDispatcher: OnBackPressedDispatcher? = null

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                var scannedDetails by remember { mutableStateOf<UpiPaymentDetails?>(null) }
                var resetTrigger by remember { mutableIntStateOf(0) }
                var previousRoute by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(currentRoute) {
                    if (currentRoute == "scanner") {
                        scannedDetails = null
                        if (previousRoute == "preview") {
                            resetTrigger += 1
                        }
                    }
                    previousRoute = currentRoute
                }

                fun returnToScanner() {
                    resetTrigger += 1
                    navController.popBackStack("scanner", inclusive = false)
                }

                NavHost(navController = navController, startDestination = "scanner") {
                    composable("scanner") {
                        QrScannerHost(
                            onValidUpiScanned = { details ->
                                scannedDetails = details
                                navController.navigate("preview") { launchSingleTop = true }
                            },
                            onBack = {},
                            resetTrigger = resetTrigger,
                            enableCameraPreview = false,
                            injectedQrPayloads = qrPayloads,
                        )
                    }
                    composable("preview") {
                        BackHandler { returnToScanner() }
                        val details = scannedDetails
                        if (details == null) {
                            LaunchedEffect(Unit) { returnToScanner() }
                        } else {
                            UpiPaymentPreviewScreen(
                                details = details,
                                onScanAgain = ::returnToScanner,
                                onBackToHome = {},
                                onBack = ::returnToScanner,
                            )
                        }
                    }
                }
            }
        }

        // 1. Valid QR #1 -> Preview #1
        composeTestRule.onNodeWithText("Place the QR code inside the frame").assertIsDisplayed()
        composeTestRule.runOnIdle {
            qrPayloads.tryEmit("upi://pay?pa=first.shop@okaxis&pn=First%20Grocery&am=150.00&cu=INR")
        }
        composeTestRule.onNodeWithText("UPI Payment Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("First Grocery").assertIsDisplayed()
        composeTestRule.onNodeWithText("first.shop@okaxis").assertIsDisplayed()
        composeTestRule.onNodeWithText("INR 150.00").assertIsDisplayed()

        // 2. Tap Scan Again -> Scanner resumes cleanly
        composeTestRule.onNodeWithText("Scan Again").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Scan UPI QR").assertIsDisplayed()
        composeTestRule.onNodeWithText("Place the QR code inside the frame").assertIsDisplayed()

        // 3. Scan different Valid QR #2 -> Preview #2 displays QR #2 data, not stale QR #1 data
        composeTestRule.runOnIdle {
            qrPayloads.tryEmit("upi://pay?pa=second.medical@ybl&pn=Second%20Medical&am=320.50&cu=INR")
        }
        composeTestRule.onNodeWithText("UPI Payment Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Second Medical").assertIsDisplayed()
        composeTestRule.onNodeWithText("second.medical@ybl").assertIsDisplayed()
        composeTestRule.onNodeWithText("INR 320.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("First Grocery").assertDoesNotExist()

        // 4. System Back navigation returns to Scanner without freezing it
        composeTestRule.runOnUiThread {
            backDispatcher?.onBackPressed()
        }
        composeTestRule.onNodeWithText("Place the QR code inside the frame").assertIsDisplayed()

        // 5. Scan Valid QR #3 immediately after system Back -> Preview #3
        composeTestRule.runOnIdle {
            qrPayloads.tryEmit("upi://pay?pa=third.books@sbi&pn=Third%20Books&am=95.00&cu=INR")
        }
        composeTestRule.onNodeWithText("UPI Payment Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Third Books").assertIsDisplayed()
        composeTestRule.onNodeWithText("third.books@sbi").assertIsDisplayed()
        composeTestRule.onNodeWithText("INR 95.00").assertIsDisplayed()
    }

    @Test
    fun invalidQr_scanAgain_resetsScannerAndAllowsValidQrScan() {
        val qrPayloads = MutableSharedFlow<String>(extraBufferCapacity = 4)
        var capturedPayeeId: String? = null

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                QrScannerHost(
                    onValidUpiScanned = { capturedPayeeId = it.payeeUpiId },
                    onBack = {},
                    enableCameraPreview = false,
                    injectedQrPayloads = qrPayloads,
                )
            }
        }

        composeTestRule.onNodeWithText("Place the QR code inside the frame").assertIsDisplayed()
        composeTestRule.runOnIdle {
            qrPayloads.tryEmit("upi://pay?pn=MissingUpiId")
        }

        composeTestRule.onNodeWithText("Invalid UPI QR Code").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scan Again").performClick()
        composeTestRule.onNodeWithText("Invalid UPI QR Code").assertDoesNotExist()
        composeTestRule.onNodeWithText("Place the QR code inside the frame").assertIsDisplayed()

        composeTestRule.runOnIdle {
            qrPayloads.tryEmit("upi://pay?pa=fresh@okaxis&pn=Fresh%20Store&am=40")
        }
        composeTestRule.runOnIdle {
            assertTrue(capturedPayeeId == "fresh@okaxis")
        }
    }

    @Test
    fun permissionRequiredView_showsRetryAndOpenSettingsStates() {
        var retryClicked = false
        var settingsClicked = false
        var backClicked = false

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                CameraPermissionRequiredView(
                    permanentlyDenied = false,
                    onRequestPermission = { retryClicked = true },
                    onOpenSettings = { settingsClicked = true },
                    onBack = { backClicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Camera Access Required").assertIsDisplayed()
        composeTestRule.onNodeWithText("Allow Camera").performClick()
        assertTrue(retryClicked)

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                CameraPermissionRequiredView(
                    permanentlyDenied = true,
                    onRequestPermission = {},
                    onOpenSettings = { settingsClicked = true },
                    onBack = { backClicked = true },
                )
            }
        }

        composeTestRule.onNodeWithText("Open App Settings").performClick()
        assertTrue(settingsClicked)

        composeTestRule.onNodeWithText("Back to Home").performClick()
        assertTrue(backClicked)
    }

    @Test
    fun invalidAndUnsupportedQrView_displaysSafeMessageAndScanAgain() {
        var scanAgainClicked = false

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                ScannerStatusMessageView(
                    title = "Unsupported QR Code",
                    message = "Website links are not supported here. For your safety, PaySathi does not open links from QR codes.",
                    isWarning = true,
                    onScanAgain = { scanAgainClicked = true },
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Unsupported QR Code").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Website links are not supported here.",
            substring = true,
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Scan Again").performClick()
        assertTrue(scanAgainClicked)
    }

    @Test
    fun upiPaymentPreviewScreen_withAmount_displaysDetailsWarningDisabledButtonAndActions() {
        var scanAgainClicked = false
        var backToHomeClicked = false

        val details = UpiPaymentDetails(
            payeeUpiId = "shantimed@okaxis",
            payeeName = "Shanti Medical Store",
            amount = "450.00",
            currency = "INR",
            transactionNote = "Medicines",
            merchantCode = "5912",
            transactionRef = "REF9988",
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                UpiPaymentPreviewScreen(
                    details = details,
                    onScanAgain = { scanAgainClicked = true },
                    onBackToHome = { backToHomeClicked = true },
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("UPI Payment Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Verify the recipient's UPI ID and name independently before making any payment. Scanning a QR code does not guarantee that the recipient is trustworthy."
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("Shanti Medical Store").assertIsDisplayed()
        composeTestRule.onNodeWithText("shantimed@okaxis").assertIsDisplayed()
        composeTestRule.onNodeWithText("INR 450.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Medicines").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("Payment functionality coming in a future phase")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsNotEnabled()

        composeTestRule.onNodeWithText("Scan Again").performScrollTo().performClick()
        assertTrue(scanAgainClicked)

        composeTestRule.onNodeWithText("Back to Home").performScrollTo().performClick()
        assertTrue(backToHomeClicked)
    }

    @Test
    fun upiPaymentPreviewScreen_withoutAmount_displaysAmountNotSpecified() {
        val details = UpiPaymentDetails(
            payeeUpiId = "kirana@ybl",
            payeeName = "Kirana Corner",
            amount = null,
            currency = "INR",
            transactionNote = null,
            merchantCode = null,
            transactionRef = null,
        )

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                UpiPaymentPreviewScreen(
                    details = details,
                    onScanAgain = {},
                    onBackToHome = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Kirana Corner").assertIsDisplayed()
        composeTestRule.onNodeWithText("kirana@ybl").assertIsDisplayed()
        composeTestRule.onNodeWithText("Amount not specified").assertIsDisplayed()
    }

    @Test
    fun securityCenterScreen_distinguishesGuidanceManualChecksAndPlannedFeatures() {
        var qrLaunched = false

        composeTestRule.setContent {
            PaySaathiTheme(darkTheme = false) {
                SecurityCenterScreen(
                    onOpenQrScanner = { qrLaunched = true },
                    onOpenPlaceholderFeature = {},
                )
            }
        }

        composeTestRule.onNodeWithText("PaySathi Safety Center").assertIsDisplayed()
        composeTestRule.onNodeWithText("Safety Guides Available").assertIsDisplayed()
        composeTestRule.onNodeWithText("DEMO MODE").assertIsDisplayed()
        composeTestRule.onNodeWithText("Available Safety Guidance").assertIsDisplayed()

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Manual Safety Checks"))
        composeTestRule.onNodeWithText("Manual Safety Checks").assertIsDisplayed()
        composeTestRule.onNodeWithText("QR Scan & Safe UPI Preview").performClick()
        assertTrue(qrLaunched)

        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasText("Planned Features (Not Yet Implemented)"))
        composeTestRule.onNodeWithText("Planned Features (Not Yet Implemented)").assertIsDisplayed()
    }
}
