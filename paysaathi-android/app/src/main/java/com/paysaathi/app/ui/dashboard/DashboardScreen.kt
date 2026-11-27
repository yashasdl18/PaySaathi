package com.paysaathi.app.ui.dashboard

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.R
import com.paysaathi.app.domain.model.LanguageOption
import com.paysaathi.app.ui.components.SaathiVoiceAssistantBar
import com.paysaathi.app.ui.components.SeniorActionCard
import com.paysaathi.app.ui.components.VerdictBadge
import com.paysaathi.app.ui.navigation.PaySaathiRoute
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.AlertRedBg
import com.paysaathi.app.ui.theme.AlertRedBgDark
import com.paysaathi.app.ui.theme.AlertRedBorder
import com.paysaathi.app.ui.theme.CautionAmberBg
import com.paysaathi.app.ui.theme.CautionAmberBgDark
import com.paysaathi.app.ui.theme.CautionAmberBorder
import com.paysaathi.app.ui.theme.SafeEmerald
import com.paysaathi.app.ui.theme.SafeEmeraldBg
import com.paysaathi.app.ui.theme.SafeEmeraldBgDark
import com.paysaathi.app.ui.theme.SafeEmeraldBorder
import com.paysaathi.app.ui.theme.TrustBlueContainer
import com.paysaathi.app.ui.theme.TrustBlueContainerDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onSelectLanguage: (LanguageOption) -> Unit,
    onCycleTextScale: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleGuidedEmergency: (Boolean) -> Unit,
    onOpenSaathiAssistant: () -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onNavigate: (PaySaathiRoute) -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme() || state.darkModeEnabled
    val unreadCount = state.notifications.count { it.isUnread }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onCycleTextScale,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatSize,
                            contentDescription = "Change text size",
                        )
                    }
                    IconButton(
                        onClick = onToggleDarkMode,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contrast,
                            contentDescription = "Toggle dark mode",
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(PaySaathiRoute.Settings) },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings and security",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. GUIDED EMERGENCY MODE (If user suspects they were scammed, simplify UI immediately)
            item {
                AnimatedVisibility(visible = state.guidedEmergencyMode) {
                    GuidedEmergencyFocusPanel(
                        onCall1930 = {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")))
                        },
                        onOpenPortal = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in"))
                            )
                        },
                        onOpenSafetyKit = { onNavigate(PaySaathiRoute.SafetyKit) },
                        onExitEmergencyMode = { onToggleGuidedEmergency(false) },
                    )
                }
            }

            // 2. PERSONALIZED WELCOME + PROFILE + SECURITY STATUS + LANGUAGE SWITCHER
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${stringResource(R.string.welcome_prefix)}, ${state.securityOverview.userName}",
                                    style = MaterialTheme.typography.headlineMedium,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.dashboard_subtitle),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) SafeEmeraldBgDark else SafeEmeraldBg,
                                border = BorderStroke(1.dp, SafeEmeraldBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = SafeEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (state.securityOverview.biometricLockEnabled) "Lock On" else "Unlocked",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFA7F3D0) else SafeEmerald,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Accessible 3-Language Selector (English / Hindi / Kannada)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            LanguageOption.entries.forEachIndexed { idx, lang ->
                                SegmentedButton(
                                    selected = state.language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = LanguageOption.entries.size,
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text(
                                        text = lang.nativeLabel,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. LARGE SAATHI VOICE ASSISTANT BAR (Always visible near top)
            item {
                SaathiVoiceAssistantBar(
                    buttonLabel = stringResource(R.string.ask_saathi),
                    hintText = stringResource(R.string.saathi_hint),
                    isListening = state.saathiListening,
                    onClick = onOpenSaathiAssistant,
                )
            }

            // 4. IMMEDIATE PRIMARY ACTIONS (Zero excessive scrolling needed)
            item {
                Text(
                    text = "Quick Safety & Payments",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SeniorActionCard(
                            title = stringResource(R.string.scan_pay),
                            subtitle = stringResource(R.string.scan_pay_sub),
                            icon = Icons.Rounded.QrCodeScanner,
                            containerColor = if (isDark) TrustBlueContainerDark else TrustBlueContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            iconBackgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            onClick = { onNavigate(PaySaathiRoute.ScanPay) },
                            modifier = Modifier.weight(1f),
                        )
                        SeniorActionCard(
                            title = stringResource(R.string.check_safety),
                            subtitle = stringResource(R.string.check_safety_sub),
                            icon = Icons.Rounded.Shield,
                            containerColor = if (isDark) SafeEmeraldBgDark else SafeEmeraldBg,
                            contentColor = if (isDark) Color(0xFFA7F3D0) else SafeEmerald,
                            iconBackgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            onClick = { onNavigate(PaySaathiRoute.PayGuard) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SeniorActionCard(
                            title = stringResource(R.string.send_money),
                            subtitle = stringResource(R.string.send_money_sub),
                            icon = Icons.Rounded.Send,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { onNavigate(PaySaathiRoute.SendMoney) },
                            modifier = Modifier.weight(1f),
                        )
                        SeniorActionCard(
                            title = stringResource(R.string.explain_message),
                            subtitle = stringResource(R.string.explain_message_sub),
                            icon = Icons.Rounded.Message,
                            containerColor = if (isDark) CautionAmberBgDark else CautionAmberBg,
                            contentColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                            iconBackgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            onClick = { onNavigate(PaySaathiRoute.MessageExplainer) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 5. SECURITY OVERVIEW + DIGITAL SAFETY SCORE + FAMILY SAFETY CIRCLE
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.digital_safety_score),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = "${state.securityOverview.digitalSafetyScore}/100",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        LinearProgressIndicator(
                            progress = { state.securityOverview.digitalSafetyScore / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp),
                            color = SafeEmerald,
                        )

                        Text(
                            text = "Educational readiness score (${state.securityOverview.completedTrainingModules}/${state.securityOverview.totalTrainingModules} Scam Gym modules). Does not guarantee payment safety.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${state.securityOverview.maskedBankSummary} (Demo)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { onNavigate(PaySaathiRoute.FamilySafetyCircle) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.FamilyRestroom, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.family_circle)}: ${state.securityOverview.familyCircleMemberName ?: "Not set"}",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // 6. SECONDARY SAFETY & LEARNING MODULES
            item {
                Text(
                    text = "Training, Reporting & Recovery",
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SeniorActionCard(
                            title = stringResource(R.string.scam_awareness),
                            subtitle = stringResource(R.string.scam_awareness_sub),
                            icon = Icons.Rounded.School,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { onNavigate(PaySaathiRoute.ScamGym) },
                            modifier = Modifier.weight(1f),
                        )
                        SeniorActionCard(
                            title = stringResource(R.string.fraud_reporting),
                            subtitle = stringResource(R.string.fraud_reporting_sub),
                            icon = Icons.Rounded.Flag,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { onNavigate(PaySaathiRoute.FraudReputation) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SeniorActionCard(
                            title = stringResource(R.string.safety_kit),
                            subtitle = stringResource(R.string.safety_kit_sub),
                            icon = Icons.Rounded.HealthAndSafety,
                            containerColor = if (isDark) AlertRedBgDark else AlertRedBg,
                            contentColor = if (isDark) Color(0xFFFECACA) else AlertRed,
                            iconBackgroundColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            onClick = { onNavigate(PaySaathiRoute.SafetyKit) },
                            modifier = Modifier.weight(1f),
                        )
                        SeniorActionCard(
                            title = stringResource(R.string.scam_radar),
                            subtitle = "Active India scam trends",
                            icon = Icons.Rounded.Radar,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            iconBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                            onClick = { onNavigate(PaySaathiRoute.ScamRadar) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 7. EMERGENCY HELP & GUIDED EMERGENCY MODE BUTTON
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) AlertRedBgDark else AlertRedBg,
                    ),
                    border = BorderStroke(1.dp, AlertRedBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CrisisAlert,
                                contentDescription = null,
                                tint = AlertRed,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.emergency_help),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isDark) Color(0xFFFECACA) else AlertRed,
                            )
                        }
                        Text(
                            text = "Lost money or shared an OTP? Dial 1930 immediately or activate Guided Emergency Mode.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"))
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AlertRed),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp),
                            ) {
                                Icon(Icons.Rounded.PhoneInTalk, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call 1930", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://cybercrime.gov.in"),
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp),
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Portal", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { onToggleGuidedEmergency(true) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.guided_emergency_mode),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // 8. NOTIFICATIONS + SCAM ALERT RADAR PREVIEW
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Notifications ($unreadCount new)",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            if (unreadCount > 0) {
                                OutlinedButton(onClick = onMarkNotificationsRead) {
                                    Text("Mark Read")
                                }
                            }
                        }
                        state.notifications.forEach { notif ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 9. RECENT TRANSACTIONS (Demo Ledger)
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Recent Transactions (Demo)",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            OutlinedButton(onClick = { onNavigate(PaySaathiRoute.PaymentHistory) }) {
                                Text("View All")
                            }
                        }
                        state.recentTransactions.forEach { tx ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = tx.recipientName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "₹${tx.amountInr}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${tx.maskedUpiId} · ${tx.status}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    VerdictBadge(verdict = tx.verdict)
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            // 10. RECENT SAFETY CHECKS
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Recent Safety Checks",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        state.recentSafetyChecks.forEach { check ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = check.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    VerdictBadge(verdict = check.verdict)
                                }
                                Text(
                                    text = "${check.channel} · ${check.timestampLabel} — ${check.summary}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            // 11. HONEST SAFETY DISCLAIMER FOOTER
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) TrustBlueContainerDark else TrustBlueContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.safety_promise),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun GuidedEmergencyFocusPanel(
    onCall1930: () -> Unit,
    onOpenPortal: () -> Unit,
    onOpenSafetyKit: () -> Unit,
    onExitEmergencyMode: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = AlertRed),
        border = BorderStroke(2.dp, CautionAmberBorder),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "GUIDED EMERGENCY RECOVERY MODE",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = "1. Hang up immediately.\n2. Do not share any OTP or UPI PIN.\n3. Call your bank's card helpline.\n4. Dial 1930 or open cybercrime.gov.in right now.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
            Button(
                onClick = onCall1930,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = AlertRed,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("CALL HELPLINE 1930 NOW", fontWeight = FontWeight.ExtraBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenPortal,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("cybercrime.gov.in", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenSafetyKit,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    border = BorderStroke(1.dp, Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("7-Step Kit", fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onExitEmergencyMode,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Exit Emergency Focus")
            }
        }
    }
}
