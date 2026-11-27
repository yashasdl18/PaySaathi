package com.paysaathi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.paysaathi.app.ui.components.PaySathiPrimaryButton
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.AlertRedBg
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.NavyPrimaryContainer
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.TealAccentContainer

enum class PlaceholderFeature(
    val route: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBackground: Color,
    val highlights: List<String>,
) {
    SCAN_PAY(
        route = "placeholder_scan_pay",
        title = "Scan & Pay",
        description = "Scan UPI QR codes with pre-payment safety hints before you confirm any transfer.",
        icon = Icons.Rounded.QrCodeScanner,
        iconTint = NavyPrimary,
        iconBackground = NavyPrimaryContainer,
        highlights = listOf(
            "Camera QR code reader for standard UPI links",
            "Clear payee name and UPI handle preview",
            "Safety confirmation before launching any payment",
        ),
    ),
    SEND_MONEY(
        route = "placeholder_send_money",
        title = "Send Money",
        description = "Guided, senior-friendly step-by-step flow for sending money safely.",
        icon = Icons.Rounded.Send,
        iconTint = TealAccent,
        iconBackground = TealAccentContainer,
        highlights = listOf(
            "Large, high-contrast amount and payee review",
            "Clear reminders never to enter UPI PIN to receive funds",
            "Guided demo practice without risking real money",
        ),
    ),
    PAY_GUARD(
        route = "placeholder_pay_guard",
        title = "Pay Guard",
        description = "Pre-payment safety checklist and pressure detector to help you pause before paying unknown contacts.",
        icon = Icons.Rounded.Shield,
        iconTint = TealAccent,
        iconBackground = TealAccentContainer,
        highlights = listOf(
            "Step-by-step caller urgency & pressure checks",
            "Clear red/amber/green guidance before paying",
            "Easy pause-and-verify prompts for family check-ins",
        ),
    ),
    AI_SCAM_DETECTOR(
        route = "placeholder_ai_scam_detector",
        title = "AI Scam Detector",
        description = "Check suspicious payment messages, SMS alerts, or WhatsApp forwards in plain, simple language.",
        icon = Icons.Rounded.Psychology,
        iconTint = NavyPrimary,
        iconBackground = NavyPrimaryContainer,
        highlights = listOf(
            "Plain-language breakdown of suspicious messages",
            "Highlights fake urgency, KYC threats, and prize lures",
            "Actionable next steps without technical jargon",
        ),
    ),
    SCAM_AWARENESS(
        route = "placeholder_scam_awareness",
        title = "Scam Awareness",
        description = "Interactive lessons and practice scenarios to recognize common digital payment frauds safely.",
        icon = Icons.Rounded.School,
        iconTint = NavyPrimary,
        iconBackground = NavyPrimaryContainer,
        highlights = listOf(
            "Practice scenarios using safe demo simulations",
            "Common QR, refund, and KYC impersonation examples",
            "Confidence-building quizzes for everyday UPI safety",
        ),
    ),
    EMERGENCY_KIT(
        route = "placeholder_emergency_kit",
        title = "Emergency Security Kit",
        description = "Immediate step-by-step guidance if you suspect a payment scam, including 1930 Cybercrime Helpline details.",
        icon = Icons.Rounded.CrisisAlert,
        iconTint = AlertRed,
        iconBackground = AlertRedBg,
        highlights = listOf(
            "Fast 7-step response checklist after suspected fraud",
            "National Cybercrime Helpline 1930 & cybercrime.gov.in info",
            "Bank freeze & complaint reference checklist",
        ),
    ),
    NOTIFICATIONS(
        route = "placeholder_notifications",
        title = "Notifications",
        description = "Your PaySathi safety updates, security reminders, and awareness notices will appear here.",
        icon = Icons.Rounded.NotificationsNone,
        iconTint = NavyPrimary,
        iconBackground = NavyPrimaryContainer,
        highlights = listOf(
            "Safety checklist reminders inside PaySathi",
            "Scam awareness updates and learning tips",
            "No noisy promotional spam",
        ),
    ),
    SETTINGS(
        route = "placeholder_settings",
        title = "Settings",
        description = "Language preferences, text size accessibility, and app preferences will be available here.",
        icon = Icons.Rounded.Settings,
        iconTint = NavyPrimary,
        iconBackground = NavyPrimaryContainer,
        highlights = listOf(
            "Larger text & high-contrast accessibility controls",
            "Preferred language selection",
            "Session and local preference controls",
        ),
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReusablePlaceholderFeatureScreen(
    feature: PlaceholderFeature,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(feature.title, fontWeight = FontWeight.Bold) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = feature.iconBackground,
                        modifier = Modifier.size(76.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = feature.icon,
                                contentDescription = feature.title,
                                tint = feature.iconTint,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TealAccentContainer,
                    ) {
                        Text(
                            text = "Coming Soon",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TealAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }

                    Text(
                        text = feature.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = feature.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Planned in Upcoming Update",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    feature.highlights.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = TealAccent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp),
                            )
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            PaySathiPrimaryButton(
                text = "Go Back",
                onClick = onBack,
            )
        }
    }
}
