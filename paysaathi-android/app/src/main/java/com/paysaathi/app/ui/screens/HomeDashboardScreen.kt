package com.paysaathi.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paysaathi.app.R
import com.paysaathi.app.domain.model.DashboardTransactionStats
import com.paysaathi.app.domain.model.RealPaymentAttempt
import com.paysaathi.app.domain.model.SimulatedTransaction
import com.paysaathi.app.domain.model.SimulatedTransactionStatus
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.ui.components.FeatureShortcutTile
import com.paysaathi.app.ui.components.QuickActionTile
import com.paysaathi.app.ui.components.SectionHeader
import com.paysaathi.app.ui.components.SecurityOverviewCard
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.NavySecondary
import com.paysaathi.app.ui.theme.SafeEmerald
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors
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
    onOpenQrScanner: () -> Unit,
    onOpenPlaceholderFeature: (PlaceholderFeature) -> Unit,
    modifier: Modifier = Modifier,
    dashboardStats: DashboardTransactionStats = DashboardTransactionStats(),
    unreadNotificationCount: Int = 0,
    onTransactionClick: (String) -> Unit = {},
    currentHourOfDay: Int = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) },
    onOpenInsights: () -> Unit = {},
    interruptedRealAttempts: List<RealPaymentAttempt> = emptyList(),
    onOpenInterruptedAttempt: (String) -> Unit = {},
    onOpenRealHistory: () -> Unit = {},
    onOpenPayByUpiId: () -> Unit = {},
    onOpenReceiveMoney: () -> Unit = {},
) {
    val displayName = userName.trim().ifEmpty { "User" }
    val greetingPrefix = remember(currentHourOfDay) { greetingPrefixForHour(currentHourOfDay) }
    val semantic = MaterialTheme.paySathiColors

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        contentVisible = true
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Prominent Welcome Header + Time-Adaptive Context + Notifications + Profile
        item {
            val tagline = stringResource(R.string.tagline)
            val subtitleText = if (displayName.equals("Yashas", ignoreCase = true)) {
                "$greetingPrefix · $tagline"
            } else {
                "$greetingPrefix, $displayName! · $tagline"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_welcome_yashas),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("home_welcome_title"),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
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
                            modifier = Modifier.size(48.dp),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadNotificationCount > 0) {
                                        Badge(
                                            containerColor = AlertRed,
                                            contentColor = Color.White,
                                        ) {
                                            Text(
                                                text = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString(),
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsNone,
                                    contentDescription = "Notifications",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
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

        // Native Compose Digital Payment Hero Showcase Card
        item {
            AnimatedVisibility(
                visible = contentVisible,
                enter = fadeIn(),
            ) {
                HomeHeroShowcaseCard()
            }
        }

        // Interrupted Real UPI Attempt Recovery Notice (only when interrupted unreviewed attempts exist)
        val unreviewedInterrupted = interruptedRealAttempts.filter { !it.hasUserObservation }
        if (unreviewedInterrupted.isNotEmpty()) {
            val latestInterrupted = unreviewedInterrupted.first()
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                    border = BorderStroke(1.5.dp, semantic.cautionBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CautionAmber,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (unreviewedInterrupted.size == 1) {
                                    "Interrupted Real UPI Attempt Detected"
                                } else {
                                    "${unreviewedInterrupted.size} Interrupted Real UPI Attempts Detected"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.cautionContent,
                            )
                        }
                        Text(
                            text = "${latestInterrupted.displayRecipientName} · ${latestInterrupted.formattedAmount} (${latestInterrupted.status.displayLabel}). Check your external UPI app or bank statement before attempting another payment.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = semantic.cautionContent,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onOpenInterruptedAttempt(latestInterrupted.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.25.dp, semantic.cautionBorder),
                            ) {
                                Text(
                                    text = "Check & Record Status",
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.cautionContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenRealHistory,
                                modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.25.dp, semantic.cautionBorder),
                            ) {
                                Text(
                                    text = "Real History",
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.cautionContent,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Safety Center Overview Card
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
                subtitle = "Scan a QR, pay by UPI ID, share your Receive QR, or explore safety tools",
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
                        iconBackground = semantic.navyContainer,
                        iconTint = semantic.navyText,
                        onClick = onOpenQrScanner,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        title = "Send Money",
                        subtitle = "Guided transfer",
                        icon = Icons.Rounded.Send,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = semantic.tealContainer,
                        iconTint = semantic.tealText,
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
                        iconBackground = semantic.navyContainer,
                        iconTint = semantic.navyText,
                        onClick = onHistoryShortcutClick,
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionTile(
                        title = "Pay Guard",
                        subtitle = "Safety checklist",
                        icon = Icons.Rounded.Shield,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = semantic.tealContainer,
                        iconTint = semantic.tealText,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.PAY_GUARD) },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Phase 13: Direct Pay by UPI ID & Receive Money QR Shortcuts
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        title = "Pay by UPI ID",
                        subtitle = "Enter UPI ID & pay",
                        icon = Icons.Rounded.AlternateEmail,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = semantic.navyContainer,
                        iconTint = semantic.navyText,
                        onClick = onOpenPayByUpiId,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_pay_by_upi_id"),
                    )
                    QuickActionTile(
                        title = "Receive Money",
                        subtitle = "My personal UPI QR",
                        icon = Icons.Rounded.QrCode2,
                        containerColor = MaterialTheme.colorScheme.surface,
                        iconBackground = semantic.tealContainer,
                        iconTint = semantic.tealText,
                        onClick = onOpenReceiveMoney,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_receive_money"),
                    )
                }
            }
        }

        // Phase 7 + Phase 9: Live Room-backed Demo Payment Summary, Recent Activity & Insights access
        item {
            SectionHeader(
                title = "Demo Payment Summary",
                subtitle = "Calculated from locally persisted simulated transactions",
                actionLabel = "View Complete History",
                onActionClick = onHistoryShortcutClick,
            )
            Spacer(modifier = Modifier.height(10.dp))

            DemoTransactionStatsSection(
                stats = dashboardStats,
                onViewAllHistory = onHistoryShortcutClick,
                onOpenInsights = onOpenInsights,
                onTransactionClick = onTransactionClick,
            )
        }

        // Organized Feature Shortcuts (6 items)
        item {
            SectionHeader(
                title = "Safety & Feature Shortcuts",
                subtitle = "Check QR payments safely and explore upcoming tools",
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
                        badgeText = "Preview",
                        icon = Icons.Rounded.QrCodeScanner,
                        iconTint = semantic.navyText,
                        iconBackground = semantic.navyContainer,
                        onClick = onOpenQrScanner,
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "Pay Guard",
                        subtitle = "Pre-payment safety check",
                        badgeText = "Soon",
                        icon = Icons.Rounded.Shield,
                        iconTint = semantic.tealText,
                        iconBackground = semantic.tealContainer,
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
                        iconTint = semantic.navyText,
                        iconBackground = semantic.navyContainer,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.AI_SCAM_DETECTOR) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "Scam Awareness",
                        subtitle = "Learn fraud patterns",
                        badgeText = "Soon",
                        icon = Icons.Rounded.School,
                        iconTint = semantic.tealText,
                        iconBackground = semantic.tealContainer,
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
                        containerColor = semantic.alertContainer,
                        iconTint = semantic.alertContent,
                        iconBackground = MaterialTheme.colorScheme.surface,
                        onClick = { onOpenPlaceholderFeature(PlaceholderFeature.EMERGENCY_KIT) },
                        modifier = Modifier.weight(1f),
                    )
                    FeatureShortcutTile(
                        title = "Transaction History",
                        subtitle = "View recent activity",
                        icon = Icons.Rounded.History,
                        iconTint = semantic.navyText,
                        iconBackground = semantic.navyContainer,
                        onClick = onHistoryShortcutClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HomeHeroShowcaseCard(
    modifier: Modifier = Modifier,
) {
    val semantic = MaterialTheme.paySathiColors
    val heroBackgroundBrush = Brush.linearGradient(
        colors = listOf(
            NavyPrimary,
            NavySecondary,
            SafeEmerald,
        ),
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_hero_showcase_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = NavyPrimary),
        border = BorderStroke(1.dp, TealAccent.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(heroBackgroundBrush),
        ) {
            val isCompactWidth = maxWidth < 340.dp

            Canvas(modifier = Modifier.matchParentSize()) {
                val glowCenter = Offset(x = size.width * 0.88f, y = size.height * 0.28f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TealAccent.copy(alpha = 0.34f),
                            Color.Transparent,
                        ),
                        center = glowCenter,
                        radius = size.maxDimension * 0.55f,
                    ),
                    center = glowCenter,
                    radius = size.maxDimension * 0.55f,
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.42f,
                    center = Offset(x = size.width * 0.92f, y = size.height * 0.78f),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.minDimension * 0.62f,
                    center = Offset(x = size.width * 0.92f, y = size.height * 0.78f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = semantic.tealContainer.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, semantic.safeBorder.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = semantic.tealText,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_hero_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.tealText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.home_hero_caption),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeroTrustChip(
                            icon = Icons.Rounded.QrCodeScanner,
                            label = "QR Verified",
                        )
                        HeroTrustChip(
                            icon = Icons.Rounded.Lock,
                            label = "UPI Handoff",
                        )
                    }
                }

                if (!isCompactWidth) {
                    HeroPaymentEmblem()
                }
            }
        }
    }
}

@Composable
private fun HeroTrustChip(
    icon: ImageVector,
    label: String,
) {
    val semantic = MaterialTheme.paySathiColors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = semantic.safeBorder,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.95f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroPaymentEmblem() {
    val semantic = MaterialTheme.paySathiColors
    Box(
        modifier = Modifier
            .size(92.dp)
            .padding(end = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(80.dp),
            shape = RoundedCornerShape(22.dp),
            color = Color.White.copy(alpha = 0.13f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(44.dp),
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-4).dp)
                .size(30.dp),
            shape = CircleShape,
            color = semantic.tealContainer,
            border = BorderStroke(2.dp, NavyPrimary),
            shadowElevation = 2.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CurrencyRupee,
                    contentDescription = null,
                    tint = semantic.tealText,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun DemoTransactionStatsSection(
    stats: DashboardTransactionStats,
    onViewAllHistory: () -> Unit,
    onOpenInsights: () -> Unit,
    onTransactionClick: (String) -> Unit,
) {
    val semantic = MaterialTheme.paySathiColors
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Successful Demo Total",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = PaymentAmountValidator.formatInr(stats.successfulTotalPaise),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = semantic.tealContainer,
                ) {
                    Text(
                        text = "DEMO ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.tealText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCountBox(
                    label = "Total",
                    count = stats.totalCount,
                    bgColor = semantic.navyContainer,
                    textColor = semantic.navyText,
                    modifier = Modifier.weight(1f),
                )
                StatCountBox(
                    label = "Successful",
                    count = stats.successCount,
                    bgColor = semantic.safeContainer,
                    textColor = semantic.safeContent,
                    modifier = Modifier.weight(1f),
                )
                StatCountBox(
                    label = "Failed",
                    count = stats.failedCount,
                    bgColor = semantic.alertContainer,
                    textColor = semantic.alertContent,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider()

            if (stats.totalCount == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.navyContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = semantic.navyText,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "No demo transactions yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Scan a UPI QR to run a safe demo payment simulation. Failed and cancelled payments never count toward totals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenInsights,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = semantic.tealText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "View Transaction Insights",
                        fontWeight = FontWeight.Bold,
                        color = semantic.tealText,
                    )
                }
            } else {
                Text(
                    text = "Recent Demo Activity",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stats.recentTransactions.forEach { txn ->
                        RecentTransactionRow(
                            transaction = txn,
                            onClick = { onTransactionClick(txn.id) },
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenInsights,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = semantic.tealText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "View Transaction Insights",
                            fontWeight = FontWeight.Bold,
                            color = semantic.tealText,
                        )
                    }

                    OutlinedButton(
                        onClick = onViewAllHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "View All History",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCountBox(
    label: String,
    count: Int,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier.semantics { contentDescription = "$count $label demo transactions" },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = textColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentTransactionRow(
    transaction: SimulatedTransaction,
    onClick: () -> Unit,
) {
    val semantic = MaterialTheme.paySathiColors
    val isSuccess = transaction.status == SimulatedTransactionStatus.SIMULATED_SUCCESS
    val statusColor = if (isSuccess) semantic.safeContent else semantic.alertContent
    val statusBg = if (isSuccess) semantic.safeContainer else semantic.alertContainer

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription =
                    "${transaction.displayRecipientName}, ${transaction.formattedAmount}, ${transaction.status.historyBadgeLabel}"
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSuccess) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.ErrorOutline
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = transaction.displayRecipientName,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = transaction.status.historyBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = transaction.formattedAmount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
