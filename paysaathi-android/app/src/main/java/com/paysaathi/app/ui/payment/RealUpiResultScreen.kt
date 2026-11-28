package com.paysaathi.app.ui.payment

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.paysaathi.app.domain.payment.RealUpiReturnOutcome
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.SafeEmerald
import com.paysaathi.app.ui.theme.paySathiColors

@Composable
fun RealUpiResultScreen(
    attempt: RealPaymentAttempt,
    outcome: RealUpiReturnOutcome?,
    onGoToHome: () -> Unit,
    onViewHistory: () -> Unit,
    onScanAnotherQr: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenVerificationGuide: (() -> Unit)? = null,
    onOpenAttemptDetails: (() -> Unit)? = null,
    onOpenExternalUpiApp: (() -> Unit)? = null,
    externalAppStatusMessage: String? = null,
    onSaveUserObservation: ((Boolean, Boolean, UserReportedPaymentStatus?) -> Unit)? = null,
) {
    BackHandler {
        onGoToHome()
    }

    val semantic = MaterialTheme.paySathiColors
    val effectiveStatus = outcome?.status ?: attempt.status

    val (bg, border, textColor, iconTint, iconVector) = when (effectiveStatus) {
        RealPaymentAttemptStatus.SUCCESS_UNVERIFIED -> QuintupleStatusStyle(
            bg = semantic.safeContainer,
            border = semantic.safeBorder,
            text = semantic.safeContent,
            iconTint = SafeEmerald,
            icon = Icons.Rounded.CheckCircleOutline,
        )
        RealPaymentAttemptStatus.FAILED_UNVERIFIED,
        RealPaymentAttemptStatus.LAUNCH_FAILED -> QuintupleStatusStyle(
            bg = semantic.alertContainer,
            border = semantic.alertBorder,
            text = semantic.alertContent,
            iconTint = AlertRed,
            icon = Icons.Rounded.ErrorOutline,
        )
        RealPaymentAttemptStatus.INITIATED,
        RealPaymentAttemptStatus.USER_RETURNED_UNVERIFIED,
        RealPaymentAttemptStatus.PENDING_UNVERIFIED,
        RealPaymentAttemptStatus.UNKNOWN_AFTER_INTERRUPTION -> QuintupleStatusStyle(
            bg = semantic.cautionContainer,
            border = semantic.cautionBorder,
            text = semantic.cautionContent,
            iconTint = CautionAmber,
            icon = Icons.Rounded.HelpOutline,
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Outcome Hero Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = bg),
                border = BorderStroke(1.5.dp, border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = iconTint,
                        modifier = Modifier.size(68.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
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
                            border = BorderStroke(1.dp, border),
                        ) {
                            Text(
                                text = "External UPI App",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = effectiveStatus.displayLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = textColor,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = attempt.formattedAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.navyText,
                    )

                    Text(
                        text = outcome?.explanation
                            ?: "This initiation was handed off to an external UPI app. Check your UPI app or bank statement to verify the final outcome.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Mandatory Unverified Status Disclaimer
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
                        modifier = Modifier.size(24.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Payment status not independently verified",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.cautionContent,
                        )
                        Text(
                            text = "PaySathi does not connect to banks or NPCI servers. This status reflects only what the external UPI app returned to Android. Always verify your UPI app history or bank statement before retrying a payment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.cautionContent,
                        )
                    }
                }
            }

            // Safe Verification Guidance Section (for UNKNOWN, PENDING, USER_RETURNED, SUCCESS_UNVERIFIED)
            if (attempt.needsVerificationGuidance && onOpenExternalUpiApp != null) {
                RealPaymentVerificationGuidanceCard(
                    attempt = attempt,
                    onOpenExternalUpiApp = onOpenExternalUpiApp,
                    externalAppStatusMessage = externalAppStatusMessage,
                    onViewDetails = onOpenAttemptDetails,
                    onGoToDashboard = onGoToHome,
                )
            }

            // Optional User-Reported Observation Section (never marks payment PaySathi-verified)
            if (onSaveUserObservation != null) {
                UserReportedStatusCard(
                    attempt = attempt,
                    onSaveObservation = onSaveUserObservation,
                )
            }

            // Initiation Record Summary Card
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
                        text = "UPI Initiation Record",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    HorizontalDivider()

                    RealResultDetailRow(
                        label = "Recipient",
                        value = attempt.recipientName ?: "Not provided in QR",
                    )
                    RealResultDetailRow(label = "Recipient UPI ID", value = attempt.recipientUpiId)
                    RealResultDetailRow(label = "Amount", value = attempt.formattedAmount)
                    RealResultDetailRow(label = "Attempt ID", value = attempt.id)
                    RealResultDetailRow(label = "PaySathi Reference", value = attempt.paySathiRef)
                    RealResultDetailRow(
                        label = "Recorded At",
                        value = PaymentAmountValidator.formatTimestamp(attempt.timestampMillis),
                    )
                    RealResultDetailRow(label = "Status", value = effectiveStatus.displayLabel)
                    RealResultDetailRow(label = "Payment Channel", value = "External UPI App (Intent)")
                    if (!attempt.externalTxnRef.isNullOrBlank()) {
                        RealResultDetailRow(
                            label = "UPI App Ref (Unverified)",
                            value = attempt.externalTxnRef,
                        )
                    }
                    if (!attempt.rawResponseSummary.isNullOrBlank()) {
                        RealResultDetailRow(
                            label = "External App Response",
                            value = attempt.rawResponseSummary,
                        )
                    }
                    if (!attempt.transactionNote.isNullOrBlank()) {
                        RealResultDetailRow(label = "Note", value = attempt.transactionNote)
                    }
                }
            }

            if (onOpenVerificationGuide != null && attempt.needsVerificationGuidance) {
                OutlinedButton(
                    onClick = onOpenVerificationGuide,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, semantic.navyText),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = semantic.navyText,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Full Verification Guide",
                        fontWeight = FontWeight.Bold,
                        color = semantic.navyText,
                    )
                }
            }

            Button(
                onClick = onViewHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyPrimary,
                    contentColor = Color.White,
                ),
            ) {
                Icon(Icons.Rounded.History, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("View Real UPI History", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onScanAnotherQr,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, semantic.tealText),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCodeScanner,
                    contentDescription = null,
                    tint = semantic.tealText,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan Another QR",
                    fontWeight = FontWeight.Bold,
                    color = semantic.tealText,
                )
            }

            OutlinedButton(
                onClick = onGoToHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Back to Home",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private data class QuintupleStatusStyle(
    val bg: Color,
    val border: Color,
    val text: Color,
    val iconTint: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun RealResultDetailRow(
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
