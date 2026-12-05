package com.paysaathi.app.ui.payment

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.payment.RealPaymentRequest
import com.paysaathi.app.domain.safety.QrRiskLevel
import com.paysaathi.app.domain.safety.QrSafetyResult
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealUpiPreviewScreen(
    request: RealPaymentRequest,
    safetyResult: QrSafetyResult?,
    compatibleAppCount: Int?,
    isLaunching: Boolean,
    launchError: String?,
    onContinueToUpiApp: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    hasLaunchedActiveRequest: Boolean = false,
) {
    val semantic = MaterialTheme.paySathiColors
    val recipientDisplay = request.payeeName?.takeIf { it.isNotBlank() } ?: "Not provided"
    val formattedAmount = PaymentAmountValidator.formatInr(request.amountPaise)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Real UPI Payment Review", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancel, enabled = !isLaunching) {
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
            // Prominent REAL PAYMENT Warning Banner
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.alertContainer),
                border = BorderStroke(1.5.dp, semantic.alertBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = semantic.alertContent,
                            modifier = Modifier.size(24.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.alertContent,
                        ) {
                            Text(
                                text = "REAL PAYMENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.navyContainer,
                        ) {
                            Text(
                                text = "External UPI App",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.navyText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = "Authorization Required in Your UPI App",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.alertContent,
                    )

                    Text(
                        text = "Proceeding opens an installed UPI app on your device (such as PhonePe, Google Pay, BHIM, or Paytm). If you authorize the payment with your UPI PIN inside that app, real money will leave your bank account. PaySathi cannot reverse transfers or independently verify bank settlement.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.alertContent,
                    )
                }
            }

            if (launchError != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                    border = BorderStroke(1.5.dp, semantic.cautionBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Unable to Open External UPI App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.cautionContent,
                        )
                        Text(
                            text = launchError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.cautionContent,
                        )
                    }
                }
            }

            // Amount Hero Summary Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Real UPI Transfer Amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFB91C1C),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "REAL PAYMENT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = formattedAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )

                    Text(
                        text = "Paying $recipientDisplay (${request.payeeUpiId})",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }

            // Payment Details Card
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.tealContainer,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalance,
                                    contentDescription = null,
                                    tint = semantic.tealText,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "External UPI Payment Summary",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Verify every field before authorizing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    HorizontalDivider()

                    RealPreviewDetailRow(label = "Recipient Name", value = recipientDisplay)
                    RealPreviewDetailRow(label = "Recipient UPI ID", value = request.payeeUpiId)
                    RealPreviewDetailRow(label = "Amount", value = "$formattedAmount (${request.currency})")
                    RealPreviewDetailRow(
                        label = "Payment Note",
                        value = request.transactionNote ?: "No note provided",
                    )
                    if (!request.merchantCode.isNullOrBlank()) {
                        RealPreviewDetailRow(label = "Merchant Code", value = request.merchantCode)
                    }
                    RealPreviewDetailRow(label = "Payment Reference (tr)", value = request.transactionRef)
                    RealPreviewDetailRow(label = "PaySathi Initiation Ref", value = request.paySathiRef)
                    RealPreviewDetailRow(label = "Payment Channel", value = "External UPI App (Intent)")
                    if (compatibleAppCount != null) {
                        RealPreviewDetailRow(
                            label = "Compatible UPI Apps",
                            value = if (compatibleAppCount > 0) {
                                "$compatibleAppCount app(s) detected on device"
                            } else {
                                "None detected on this device"
                            },
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = semantic.cautionContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = com.paysaathi.app.domain.upi.ManualUpiPaymentValidator.UNVERIFIED_RECIPIENT_DISCLAIMER,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = semantic.cautionContent,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }

            // QR Safety Summary Reminder
            if (safetyResult != null) {
                val (bg, border, contentColor) = when (safetyResult.riskLevel) {
                    QrRiskLevel.LOW_RISK_INDICATORS -> Triple(
                        semantic.safeContainer,
                        semantic.safeBorder,
                        semantic.safeContent,
                    )
                    QrRiskLevel.CAUTION -> Triple(
                        semantic.cautionContainer,
                        semantic.cautionBorder,
                        semantic.cautionContent,
                    )
                    QrRiskLevel.HIGH_RISK -> Triple(
                        semantic.alertContainer,
                        semantic.alertBorder,
                        semantic.alertContent,
                    )
                }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = bg),
                    border = BorderStroke(1.5.dp, border),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "QR Safety Check: ${safetyResult.riskLevel.displayLabel} (${safetyResult.riskScore}/100)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = contentColor,
                            )
                        }
                        Text(
                            text = safetyResult.summaryMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor,
                        )
                        if (safetyResult.warnings.isNotEmpty()) {
                            Text(
                                text = "Flagged signs: ${safetyResult.warningSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = contentColor,
                            )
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
                        text = "PaySathi never asks for your UPI PIN, OTP, or bank password. Only enter your UPI PIN inside your trusted UPI app.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.navyText,
                    )
                }
            }

            if (compatibleAppCount == 0 && launchError == null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                    border = BorderStroke(1.5.dp, semantic.cautionBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "No Compatible UPI App Detected",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.cautionContent,
                        )
                        Text(
                            text = "Install a compatible UPI application (such as PhonePe, Google Pay, BHIM, or Paytm) to authorize a real payment, or go back to practice safely in Demo Simulation Mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.cautionContent,
                        )
                    }
                }
            }

            // Required exact final confirmation button label: "Continue to UPI App"
            Button(
                onClick = onContinueToUpiApp,
                enabled = !isLaunching && !hasLaunchedActiveRequest,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = Color.White,
                ),
            ) {
                if (isLaunching) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Opening UPI App...",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Text(
                        text = "Continue to UPI App",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            OutlinedButton(
                onClick = onCancel,
                enabled = !isLaunching,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(
                    text = "Back to Preview",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun RealPreviewDetailRow(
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
            modifier = Modifier.weight(0.42f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f),
        )
    }
}
