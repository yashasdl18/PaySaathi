package com.paysaathi.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.ui.components.FeatureShortcutTile
import com.paysaathi.app.ui.components.SectionHeader
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@Composable
fun SecurityCenterScreen(
    onOpenQrScanner: () -> Unit,
    onOpenPlaceholderFeature: (PlaceholderFeature) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.paySathiColors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Security Center",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = "Educational payment safety guidance, offline QR checks, and reporting resources",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Honest Safety Center Status Card (No fake fraud certifications or automated claims)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.safeContainer),
                border = BorderStroke(1.dp, semantic.safeBorder),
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = TealAccent,
                                modifier = Modifier.size(46.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "PaySathi Safety Center",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantic.safeContent,
                                )
                                Text(
                                    text = "Safety Guides Available",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.safeContent,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyPrimary,
                        ) {
                            Text(
                                text = "DEMO MODE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Text(
                        text = "Your safety tools and scam-awareness guides are available. Automatic transaction monitoring, device scanning, and automated fraud detection are not enabled.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.safeContent.copy(alpha = 0.92f),
                    )

                    HorizontalDivider(color = semantic.safeBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusCapabilityLine("Local app security features (Keystore session & PBKDF2 password hashing)")
                        StatusCapabilityLine("Offline QR analysis available before simulated payment")
                        StatusCapabilityLine("Security checklist available for calm verification")
                        StatusCapabilityLine("No real payments processed — strictly offline DEMO mode")
                    }
                }
            }
        }

        // 1. Available Safety Guidance + Full UPI Safety Rules
        item {
            SectionHeader(
                title = "Available Safety Guidance",
                subtitle = "Essential UPI rules & checklists available offline",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Safe Payment Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val checklistItems = listOf(
                        "You NEVER need to enter your UPI PIN or scan a QR code to receive money or get a refund.",
                        "Always verify the receiver's registered name and exact UPI ID independently before paying.",
                        "Never blindly trust QR codes forwarded by strangers or marketplace buyers.",
                        "Never install screen-sharing apps (like AnyDesk or TeamViewer) or unknown APK files shared by callers.",
                        "Hang up and verify directly through your bank's official app if someone creates urgent fear or offers prizes.",
                    )
                    checklistItems.forEach { tip ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = TealAccent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        }

        // Never Share List
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.alertContainer),
                border = BorderStroke(1.dp, semantic.alertBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = semantic.alertContent,
                        )
                        Text(
                            text = "Never Share With Anyone",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.alertContent,
                        )
                    }
                    listOf(
                        "UPI PIN, ATM PIN, or Debit/Credit Card CVV",
                        "One-Time Passwords (OTPs) from SMS or email",
                        "Net-banking passwords or remote screen-sharing codes",
                        "Unverified 'refund' QR codes or collect-request approvals",
                    ).forEach { secret ->
                        Text(
                            text = "• $secret",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = semantic.alertContent,
                        )
                    }
                }
            }
        }

        // Everyday Security Tips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecurityInfoTipCard(
                    title = "Verify Official Helplines Yourself",
                    body = "Never call support numbers found in unverified SMS, WhatsApp messages, or search ads. Use your bank's official app or card helpline.",
                )
                SecurityInfoTipCard(
                    title = "Double-Check Refund & Collect Requests",
                    body = "Refunds do NOT require scanning a QR code or entering a UPI PIN. Approving a collect request sends money out of your account.",
                )
                SecurityInfoTipCard(
                    title = "Avoid Unknown APKs & Remote-Control Apps",
                    body = "Fraudsters posing as bank or courier staff often ask victims to download unknown APK links or screen-sharing tools to steal OTPs.",
                )
            }
        }

        // How to Spot Suspicious Requests + What to Do If Suspicious
        item {
            SectionHeader(
                title = "Common Scam Warning Signs",
                subtitle = "How to spot suspicious requests and respond calmly",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                border = BorderStroke(1.dp, semantic.cautionBorder),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val warnings = listOf(
                        "Urgent 'KYC Expired / Electricity or SIM Block' threats demanding instant payment.",
                        "Buyers on marketplaces asking you to scan a QR code to 'receive' advance money.",
                        "Fake customer-care callers asking you to pay a verification fee or enter your PIN.",
                        "Strangers asking you to download remote access apps like AnyDesk or TeamViewer.",
                    )
                    warnings.forEach { sign ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CautionAmber,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                            Text(
                                text = sign,
                                style = MaterialTheme.typography.bodyLarge,
                                color = semantic.cautionContent,
                            )
                        }
                    }

                    HorizontalDivider(color = semantic.cautionBorder)

                    Text(
                        text = "What To Do If A Request Feels Suspicious",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.cautionContent,
                    )
                    Text(
                        text = "1. Pause immediately and cancel any pending payment screen.\n" +
                            "2. Do not enter your UPI PIN, share OTPs, or call back numbers sent in messages.\n" +
                            "3. Call the person or official business using a number you already trust.\n" +
                            "4. If money was lost, report immediately to your bank, 1930, and cybercrime.gov.in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.cautionContent,
                    )
                }
            }
        }

        // 2. Manual Safety Checks & QR Safety Analyzer
        item {
            SectionHeader(
                title = "Manual Safety Checks",
                subtitle = "Tools you run manually before making a payment",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FeatureShortcutTile(
                    title = "QR Scan & Safe UPI Preview",
                    subtitle = "Inspect a UPI QR code's payee ID, name, and amount locally before deciding. Scanning does not verify recipient trustworthiness.",
                    badgeText = "Manual Check",
                    icon = Icons.Rounded.QrCodeScanner,
                    iconTint = semantic.navyText,
                    iconBackground = semantic.navyContainer,
                    onClick = onOpenQrScanner,
                )

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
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
                            Text(
                                text = "QR Safety Analyzer",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = semantic.tealContainer,
                            ) {
                                Text(
                                    text = "Basic Offline Risk Analysis — DEMO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.tealText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = "• What it checks: Local rules inspect UPI ID format, impersonation-like names, demo amount thresholds (₹1–₹1,000 normal; above ₹10,000 caution; above ₹50,000 strong warning), suspicious note keywords (OTP, PIN, urgent, refund, block threats), and open-amount requests.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "• What indicators mean: Low Risk Indicators, Caution, and High Risk show whether offline warning signs were found—they are prompts to pause and verify, never proof of fraud or safety.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "• What it cannot detect: It cannot check bank account ownership, verify legitimate vs. mule IDs, monitor phone calls, guarantee safety, or provide bank-grade fraud detection.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "• Why verification matters: Scanning a QR code only reads embedded text and never establishes trust. Always verify the recipient independently before paying.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // 3. Planned Features (Not Yet Implemented)
        item {
            SectionHeader(
                title = "Planned Features (Not Yet Implemented)",
                subtitle = "Preview tools scheduled for upcoming PaySathi phases",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FeatureShortcutTile(
                        title = "Pay Guard",
                        subtitle = "Pre-payment pressure check",
                        badgeText = "Planned",
                        icon = Icons.Rounded.Shield,
                        iconTint = semantic.tealText,
                        iconBackground = semantic.tealContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.PAY_GUARD) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "AI Scam Detector",
                        subtitle = "Analyze SMS & links",
                        badgeText = "Planned",
                        icon = Icons.Rounded.Psychology,
                        iconTint = semantic.navyText,
                        iconBackground = semantic.navyContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.AI_SCAM_DETECTOR) },
                        modifier = Modifier.weight(1f),
                    )
                }
                FeatureShortcutTile(
                    title = "Scam Awareness",
                    subtitle = "Practice identifying common digital payment scams with safe examples",
                    badgeText = "Planned",
                    icon = Icons.Rounded.School,
                    iconTint = semantic.navyText,
                    iconBackground = semantic.navyContainer,
                    onClick = { onOpenPlaceholderFeature(PlaceholderFeature.SCAM_AWARENESS) },
                )
            }
        }

        // 4. Indian Cybercrime Reporting & Bank Support Distinction
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = semantic.alertContainer),
                border = BorderStroke(1.dp, semantic.alertBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CrisisAlert,
                            contentDescription = null,
                            tint = semantic.alertContent,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "Cybercrime & Fraud Reporting (India)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = semantic.alertContent,
                        )
                    }

                    Text(
                        text = "• Emergency Helpline (1930): Call India's National Cybercrime Helpline immediately during the golden hour to request a hold on suspected fraudulent transfers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.alertContent,
                    )
                    Text(
                        text = "• National Cybercrime Portal (cybercrime.gov.in): File a formal online financial fraud report with transaction UTR/reference details.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.alertContent,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = semantic.alertContent,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = "Bank / Payment App Support: Also contact your bank or UPI provider through their official in-app support or the number printed on your debit card to freeze accounts and raise a dispute.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.alertContent,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { openDialer(context, "1930") },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AlertRed,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call 1930", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { openWebsite(context, "https://cybercrime.gov.in") },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, semantic.alertBorder),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = semantic.alertContent,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("cybercrime.gov.in", fontWeight = FontWeight.Bold, color = semantic.alertContent)
                        }
                    }

                    Button(
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.EMERGENCY_KIT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyPrimary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text("Open Emergency Security Kit", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun StatusCapabilityLine(text: String) {
    val semantic = MaterialTheme.paySathiColors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = semantic.safeContent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = semantic.safeContent,
        )
    }
}

@Composable
private fun SecurityInfoTipCard(
    title: String,
    body: String,
) {
    val semantic = MaterialTheme.paySathiColors
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = semantic.navyContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = semantic.navyText,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun openDialer(context: Context, phoneNumber: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // Gracefully ignore if no dialer app is present (e.g. tablets/emulators)
    }
}

private fun openWebsite(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // Gracefully ignore if no browser app is present
    }
}
