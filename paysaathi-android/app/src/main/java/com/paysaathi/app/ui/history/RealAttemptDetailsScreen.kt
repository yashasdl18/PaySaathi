package com.paysaathi.app.ui.history

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.RealPaymentAttemptStatus
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.ui.payment.RealPaymentVerificationGuidanceCard
import com.paysaathi.app.ui.payment.UserReportedStatusCard
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealAttemptDetailsScreen(
    attempt: RealPaymentAttempt?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenVerificationGuide: ((String) -> Unit)? = null,
    onOpenExternalUpiApp: (() -> Unit)? = null,
    externalAppStatusMessage: String? = null,
    onSaveUserObservation: ((String, Boolean, Boolean, UserReportedPaymentStatus?) -> Unit)? = null,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Real UPI Attempt Details", fontWeight = FontWeight.Bold) },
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
        if (attempt == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "UPI initiation record not found.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Back to History", fontWeight = FontWeight.Bold)
                    }
                }
            }
            return@Scaffold
        }

        val semantic = MaterialTheme.paySathiColors
        val (statusBg, statusBorder, statusColor, icon) = when (attempt.status) {
            RealPaymentAttemptStatus.SUCCESS_UNVERIFIED -> QuadAttemptStyle(
                semantic.safeContainer,
                semantic.safeBorder,
                semantic.safeContent,
                Icons.Rounded.CheckCircleOutline,
            )
            RealPaymentAttemptStatus.FAILED_UNVERIFIED,
            RealPaymentAttemptStatus.LAUNCH_FAILED -> QuadAttemptStyle(
                semantic.alertContainer,
                semantic.alertBorder,
                semantic.alertContent,
                Icons.Rounded.ErrorOutline,
            )
            RealPaymentAttemptStatus.INITIATED,
            RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
            RealPaymentAttemptStatus.PENDING_UNVERIFIED,
            RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION -> QuadAttemptStyle(
                semantic.cautionContainer,
                semantic.cautionBorder,
                semantic.cautionContent,
                Icons.Rounded.HelpOutline,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = statusBg),
                border = BorderStroke(1.5.dp, statusBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor,
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavyPrimary,
                        ) {
                            Text(
                                text = "Real Payment Attempt",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, statusBorder),
                        ) {
                            Text(
                                text = "UNVERIFIED",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = attempt.formattedAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.navyText,
                    )

                    Text(
                        text = attempt.status.displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (attempt.status == RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                    border = BorderStroke(1.5.dp, semantic.cautionBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = CautionAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "App Interrupted Before Return",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.cautionContent,
                            )
                            Text(
                                text = "PaySathi was closed or restarted before the external UPI app returned a result. Do not assume the payment succeeded or failed—verify directly in your UPI app or bank statement.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.cautionContent,
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "UPI Initiation Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    HorizontalDivider()

                    AttemptDetailRow(label = "Attempt ID", value = attempt.id)
                    AttemptDetailRow(label = "PaySathi Reference", value = attempt.paySathiRef)
                    AttemptDetailRow(
                        label = "Recipient",
                        value = attempt.recipientName ?: "Not provided in QR",
                    )
                    AttemptDetailRow(label = "UPI ID", value = attempt.recipientUpiId)
                    AttemptDetailRow(label = "Amount", value = attempt.formattedAmount)
                    AttemptDetailRow(label = "Currency", value = attempt.currency)
                    AttemptDetailRow(
                        label = "Note",
                        value = attempt.transactionNote ?: "No note provided",
                    )
                    if (!attempt.merchantCode.isNullOrBlank()) {
                        AttemptDetailRow(label = "Merchant Code", value = attempt.merchantCode)
                    }
                    if (!attempt.qrTransactionRef.isNullOrBlank()) {
                        AttemptDetailRow(label = "QR Reference", value = attempt.qrTransactionRef)
                    }
                    AttemptDetailRow(
                        label = "Initiated At",
                        value = PaymentAmountValidator.formatTimestamp(attempt.timestampMillis),
                    )
                    AttemptDetailRow(
                        label = "Last Updated",
                        value = PaymentAmountValidator.formatTimestamp(attempt.updatedAtMillis),
                    )
                    AttemptDetailRow(label = "Status", value = attempt.status.displayLabel)
                    AttemptDetailRow(label = "Payment Channel", value = "External UPI App (Intent)")
                    if (!attempt.externalTxnRef.isNullOrBlank()) {
                        AttemptDetailRow(
                            label = "UPI App Ref (Unverified)",
                            value = attempt.externalTxnRef,
                        )
                    }
                    if (!attempt.rawResponseSummary.isNullOrBlank()) {
                        AttemptDetailRow(
                            label = "App Return Summary",
                            value = attempt.rawResponseSummary,
                        )
                    }
                }
            }

            if (attempt.needsVerificationGuidance && onOpenExternalUpiApp != null) {
                RealPaymentVerificationGuidanceCard(
                    attempt = attempt,
                    onOpenExternalUpiApp = onOpenExternalUpiApp,
                    externalAppStatusMessage = externalAppStatusMessage,
                )
            }

            if (onSaveUserObservation != null) {
                UserReportedStatusCard(
                    attempt = attempt,
                    onSaveObservation = { checkedUpi, checkedBank, status ->
                        onSaveUserObservation(attempt.id, checkedUpi, checkedBank, status)
                    },
                )
            }

            if (attempt.safetyRiskLevel != null) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Safety Analysis at Initiation",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        HorizontalDivider()
                        AttemptDetailRow(
                            label = "Risk Classification",
                            value = attempt.safetyRiskLevel.displayLabel,
                        )
                        AttemptDetailRow(
                            label = "Offline Risk Score",
                            value = "${attempt.safetyRiskScore ?: 0} / 100",
                        )
                        if (!attempt.safetyWarningSummary.isNullOrBlank()) {
                            AttemptDetailRow(
                                label = "Flagged Indicators",
                                value = attempt.safetyWarningSummary,
                            )
                        }
                        Text(
                            text = QrSafetyAnalyzer.OFFLINE_DISCLAIMER,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                text = "Payment status not independently verified. Check your UPI app or bank statement to confirm bank settlement.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            if (onOpenVerificationGuide != null && attempt.needsVerificationGuidance) {
                OutlinedButton(
                    onClick = { onOpenVerificationGuide(attempt.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = "Open Verification Guide",
                        fontWeight = FontWeight.Bold,
                        color = semantic.navyText,
                    )
                }
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "Back to History",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private data class QuadAttemptStyle(
    val bg: Color,
    val border: Color,
    val content: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun AttemptDetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.55f),
        )
    }
}
