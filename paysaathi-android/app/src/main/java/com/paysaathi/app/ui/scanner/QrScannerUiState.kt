package com.paysaathi.app.ui.scanner

import com.paysaathi.app.domain.upi.UpiPaymentDetails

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
