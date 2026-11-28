package com.paysaathi.app.ui.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.data.upi.InstalledUpiAppShortcut
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.UserReportedPaymentStatus
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@Composable
fun RealPaymentVerificationGuidanceCard(
    attempt: RealPaymentAttempt,
    onOpenExternalUpiApp: () -> Unit,
    externalAppStatusMessage: String? = null,
    onViewDetails: (() -> Unit)? = null,
    onGoToDashboard: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.paySathiColors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.25.dp, semantic.navyText.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = semantic.navyText,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "How to Verify Payment Safely",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = semantic.navyText,
                )
            }

            Text(
                text = "PaySathi cannot independently confirm whether your bank account was debited. Open the UPI app you used and check its transaction history. If necessary, check your bank statement before attempting another payment.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = semantic.cautionContainer,
                border = BorderStroke(1.dp, semantic.cautionBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = semantic.cautionContent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Avoid duplicate payment: check your UPI app or bank passbook using reference ${attempt.paySathiRef} before paying again.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = semantic.cautionContent,
                    )
                }
            }

            if (!externalAppStatusMessage.isNullOrBlank()) {
                Text(
                    text = externalAppStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.cautionContent,
                )
            }

            OutlinedButton(
                onClick = onOpenExternalUpiApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, TealAccent),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = semantic.tealText,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Open UPI App to Check History",
                    fontWeight = FontWeight.Bold,
                    color = semantic.tealText,
                )
            }

            if (onViewDetails != null || onGoToDashboard != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onViewDetails != null) {
                        OutlinedButton(
                            onClick = onViewDetails,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Attempt Details", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (onGoToDashboard != null) {
                        OutlinedButton(
                            onClick = onGoToDashboard,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Dashboard", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UserReportedStatusCard(
    attempt: RealPaymentAttempt,
    onSaveObservation: (
        checkedUpiApp: Boolean,
        checkedBankStatement: Boolean,
        userReportedStatus: UserReportedPaymentStatus?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.paySathiColors
    var checkedUpiApp by remember(attempt.id, attempt.userCheckedUpiApp) {
        mutableStateOf(attempt.userCheckedUpiApp)
    }
    var checkedBankStatement by remember(attempt.id, attempt.userCheckedBankStatement) {
        mutableStateOf(attempt.userCheckedBankStatement)
    }
    var selectedStatus by remember(attempt.id, attempt.userReportedStatus) {
        mutableStateOf(attempt.userReportedStatus)
    }
    var savedFeedback by remember(attempt.id) { mutableStateOf(false) }

    val hasUnsavedChanges = checkedUpiApp != attempt.userCheckedUpiApp ||
        checkedBankStatement != attempt.userCheckedBankStatement ||
        selectedStatus != attempt.userReportedStatus

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier,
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FactCheck,
                        contentDescription = null,
                        tint = semantic.navyText,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "User-Reported Status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = semantic.navyContainer,
                ) {
                    Text(
                        text = "OPTIONAL NOTE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = semantic.navyText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = "Record what you personally observed in your UPI app or bank statement. User-reported notes do NOT convert this attempt into PaySathi-verified or bank-confirmed settlement.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (attempt.hasUserObservation) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.tealContainer,
                    border = BorderStroke(1.dp, semantic.tealText.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Recorded User-Reported Observation (Unverified)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.tealText,
                        )
                        Text(
                            text = attempt.userObservationSummary.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = semantic.navyText,
                        )
                        if (attempt.userReportedAtMillis != null) {
                            Text(
                                text = "Noted at ${PaymentAmountValidator.formatTimestamp(attempt.userReportedAtMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable {
                        checkedUpiApp = !checkedUpiApp
                        savedFeedback = false
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checkedUpiApp,
                    onCheckedChange = {
                        checkedUpiApp = it
                        savedFeedback = false
                    },
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "I checked my UPI app.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable {
                        checkedBankStatement = !checkedBankStatement
                        savedFeedback = false
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = checkedBankStatement,
                    onCheckedChange = {
                        checkedBankStatement = it
                        savedFeedback = false
                    },
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "I checked my bank statement.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
            }

            HorizontalDivider()

            UserReportedPaymentStatus.entries.forEach { option ->
                val isSelected = selectedStatus == option
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 46.dp)
                        .clickable {
                            selectedStatus = if (isSelected) null else option
                            savedFeedback = false
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            selectedStatus = if (isSelected) null else option
                            savedFeedback = false
                        },
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = option.displayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }

            Button(
                onClick = {
                    onSaveObservation(checkedUpiApp, checkedBankStatement, selectedStatus)
                    savedFeedback = true
                },
                enabled = hasUnsavedChanges || (!attempt.hasUserObservation && (checkedUpiApp || checkedBankStatement || selectedStatus != null)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyPrimary,
                    contentColor = Color.White,
                ),
            ) {
                Text("Save User-Reported Status", fontWeight = FontWeight.Bold)
            }

            if (savedFeedback) {
                Text(
                    text = "Saved as your personal observation only. Attempt remains unverified.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.tealText,
                )
            }
        }
    }
}

@Composable
fun UpiAppPickerDialog(
    shortcuts: List<InstalledUpiAppShortcut>,
    onSelectApp: (InstalledUpiAppShortcut) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open UPI App to Check History", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose an installed UPI app to open its home screen and check your transaction history. No new payment will be started.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                shortcuts.forEach { shortcut ->
                    OutlinedButton(
                        onClick = { onSelectApp(shortcut) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(shortcut.appLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        },
    )
}
