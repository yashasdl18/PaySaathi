package com.paysaathi.app.ui.scanner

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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.QrCodeScanner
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paysaathi.app.domain.payment.AmountValidationResult
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.domain.safety.QrSafetyResult
import com.paysaathi.app.domain.safety.QrSafetyWarning
import com.paysaathi.app.domain.safety.WarningSeverity
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpiPaymentPreviewScreen(
    details: UpiPaymentDetails,
    onScanAgain: () -> Unit,
    onBackToHome: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    hasFixedQrAmount: Boolean = details.amount != null,
    amountInput: String = details.amount.orEmpty(),
    amountError: String? = null,
    onAmountChange: (String) -> Unit = {},
    onReviewAndPay: () -> Unit = {},
    draftError: String? = null,
    safetyResult: QrSafetyResult = QrSafetyAnalyzer.analyze(details),
    highRiskAcknowledged: Boolean = false,
    acknowledgmentError: String? = null,
    onHighRiskAcknowledgedChange: (Boolean) -> Unit = {},
    showSecurityPreCheckTips: Boolean = true,
    onPayUsingUpiApp: (() -> Unit)? = null,
) {
    val fixedAmountFormatted = if (hasFixedQrAmount) {
        when (val validated = PaymentAmountValidator.parseAndValidate(details.amount)) {
            is AmountValidationResult.Valid -> validated.formattedInr
            is AmountValidationResult.Invalid -> "${details.currency} ${details.amount.orEmpty()}"
        }
    } else {
        null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("UPI Payment Preview", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Scanner",
                        )
                    }
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        val semantic = MaterialTheme.paySathiColors
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (draftError != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.alertContainer),
                    border = BorderStroke(1.5.dp, semantic.alertBorder),
                ) {
                    Text(
                        text = draftError,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = semantic.alertContent,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            // Prominent Independent Verification Warning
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
                            .size(26.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Verify Before Paying",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.cautionContent,
                        )
                        Text(
                            text = "Verify the recipient's UPI ID and name independently before making any payment. Scanning a QR code does not guarantee that the recipient is trustworthy.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = semantic.cautionContent,
                        )
                    }
                }
            }

            // QR Payment Information Card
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.navyContainer,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = semantic.navyText,
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "QR Payment Information",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = "Simulated local preview",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.tealContainer,
                        ) {
                            Text(
                                text = "DEMO MODE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.tealText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    HorizontalDivider()

                    PreviewDetailRow(
                        label = "Recipient Name (from QR)",
                        value = details.payeeName ?: "Not provided in QR",
                    )

                    PreviewDetailRow(
                        label = "Recipient UPI ID",
                        value = details.payeeUpiId,
                        emphasize = true,
                    )

                    if (fixedAmountFormatted != null) {
                        PreviewDetailRow(
                            label = "Amount (${details.currency})",
                            value = fixedAmountFormatted,
                            emphasize = true,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Amount not specified in QR",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = amountInput,
                                onValueChange = onAmountChange,
                                label = { Text("Enter Amount (${details.currency})") },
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
                                    if (amountError != null) {
                                        Text(
                                            text = amountError,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    } else {
                                        Text("Enter an amount between ₹1 and ₹1,00,000.00")
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onReviewAndPay() },
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    PreviewDetailRow(
                        label = "Currency",
                        value = details.currency,
                    )

                    if (details.transactionNote != null) {
                        PreviewDetailRow(
                            label = "Transaction Note",
                            value = details.transactionNote,
                        )
                    }

                    if (details.merchantCode != null) {
                        PreviewDetailRow(
                            label = "Merchant Code",
                            value = details.merchantCode,
                        )
                    }

                    if (details.transactionRef != null) {
                        PreviewDetailRow(
                            label = "QR Transaction Reference",
                            value = details.transactionRef,
                        )
                    }
                }
            }

            // Phase 6: PaySathi QR Safety Check Section
            QrSafetyCheckCard(
                safetyResult = safetyResult,
                showPreCheckTips = showSecurityPreCheckTips,
            )

            // High-Risk explicit acknowledgment gate (Phase 6 decision flow)
            if (safetyResult.riskLevel == QrRiskLevel.HIGH_RISK) {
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
                            text = if (onPayUsingUpiApp == null) {
                                "Multiple strong warning signs were detected. Only continue this demo simulation after verifying the recipient independently."
                            } else {
                                "Multiple strong warning signs were detected. Only continue with either a demo simulation or a real UPI app payment after verifying the recipient independently."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.alertContent,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onHighRiskAcknowledgedChange(!highRiskAcknowledged) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = highRiskAcknowledged,
                                onCheckedChange = onHighRiskAcknowledgedChange,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (onPayUsingUpiApp == null) {
                                    "I understand these warnings and want to continue with this demo payment."
                                } else {
                                    "I understand these warnings and want to continue after verifying the recipient."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = semantic.alertContent,
                            )
                        }

                        if (acknowledgmentError != null) {
                            Text(
                                text = acknowledgmentError,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantic.alertContent,
                            )
                        }
                    }
                }
            }

            val isProceedAllowed = safetyResult.riskLevel != QrRiskLevel.HIGH_RISK || highRiskAcknowledged

            // Primary Action: Simulated Demo Flow
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Option 1 · Practice Safely Offline",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.navyContainer,
                    ) {
                        Text(
                            text = "DEMO PAYMENT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.navyText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                Button(
                    onClick = onReviewAndPay,
                    enabled = isProceedAllowed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = "Review & Pay",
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
            }

            if (onPayUsingUpiApp != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.25.dp, semantic.tealText.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Option 2 · External UPI App",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = semantic.alertContainer,
                                border = BorderStroke(1.dp, semantic.alertBorder),
                            ) {
                                Text(
                                    text = "REAL PAYMENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.alertContent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Text(
                            text = "Opens PhonePe, Google Pay, BHIM, Paytm, or another installed UPI app to authorize a real payment with your bank.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        OutlinedButton(
                            onClick = onPayUsingUpiApp,
                            enabled = isProceedAllowed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 54.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, TealAccent),
                        ) {
                            Text(
                                text = "Pay Using UPI App",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isProceedAllowed) {
                                    semantic.tealText
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = if (isProceedAllowed) {
                                    semantic.tealText
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (safetyResult.riskLevel != QrRiskLevel.LOW_RISK_INDICATORS) {
                OutlinedButton(
                    onClick = onBackToHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, semantic.alertBorder),
                ) {
                    Text(
                        text = if (onPayUsingUpiApp == null) "Cancel Demo Payment" else "Cancel Payment",
                        fontWeight = FontWeight.Bold,
                        color = semantic.alertContent,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onScanAgain,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, semantic.tealText),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = semantic.tealText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan Again",
                        fontWeight = FontWeight.Bold,
                        color = semantic.tealText,
                    )
                }

                OutlinedButton(
                    onClick = onBackToHome,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = "Back to Home",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QrSafetyCheckCard(
    safetyResult: QrSafetyResult,
    showPreCheckTips: Boolean = true,
) {
    val semantic = MaterialTheme.paySathiColors
    val (bgColor, borderColor, accentColor, textColor) = when (safetyResult.riskLevel) {
        QrRiskLevel.LOW_RISK_INDICATORS -> QuadColor(
            bg = semantic.safeContainer,
            border = semantic.safeBorder,
            accent = semantic.safeContent,
            text = semantic.safeContent,
        )
        QrRiskLevel.CAUTION -> QuadColor(
            bg = semantic.cautionContainer,
            border = semantic.cautionBorder,
            accent = CautionAmber,
            text = semantic.cautionContent,
        )
        QrRiskLevel.HIGH_RISK -> QuadColor(
            bg = semantic.alertContainer,
            border = semantic.alertBorder,
            accent = semantic.alertContent,
            text = semantic.alertContent,
        )
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = "PaySathi QR Safety Check",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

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
                shape = RoundedCornerShape(14.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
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
                        fontWeight = FontWeight.SemiBold,
                        color = textColor,
                    )
                }
            }

            Text(
                text = safetyResult.scoreExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (safetyResult.warnings.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Detected Warning Signs (${safetyResult.warnings.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    safetyResult.warnings.forEach { warning ->
                        QrSafetyWarningItem(warning = warning)
                    }
                }
            }

            if (showPreCheckTips || safetyResult.riskLevel != QrRiskLevel.LOW_RISK_INDICATORS) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.navyContainer.copy(alpha = 0.75f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Recommended Action",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = semantic.navyText,
                        )
                        Text(
                            text = safetyResult.recommendedAction,
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.navyText,
                        )
                    }
                }
            }

            Text(
                text = safetyResult.disclaimer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QrSafetyWarningItem(
    warning: QrSafetyWarning,
) {
    val semantic = MaterialTheme.paySathiColors
    val (badgeBg, badgeColor) = when (warning.severity) {
        WarningSeverity.MINOR -> semantic.cautionContainer to semantic.cautionContent
        WarningSeverity.MODERATE -> semantic.cautionContainer to semantic.cautionContent
        WarningSeverity.SERIOUS -> semantic.alertContainer to semantic.alertContent
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = warning.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg,
                ) {
                    Text(
                        text = warning.severity.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = warning.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class QuadColor(
    val bg: Color,
    val border: Color,
    val accent: Color,
    val text: Color,
)

@Composable
private fun PreviewDetailRow(
    label: String,
    value: String,
    emphasize: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasize) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.bodyLarge
            },
            fontWeight = if (emphasize) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
