package com.paysaathi.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.ui.components.FeatureShortcutTile
import com.paysaathi.app.ui.components.QuickActionTile
import com.paysaathi.app.ui.components.SectionHeader
import com.paysaathi.app.ui.components.SecurityOverviewCard
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.AlertRedBg
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.NavyPrimaryContainer
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.TealAccentContainer
import java.util.Calendar

fun greetingPrefixForHour(hourOfDay: Int): String = when (hourOfDay) {
    in 5..11 -> "Good Morning"
    in 12..16 -> "Good Afternoon"
    else -> "Good Evening"
}

@Composable
fun HomeDashboardScreen(
    userName: String,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onViewSecurityCenter: () -> Unit,
    onHistoryShortcutClick: () -> Unit,
    onOpenPlaceholderFeature: (PlaceholderFeature) -> Unit,
    modifier: Modifier = Modifier,
    currentHourOfDay: Int = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
) {
    val displayName = userName.trim().ifEmpty { "User" }
    val greetingPrefix = remember(currentHourOfDay) { greetingPrefixForHour(currentHourOfDay) }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        contentVisible = true
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Personalized Time-Adaptive Header + Notifications + Profile
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$greetingPrefix, $displayName!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Your Digital Payments Safety Companion",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp,
                    ) {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Open Profile",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
        }

        // Security Overview Card
        item {
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(),
            ) {
                SecurityOverviewCard(
                    onViewSecurityCenter = onViewSecurityCenter,
                )
            }
        }

        // Quick Actions (2x2 grid for responsive readability on smaller screens)
        item {
            SectionHeader(
                title = "Quick Actions",
                subtitle = "Start a guided payment preview or check safety",
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        title = "Scan & Pay",
                        subtitle = "UPI QR preview",
                        icon = Icons.Rounded.QrCodeScanner,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = NavyPrimaryContainer,
                        iconTint = NavyPrimary,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.SCAN_PAY) },
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        title = "Send Money",
                        subtitle = "Guided transfer",
                        icon = Icons.Rounded.Send,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = TealAccentContainer,
                        iconTint = TealAccent,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.SEND_MONEY) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        title = "Transaction History",
                        subtitle = "Activity & logs",
                        icon = Icons.Rounded.History,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = NavyPrimaryContainer,
                        iconTint = NavyPrimary,
                        onClick = onHistoryShortcutClick,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        title = "Pay Guard",
                        subtitle = "Safety checklist",
                        icon = Icons.Rounded.Shield,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = TealAccentContainer,
                        iconTint = TealAccent,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.PAY_GUARD) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Organized Feature Shortcuts (6 items)
        item {
            SectionHeader(
                title = "Safety & Feature Shortcuts",
                subtitle = "Explore upcoming PaySathi protection tools",
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FeatureShortcutTile(
                        title = "QR Scan & Pay",
                        subtitle = "Check QR payees safely",
                        badgeText = "Soon",
                        icon = Icons.Rounded.QrCodeScanner,
                        iconTint = NavyPrimary,
                        iconBackground = NavyPrimaryContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.SCAN_PAY) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "Pay Guard",
                        subtitle = "Pre-payment safety check",
                        badgeText = "Soon",
                        icon = Icons.Rounded.Shield,
                        iconTint = TealAccent,
                        iconBackground = TealAccentContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.PAY_GUARD) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FeatureShortcutTile(
                        title = "AI Scam Detector",
                        subtitle = "Explain suspicious SMS",
                        badgeText = "Soon",
                        icon = Icons.Rounded.Psychology,
                        iconTint = NavyPrimary,
                        iconBackground = NavyPrimaryContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.AI_SCAM_DETECTOR) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "Scam Awareness",
                        subtitle = "Learn fraud patterns",
                        badgeText = "Soon",
                        icon = Icons.Rounded.School,
                        iconTint = TealAccent,
                        iconBackground = TealAccentContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.SCAM_AWARENESS) },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FeatureShortcutTile(
                        title = "Emergency Security Kit",
                        subtitle = "1930 helpline & urgent steps",
                        badgeText = "Soon",
                        icon = Icons.Rounded.CrisisAlert,
                        containerColor = AlertRedBg,
                        iconTint = AlertRed,
                        iconBackground = Color.White,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.EMERGENCY_KIT) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "Transaction History",
                        subtitle = "View recent activity",
                        icon = Icons.Rounded.History,
                        iconTint = NavyPrimary,
                        iconBackground = NavyPrimaryContainer,
                        onClick = onHistoryShortcutClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
