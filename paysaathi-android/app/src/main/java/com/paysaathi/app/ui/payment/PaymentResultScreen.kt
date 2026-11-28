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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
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
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.SafeEmerald
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@Composable
fun PaymentResultScreen(
    transaction: SimulatedTransaction,
    onGoToHome: () -> Unit,
    onViewHistory: () -> Unit,
    onMakeAnotherPayment: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        onGoToHome()
    }

    val semantic = MaterialTheme.paySathiColors
    val isSuccess = transaction.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
    val statusBg = if (isSuccess) semantic.safeContainer else semantic.alertContainer
    val statusBorder = if (isSuccess) semantic.safeBorder else semantic.alertBorder
    val statusContentColor = if (isSuccess) semantic.safeContent else semantic.alertContent
    val statusIconBg = if (isSuccess) SafeEmerald else AlertRed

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
                colors = CardDefaults.cardColors(containerColor = statusBg),
                border = BorderStroke(1.5.dp, statusBorder),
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
                        color = statusIconBg,
                        modifier = Modifier.size(68.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSuccess) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.ErrorOutline
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NavyPrimary,
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Text(
                        text = if (isSuccess) {
                            "Payment Successful — DEMO"
                        } else {
                            "Payment Failed — DEMO"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusContentColor,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = transaction.formattedAmount,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.navyText,
                    )

                    Text(
                        text = if (isSuccess) {
                            "Simulated payment recorded locally. No real money was transferred."
                        } else {
                            transaction.failureReason
                                ?: "Simulated payment failure. No money was transferred."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = statusContentColor,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Receipt Summary Card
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
                        text = "Simulated Receipt Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    HorizontalDivider()

                    ResultDetailRow(
                        label = "Recipient",
                        value = transaction.recipientName ?: "Not provided in QR",
                    )
                    ResultDetailRow(
                        label = "Recipient UPI ID",
                        value = transaction.recipientUpiId,
                    )
                    ResultDetailRow(
                        label = "Amount",
                        value = transaction.formattedAmount,
                    )
                    ResultDetailRow(
                        label = "Local Simulated Transaction ID",
                        value = transaction.id,
                    )
                    ResultDetailRow(
                        label = "PaySathi Demo Reference",
                        value = transaction.paySathiDemoRef,
                    )
                    ResultDetailRow(
                        label = "Date & Time",
                        value = PaymentAmountValidator.formatTimestamp(transaction.timestampMillis),
                    )
                    ResultDetailRow(
                        label = "Transaction Status",
                        value = transaction.status.displayLabel,
                    )
                    ResultDetailRow(
                        label = "Payment Method",
                        value = transaction.paymentMethod,
                    )
                    if (transaction.safetyRiskLevel != null) {
                        ResultDetailRow(
                            label = "QR Safety Check",
                            value = "${transaction.safetyRiskLevel.displayLabel} (${transaction.safetyRiskScore ?: 0}/100)",
                        )
                    }
                    if (transaction.transactionNote != null) {
                        ResultDetailRow(
                            label = "Note",
                            value = transaction.transactionNote,
                        )
                    }
                }
            }

            if (isSuccess) {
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
                    Text("View Transaction History", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onMakeAnotherPayment,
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
                        text = "Make Another Payment",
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
                        text = "Go to Home",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry", fontWeight = FontWeight.Bold)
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
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ResultDetailRow(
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
