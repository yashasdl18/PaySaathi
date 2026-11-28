package com.paysaathi.app.ui.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealPaymentGuidanceScreen(
    attempt: RealPaymentAttempt?,
    onOpenExternalUpiApp: () -> Unit,
    externalAppStatusMessage: String? = null,
    onSaveObservation: (
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: UserReportedPaymentStatus?,
    ) -> Unit,
    onViewAttemptDetails: (String) -> Unit,
    onBackToDashboard: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.paySathiColors

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payment Verification Guide", fontWeight = FontWeight.Bold) },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Real UPI attempt not found.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onBackToDashboard,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Back to Dashboard", fontWeight = FontWeight.Bold)
                }
            }
            return@Scaffold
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
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                border = BorderStroke(1.5.dp, semantic.cautionBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = CautionAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NavyPrimary,
                        ) {
                            Text(
                                text = "Real Payment Attempt",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Text(
                        text = "${attempt.displayRecipientName} · ${attempt.formattedAmount}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.cautionContent,
                    )
                    Text(
                        text = "Status: ${attempt.status.displayLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = semantic.cautionContent,
                    )
                    Text(
                        text = "Ref: ${attempt.paySathiRef} · ${PaymentAmountValidator.formatTimestamp(attempt.timestampMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.cautionContent,
                    )
                    Text(
                        text = "Payment status not independently verified. Always check your UPI app or bank statement before attempting another payment.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = semantic.cautionContent,
                    )
                }
            }

            RealPaymentVerificationGuidanceCard(
                attempt = attempt,
                onOpenExternalUpiApp = onOpenExternalUpiApp,
                externalAppStatusMessage = externalAppStatusMessage,
                onViewDetails = { onViewAttemptDetails(attempt.id) },
                onGoToDashboard = onBackToDashboard,
            )

            UserReportedStatusCard(
                attempt = attempt,
                onSaveObservation = onSaveObservation,
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
