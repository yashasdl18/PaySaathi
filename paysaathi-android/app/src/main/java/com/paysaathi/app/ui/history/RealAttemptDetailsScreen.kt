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
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.safety.QrSafetyAnalyzer
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealAttemptDetailsScreen(
    attempt: RealPaymentAttempt?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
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
            RealPaymentAttemptStatus.PENDING_UNVERIFIED -> QuadAttemptStyle(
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

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NavyPrimary,
                    ) {
                        Text(
                            text = "REAL PAYMENT · UNVERIFIED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Text(
                        text = attempt.formattedAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.navyText,
                    )

                    Text(
                        text = attempt.status.historyBadgeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusColor,
                        textAlign = TextAlign.Center,
                    )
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
                    AttemptDetailRow(label = "Status", value = attempt.status.displayLabel)
                    AttemptDetailRow(label = "Payment Method", value = "External UPI App (Intent)")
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
