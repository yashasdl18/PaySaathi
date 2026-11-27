package com.paysaathi.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.paysaathi.app.ui.components.ComingNextUpdateDialog
import com.paysaathi.app.ui.components.DashboardShortcutCard
import com.paysaathi.app.ui.components.SecurityProtectedCard
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.AlertRedBg
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.NavyPrimaryContainer
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.TealAccentContainer

@Composable
fun HomeDashboardScreen(
    userName: String,
    onProfileClick: () -> Unit,
    onHistoryShortcutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var comingSoonFeature by remember { mutableStateOf<String?>(null) }

    val greetingName = userName.trim().ifEmpty { "User" }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Greeting + Profile Icon
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hello, $greetingName!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Your Digital Payments Safety Companion",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onProfileClick,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Open Profile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }

        // Security Status Card
        item {
            SecurityProtectedCard()
        }

        // Primary Payment Actions (UI Placeholders for Phase 2)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { comingSoonFeature = "Scan & Pay" },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 60.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan & Pay", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { comingSoonFeature = "Send Money" },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 60.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TealAccent,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Money", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Shortcuts Grid
        item {
            Text(
                text = "Safety & Quick Shortcuts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DashboardShortcutCard(
                        title = "Transaction History",
                        subtitle = "View recent activity",
                        icon = Icons.Rounded.History,
                        onClick = onHistoryShortcutClick,
                        modifier = Modifier.weight(1f),
                    )
                    DashboardShortcutCard(
                        title = "Pay Guard",
                        subtitle = "Pre-payment safety check",
                        icon = Icons.Rounded.Shield,
                        iconTint = TealAccent,
                        iconBackground = TealAccentContainer,
                        onClick = { comingSoonFeature = "Pay Guard" },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DashboardShortcutCard(
                        title = "AI Scam Detector",
                        subtitle = "Explain SMS & messages",
                        icon = Icons.Rounded.Psychology,
                        iconTint = NavyPrimary,
                        iconBackground = NavyPrimaryContainer,
                        onClick = { comingSoonFeature = "AI Scam Detector" },
                        modifier = Modifier.weight(1f),
                    )
                    DashboardShortcutCard(
                        title = "Scam Awareness",
                        subtitle = "Learn common frauds",
                        icon = Icons.Rounded.School,
                        onClick = { comingSoonFeature = "Scam Awareness" },
                        modifier = Modifier.weight(1f),
                    )
                }

                DashboardShortcutCard(
                    title = "Emergency Security Kit",
                    subtitle = "Urgent steps & 1930 cybercrime helpline guidance",
                    icon = Icons.Rounded.CrisisAlert,
                    containerColor = AlertRedBg,
                    iconTint = AlertRed,
                    iconBackground = Color.White,
                    onClick = { comingSoonFeature = "Emergency Security Kit" },
                )
            }
        }
    }

    ComingNextUpdateDialog(
        featureName = comingSoonFeature,
        onDismiss = { comingSoonFeature = null },
    )
}
