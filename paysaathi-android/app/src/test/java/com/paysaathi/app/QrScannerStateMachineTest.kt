package com.paysaathi.app

import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.scanner.QrScannerStateMachine
import com.paysaathi.app.ui.scanner.QrScannerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrScannerStateMachineTest {

    @Test
    fun validQr_thenScanAgain_resetsToScanningAndAcceptsSecondDifferentQr() {
        val scannedResults = mutableListOf<UpiPaymentDetails>()
        val stateMachine = QrScannerStateMachine(
            initialHasPermission = true,
            onValidUpiScanned = { scannedResults += it },
        )

        assertTrue(stateMachine.uiState is QrScannerUiState.Scanning)
        assertTrue(stateMachine.isAnalyzingEnabled)
        assertFalse(stateMachine.isScanLocked)

        // 1. Scan first valid UPI QR
        val firstState = stateMachine.onQrDetected(
            "upi://pay?pa=first.merchant@okaxis&pn=First%20Merchant&am=125.00&cu=INR"
        )
        assertTrue(firstState is QrScannerUiState.ValidUpiQr)
        assertFalse(stateMachine.isAnalyzingEnabled)
        assertTrue(stateMachine.isScanLocked)
        assertEquals(1, scannedResults.size)
        assertEquals("first.merchant@okaxis", scannedResults[0].payeeUpiId)
        assertEquals("125.00", scannedResults[0].amount)

        // Duplicate scan while locked/in ValidUpiQr must be ignored
        stateMachine.onQrDetected("upi://pay?pa=ignored@ybl&pn=Ignored&am=999")
        assertEquals(1, scannedResults.size)

        // 2. Tap Scan Again -> resets to Scanning and unlocks duplicate guard
        val resetState = stateMachine.resetForScanAgain(hasCameraPermission = true)
        assertTrue(resetState is QrScannerUiState.Scanning)
        assertTrue(stateMachine.isAnalyzingEnabled)
        assertFalse(stateMachine.isScanLocked)

        // 3. Scan a second, different valid UPI QR
        val secondState = stateMachine.onQrDetected(
            "upi://pay?pa=second.pharmacy@ybl&pn=Second%20Pharmacy&am=480.50&cu=INR"
        )
        assertTrue(secondState is QrScannerUiState.ValidUpiQr)
        assertEquals(2, scannedResults.size)
        assertEquals("second.pharmacy@ybl", scannedResults[1].payeeUpiId)
        assertEquals("Second Pharmacy", scannedResults[1].payeeName)
        assertEquals("480.50", scannedResults[1].amount)
    }

    @Test
    fun validQr_thenSystemBackOnResume_resetsScannerToScanning() {
        val scannedResults = mutableListOf<UpiPaymentDetails>()
        val stateMachine = QrScannerStateMachine(
            initialHasPermission = true,
            onValidUpiScanned = { scannedResults += it },
        )

        stateMachine.onQrDetected("upi://pay?pa=alpha@sbi&pn=Alpha%20Store&am=50")
        assertTrue(stateMachine.uiState is QrScannerUiState.ValidUpiQr)
        assertFalse(stateMachine.isAnalyzingEnabled)

        // Returning to scanner via system Back triggers ON_RESUME
        val resumedState = stateMachine.onResume(hasCameraPermission = true)
        assertTrue(resumedState is QrScannerUiState.Scanning)
        assertTrue(stateMachine.isAnalyzingEnabled)
        assertFalse(stateMachine.isScanLocked)

        // Scanner can immediately read another QR
        stateMachine.onQrDetected("upi://pay?pa=beta@icici&pn=Beta%20Cafe&am=75")
        assertEquals(2, scannedResults.size)
        assertEquals("beta@icici", scannedResults[1].payeeUpiId)
        assertEquals("75", scannedResults[1].amount)
    }

    @Test
    fun invalidQr_thenScanAgain_resetsToScanningAndAllowsValidScan() {
        val scannedResults = mutableListOf<UpiPaymentDetails>()
        val stateMachine = QrScannerStateMachine(
            initialHasPermission = true,
            onValidUpiScanned = { scannedResults += it },
        )

        val invalidState = stateMachine.onQrDetected("upi://pay?pn=NoUpiId")
        assertTrue(invalidState is QrScannerUiState.InvalidQr)
        assertFalse(stateMachine.isAnalyzingEnabled)
        assertTrue(stateMachine.isScanLocked)
        assertTrue(scannedResults.isEmpty())

        val resetState = stateMachine.resetForScanAgain(hasCameraPermission = true)
        assertTrue(resetState is QrScannerUiState.Scanning)
        assertTrue(stateMachine.isAnalyzingEnabled)
        assertFalse(stateMachine.isScanLocked)

        val validState = stateMachine.onQrDetected(
            "upi://pay?pa=kirana@okicici&pn=Kirana%20Shop&am=60"
        )
        assertTrue(validState is QrScannerUiState.ValidUpiQr)
        assertEquals(1, scannedResults.size)
        assertEquals("kirana@okicici", scannedResults[0].payeeUpiId)
    }
}
