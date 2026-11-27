package com.paysaathi.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.ui.components.FeatureShortcutTile
import com.paysaathi.app.ui.components.SectionHeader
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.AlertRedBg
import com.paysaathi.app.ui.theme.AlertRedBorder
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.CautionAmberBg
import com.paysaathi.app.ui.theme.CautionAmberBorder
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.NavyPrimaryContainer
import com.paysaathi.app.ui.theme.SafeEmerald
import com.paysaathi.app.ui.theme.SafeEmeraldBg
import com.paysaathi.app.ui.theme.SafeEmeraldBorder
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.TealAccentContainer

@Composable
fun SecurityCenterScreen(
    onOpenQrScanner: () -> Unit,
    onOpenPlaceholderFeature: (PlaceholderFeature) -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    text = "Educational safety guidance, manual checks, and planned tools",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Honest Safety Center Status Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SafeEmeraldBg),
                border = BorderStroke(1.dp, SafeEmeraldBorder),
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
                                    color = SafeEmerald,
                                )
                                Text(
                                    text = "Safety Guides Available",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SafeEmerald,
                                )
                            }
                        }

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
                        color = SafeEmerald.copy(alpha = 0.92f),
                    )
                }
            }
        }

        // 1. Available Safety Guidance
        item {
            SectionHeader(
                title = "Available Safety Guidance",
                subtitle = "Educational checklists & tips available now",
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
                        "You NEVER need to enter your UPI PIN or scan a QR code to receive money.",
                        "Always verify the receiver's registered banking name independently before paying.",
                        "Hang up and verify directly if a caller pressures you to pay urgently.",
                        "Never share OTPs or install remote screen-sharing apps for customer support.",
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

        // Everyday Security Tips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecurityInfoTipCard(
                    title = "Verify Official Helplines Yourself",
                    body = "Never call support numbers found in unverified SMS or social media posts. Use your bank's official app or card helpline.",
                )
                SecurityInfoTipCard(
                    title = "Double-Check Collect Requests",
                    body = "If someone says they sent you money and asks you to 'Approve' a notification, stop — approving a collect request sends money out.",
                )
            }
        }

        // Common Scam Warning Signs
        item {
            SectionHeader(
                title = "Common Scam Warning Signs",
                subtitle = "Educational red flags to watch out for",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CautionAmberBg),
                border = BorderStroke(1.dp, CautionAmberBorder),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val warnings = listOf(
                        "Urgent 'KYC Expired / SIM Block' threats demanding instant payment.",
                        "Buyers on marketplaces asking you to scan a QR code to 'receive' advance money.",
                        "Calls claiming a relative is in trouble or a parcel is held at customs.",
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
                                color = Color(0xFF78350F),
                            )
                        }
                    }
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
                    iconTint = NavyPrimary,
                    iconBackground = NavyPrimaryContainer,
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
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TealAccentContainer,
                            ) {
                                Text(
                                    text = "Basic Offline Risk Analysis — DEMO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TealAccent,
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
                            text = "• What it cannot detect: It cannot check bank account ownership, verify legitimate vs. mule IDs, monitor phone calls, or prevent real financial scams.",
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
                        iconTint = TealAccent,
                        iconBackground = TealAccentContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.PAY_GUARD) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "AI Scam Detector",
                        subtitle = "Analyze SMS & links",
                        badgeText = "Planned",
                        icon = Icons.Rounded.Psychology,
                        iconTint = NavyPrimary,
                        iconBackground = NavyPrimaryContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.AI_SCAM_DETECTOR) },
                        modifier = Modifier.weight(1f),
                    )
                }
                FeatureShortcutTile(
                    title = "Scam Awareness",
                    subtitle = "Practice identifying common digital payment scams with safe examples",
                    badgeText = "Planned",
                    icon = Icons.Rounded.School,
                    iconTint = NavyPrimary,
                    iconBackground = NavyPrimaryContainer,
                    onClick = { onOpenPlaceholderFeature(PlaceholderFeature.SCAM_AWARENESS) },
                )
            }
        }

        // Emergency Help Shortcut
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AlertRedBg),
                border = BorderStroke(1.dp, AlertRedBorder),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CrisisAlert,
                            contentDescription = null,
                            tint = AlertRed,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "Emergency Help Shortcut",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = AlertRed,
                        )
                    }
                    Text(
                        text = "If you suspect financial fraud in India, contact your bank immediately and report on National Cybercrime Helpline 1930 or cybercrime.gov.in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF7F1D1D),
                    )
                    Button(
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.EMERGENCY_KIT) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlertRed,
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
private fun SecurityInfoTipCard(
    title: String,
    body: String,
) {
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
                color = NavyPrimaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = NavyPrimary,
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
