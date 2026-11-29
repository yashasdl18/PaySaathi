package com.paysaathi.app.ui.payment

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.safety.QrSafetyResult
import com.paysaathi.app.domain.safety.WarningSeverity
import com.paysaathi.app.domain.upi.ManualPaymentInputResult
import com.paysaathi.app.domain.upi.ManualUpiDetailsResult
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayByUpiIdScreen(
    onProceedToRealPayment: (PaymentDraft) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showSecurityPreCheckTips: Boolean = true,
    onHighRiskAttemptPrepared: ((UpiPaymentDetails, QrSafetyResult) -> Unit)? = null,
) {
    BackHandler {
        onBack()
    }

    val semantic = MaterialTheme.paySathiColors

    var upiIdInput by rememberSaveable { mutableStateOf("") }
    var recipientNameInput by rememberSaveable { mutableStateOf("") }
    var amountInput by rememberSaveable { mutableStateOf("") }
    var noteInput by rememberSaveable { mutableStateOf("") }

    var upiIdError by remember { mutableStateOf<String?>(null) }
    var recipientNameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var noteError by remember { mutableStateOf<String?>(null) }
    var acknowledgmentError by remember { mutableStateOf<String?>(null) }

    var highRiskAcknowledged by rememberSaveable { mutableStateOf(false) }
    var acknowledgedSignatureKey by rememberSaveable { mutableStateOf<String?>(null) }

    fun DraftSafetySignature.toKey(): String =
        "$payeeUpiId|${payeeName.orEmpty()}|${transactionNote.orEmpty()}|$currency|$amountPaise|$riskLevel|$riskScore"

    // Live analysis whenever manual UPI ID & amount look valid
    val liveDetailsResult = remember(upiIdInput, recipientNameInput, noteInput) {
        ManualUpiPaymentValidator.validateAndBuildManualDetails(
            rawUpiId = upiIdInput,
            rawRecipientName = recipientNameInput,
            rawNote = noteInput,
        )
    }
    val liveAmountValidation = remember(amountInput) {
        PaymentAmountValidator.parseAndValidate(amountInput)
    }
    val liveValidDetails = (liveDetailsResult as? ManualUpiDetailsResult.Valid)?.details
    val liveValidAmount = liveAmountValidation as? AmountValidationResult.Valid

    val liveSafetyResult = remember(liveValidDetails, liveValidAmount) {
        liveValidDetails?.let { details ->
            QrSafetyAnalyzer.analyze(
                details = details,
                enteredAmountPaise = liveValidAmount?.amountPaise,
            )
        }
    }

    fun buildCurrentSignature(
        details: UpiPaymentDetails,
        safety: QrSafetyResult,
        amountPaise: Long?,
    ): DraftSafetySignature = DraftSafetySignature(
        payeeUpiId = details.payeeUpiId.trim(),
        payeeName = details.payeeName?.trim(),
        transactionNote = details.transactionNote?.trim(),
        currency = details.currency.trim().uppercase(),
        amountPaise = amountPaise,
        riskLevel = safety.riskLevel,
        riskScore = safety.riskScore,
    )

    fun resetHighRiskAck() {
        highRiskAcknowledged = false
        acknowledgedSignatureKey = null
        acknowledgmentError = null
    }

    fun submitForRealUpiReview() {
        val result = ManualUpiPaymentValidator.validateManualPaymentInput(
            rawUpiId = upiIdInput,
            rawRecipientName = recipientNameInput,
            rawAmount = amountInput,
            rawNote = noteInput,
        )
        when (result) {
            is ManualPaymentInputResult.Invalid -> {
                upiIdError = result.upiIdError
                recipientNameError = result.recipientNameError
                amountError = result.amountError
                noteError = result.noteError
            }

            is ManualPaymentInputResult.Valid -> {
                upiIdError = null
                recipientNameError = null
                amountError = null
                noteError = null

                val safety = QrSafetyAnalyzer.analyze(
                    details = result.details,
                    enteredAmountPaise = result.amountPaise,
                )
                val expectedSig = buildCurrentSignature(
                    details = result.details,
                    safety = safety,
                    amountPaise = result.amountPaise,
                )

                if (
                    safety.riskLevel == QrRiskLevel.HIGH_RISK &&
                    (!highRiskAcknowledged || acknowledgedSignatureKey != expectedSig.toKey())
                ) {
                    resetHighRiskAck()
                    acknowledgmentError =
                        "Please confirm that you understand the high-risk warnings before continuing."
                    return
                }

                if (safety.riskLevel == QrRiskLevel.HIGH_RISK) {
                    onHighRiskAttemptPrepared?.invoke(result.details, safety)
                }

                val draft = PaymentDraft(
                    qrDetails = result.details,
                    hasFixedQrAmount = false,
                    amountInput = result.amountDecimalString,
                    amountError = null,
                    draftError = null,
                    validatedAmountPaise = result.amountPaise,
                    simulateFailure = false,
                    safetyResult = safety,
                    highRiskAcknowledged = safety.riskLevel == QrRiskLevel.HIGH_RISK && highRiskAcknowledged,
                    acknowledgedSignature = if (safety.riskLevel == QrRiskLevel.HIGH_RISK && highRiskAcknowledged) {
                        expectedSig
                    } else {
                        null
                    },
                    acknowledgmentError = null,
                )
                onProceedToRealPayment(draft)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pay by UPI ID", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Mandatory Unverified Recipient Warning
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                border = BorderStroke(1.5.dp, semantic.cautionBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = CautionAmber,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(24.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Verify Recipient Independently",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.cautionContent,
                        )
                        Text(
                            text = ManualUpiPaymentValidator.UNVERIFIED_RECIPIENT_DISCLAIMER,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = semantic.cautionContent,
                        )
                    }
                }
            }

            // Manual Entry Form Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Recipient & Payment Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Uses your installed UPI app to authorize",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.alertContainer,
                            border = BorderStroke(1.dp, semantic.alertBorder),
                        ) {
                            Text(
                                text = "REAL PAYMENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.alertContent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = upiIdInput,
                        onValueChange = {
                            upiIdInput = it
                            upiIdError = null
                            resetHighRiskAck()
                        },
                        label = { Text("Recipient UPI ID *") },
                        placeholder = { Text("example@okaxis") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.AlternateEmail, contentDescription = null)
                        },
                        isError = upiIdError != null,
                        supportingText = {
                            Text(
                                text = upiIdError ?: "Format: handle@bank (no spaces or web links)",
                                color = if (upiIdError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_upi_id_input"),
                    )

                    OutlinedTextField(
                        value = recipientNameInput,
                        onValueChange = {
                            recipientNameInput = it
                            recipientNameError = null
                            resetHighRiskAck()
                        },
                        label = { Text("Recipient Name (Optional)") },
                        placeholder = { Text("e.g. Asha Kirana Store") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.PersonOutline, contentDescription = null)
                        },
                        isError = recipientNameError != null,
                        supportingText = {
                            Text(
                                text = recipientNameError ?: "Self-entered label only (not bank-verified)",
                                color = if (recipientNameError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_recipient_name_input"),
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = {
                            amountInput = it
                            amountError = null
                            resetHighRiskAck()
                        },
                        label = { Text("Amount (INR) *") },
                        placeholder = { Text("0.00") },
                        prefix = {
                            Text(
                                text = "₹ ",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        isError = amountError != null,
                        supportingText = {
                            Text(
                                text = amountError ?: "Enter an amount between ₹1 and ₹1,00,000.00",
                                color = if (amountError != null) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_amount_input"),
                    )

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = {
                            noteInput = it
                            noteError = null
                            resetHighRiskAck()
                        },
                        label = { Text("Payment Note (Optional)") },
                        placeholder = { Text("e.g. Groceries") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Notes, contentDescription = null)
                        },
                        isError = noteError != null,
                        supportingText = {
                            if (noteError != null) {
                                Text(text = noteError!!, color = MaterialTheme.colorScheme.error)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitForRealUpiReview() },
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_note_input"),
                    )
                }
            }

            // Live Review & Offline Safety Check Card when recipient input is valid
            if (liveValidDetails != null && liveSafetyResult != null) {
                ManualPaymentReviewSummaryCard(
                    details = liveValidDetails,
                    formattedAmount = liveValidAmount?.formattedInr ?: "Enter valid amount",
                )

                ManualSafetyCheckCard(
                    safetyResult = liveSafetyResult,
                    showPreCheckTips = showSecurityPreCheckTips,
                )

                if (liveSafetyResult.riskLevel == QrRiskLevel.HIGH_RISK) {
                    val expectedSig = buildCurrentSignature(
                        details = liveValidDetails,
                        safety = liveSafetyResult,
                        amountPaise = liveValidAmount?.amountPaise,
                    )
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = semantic.alertContainer),
                        border = BorderStroke(1.5.dp, semantic.alertBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "High-Risk Warning Acknowledgment Required",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.alertContent,
                            )
                            Text(
                                text = "Strong warning signs were detected in these payment details. Only continue after verifying the recipient independently.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.alertContent,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        val next = !highRiskAcknowledged
                                        highRiskAcknowledged = next
                                        acknowledgedSignatureKey = if (next) expectedSig.toKey() else null
                                        acknowledgmentError = null
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = highRiskAcknowledged,
                                    onCheckedChange = { checked ->
                                        highRiskAcknowledged = checked
                                        acknowledgedSignatureKey = if (checked) expectedSig.toKey() else null
                                        acknowledgmentError = null
                                    },
                                    modifier = Modifier.testTag("manual_high_risk_checkbox"),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "I understand these warnings and want to continue after verifying the recipient.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semantic.alertContent,
                                )
                            }
                            if (acknowledgmentError != null) {
                                Text(
                                    text = acknowledgmentError!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.alertContent,
                                )
                            }
                        }
                    }
                }
            }

            // Credential Safety Notice
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = semantic.navyContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = semantic.navyText,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "How it works: 1) Enter details & check offline warnings -> 2) Review payment summary -> 3) Authorize with your UPI PIN only inside your chosen UPI app (real bank debit occurs there). PaySathi never asks for your UPI PIN, OTP, or bank password.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.navyText,
                    )
                }
            }

            val isHighRiskBlocked = liveSafetyResult?.riskLevel == QrRiskLevel.HIGH_RISK && !highRiskAcknowledged

            Button(
                onClick = ::submitForRealUpiReview,
                enabled = !isHighRiskBlocked,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .testTag("manual_pay_real_upi_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = Color.White,
                ),
            ) {
                Text(
                    text = "Review & Pay Using UPI App",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "Cancel",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ManualPaymentReviewSummaryCard(
    details: UpiPaymentDetails,
    formattedAmount: String,
) {
    val semantic = MaterialTheme.paySathiColors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = NavyPrimary),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Review Payment Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = TealAccent.copy(alpha = 0.28f),
                ) {
                    Text(
                        text = "UNVERIFIED ID",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF99F6E4),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = "UPI ID: ${details.payeeUpiId}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = "Name: ${details.payeeName ?: "Not provided"}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
            )
            Text(
                text = "Amount: $formattedAmount (${details.currency})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF5EEAD4),
            )
            if (!details.transactionNote.isNullOrBlank()) {
                Text(
                    text = "Note: ${details.transactionNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = semantic.cautionContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = ManualUpiPaymentValidator.UNVERIFIED_RECIPIENT_DISCLAIMER,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.cautionContent,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun ManualSafetyCheckCard(
    safetyResult: QrSafetyResult,
    showPreCheckTips: Boolean,
) {
    val semantic = MaterialTheme.paySathiColors
    val (bgColor, borderColor, accentColor, textColor) = when (safetyResult.riskLevel) {
        QrRiskLevel.LOW_RISK_INDICATORS -> ManualSafetyStyle(
            bgColor = semantic.safeContainer,
            borderColor = semantic.safeBorder,
            accentColor = semantic.safeContent,
            textColor = semantic.safeContent,
        )
        QrRiskLevel.CAUTION -> ManualSafetyStyle(
            bgColor = semantic.cautionContainer,
            borderColor = semantic.cautionBorder,
            accentColor = CautionAmber,
            textColor = semantic.cautionContent,
        )
        QrRiskLevel.HIGH_RISK -> ManualSafetyStyle(
            bgColor = semantic.alertContainer,
            borderColor = semantic.alertBorder,
            accentColor = semantic.alertContent,
            textColor = semantic.alertContent,
        )
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = when (safetyResult.riskLevel) {
                            QrRiskLevel.LOW_RISK_INDICATORS -> Icons.Rounded.Info
                            QrRiskLevel.CAUTION -> Icons.Rounded.WarningAmber
                            QrRiskLevel.HIGH_RISK -> Icons.Rounded.ErrorOutline
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Offline Safety Check",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = bgColor,
                    border = BorderStroke(1.dp, borderColor),
                ) {
                    Text(
                        text = "Risk Score: ${safetyResult.riskScore}/100",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = safetyResult.riskLevel.displayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                    )
                    Text(
                        text = safetyResult.summaryMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                    )
                }
            }

            if (safetyResult.warnings.isNotEmpty()) {
                safetyResult.warnings.forEach { warning ->
                    val badgeColor = when (warning.severity) {
                        WarningSeverity.SERIOUS -> semantic.alertContent
                        WarningSeverity.MODERATE,
                        WarningSeverity.MINOR -> semantic.cautionContent
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "${warning.title} (${warning.severity.label})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor,
                            )
                            Text(
                                text = warning.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (showPreCheckTips || safetyResult.riskLevel != QrRiskLevel.LOW_RISK_INDICATORS) {
                Text(
                    text = safetyResult.recommendedAction,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class ManualSafetyStyle(
    val bgColor: Color,
    val borderColor: Color,
    val accentColor: Color,
    val textColor: Color,
)
