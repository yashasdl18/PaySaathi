package com.paysaathi.app.ui.scanner

import com.paysaathi.app.domain.upi.UpiParseResult
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.domain.upi.UpiQrParser
import java.util.concurrent.atomic.AtomicBoolean

sealed interface QrScannerUiState {
    data class PermissionRequired(val permanentlyDenied: Boolean) : QrScannerUiState
    data object Scanning : QrScannerUiState
    data object QrDetected : QrScannerUiState
    data class ValidUpiQr(val details: UpiPaymentDetails) : QrScannerUiState
    data class InvalidQr(val message: String) : QrScannerUiState
    data class UnsupportedQr(val message: String) : QrScannerUiState
    data class CameraUnavailable(val message: String) : QrScannerUiState
    data class ScannerError(val message: String) : QrScannerUiState
}

/**
 * Pure-Kotlin state machine governing QR scan locking, parsing transitions,
 * lifecycle resume recovery, and Scan Again resets without requiring camera recreation.
 */
class QrScannerStateMachine(
    initialHasPermission: Boolean,
    private val parser: (String) -> UpiParseResult = { UpiQrParser.parse(it) },
    private val onValidUpiScanned: (UpiPaymentDetails) -> Unit = {},
) {
    private val scanLocked = AtomicBoolean(false)

    var uiState: QrScannerUiState = if (initialHasPermission) {
        QrScannerUiState.Scanning
    } else {
        QrScannerUiState.PermissionRequired(permanentlyDenied = false)
    }
        private set

    val isAnalyzingEnabled: Boolean
        get() = uiState is QrScannerUiState.Scanning

    val isScanLocked: Boolean
        get() = scanLocked.get()

    fun onQrDetected(rawValue: String): QrScannerUiState {
        if (uiState !is QrScannerUiState.Scanning) return uiState
        if (!scanLocked.compareAndSet(false, true)) return uiState

        uiState = QrScannerUiState.QrDetected
        when (val result = parser(rawValue)) {
            is UpiParseResult.Valid -> {
                uiState = QrScannerUiState.ValidUpiQr(result.details)
                onValidUpiScanned(result.details)
            }

            is UpiParseResult.Invalid -> {
                uiState = QrScannerUiState.InvalidQr(result.reason)
            }

            is UpiParseResult.Unsupported -> {
                uiState = QrScannerUiState.UnsupportedQr(result.reason)
            }
        }
        return uiState
    }

    fun resetForScanAgain(hasCameraPermission: Boolean = true): QrScannerUiState {
        scanLocked.set(false)
        uiState = if (hasCameraPermission) {
            QrScannerUiState.Scanning
        } else {
            QrScannerUiState.PermissionRequired(permanentlyDenied = false)
        }
        return uiState
    }

    fun onResume(hasCameraPermission: Boolean): QrScannerUiState {
        if (!hasCameraPermission) {
            if (uiState !is QrScannerUiState.PermissionRequired) {
                scanLocked.set(false)
                uiState = QrScannerUiState.PermissionRequired(permanentlyDenied = false)
            }
            return uiState
        }

        if (uiState is QrScannerUiState.PermissionRequired ||
            uiState is QrScannerUiState.ValidUpiQr ||
            uiState is QrScannerUiState.QrDetected
        ) {
            scanLocked.set(false)
            uiState = QrScannerUiState.Scanning
        }
        return uiState
    }

    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean): QrScannerUiState {
        scanLocked.set(false)
        uiState = if (granted) {
            QrScannerUiState.Scanning
        } else {
            QrScannerUiState.PermissionRequired(permanentlyDenied = permanentlyDenied)
        }
        return uiState
    }

    fun onCameraUnavailable(message: String): QrScannerUiState {
        scanLocked.set(false)
        uiState = QrScannerUiState.CameraUnavailable(message)
        return uiState
    }

    fun onScannerError(message: String): QrScannerUiState {
        if (uiState !is QrScannerUiState.Scanning && uiState !is QrScannerUiState.QrDetected) {
            return uiState
        }
        scanLocked.set(true)
        uiState = QrScannerUiState.ScannerError(message)
        return uiState
    }
}
