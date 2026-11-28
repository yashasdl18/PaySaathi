package com.paysaathi.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.paysaathi.app.BuildConfig
import com.paysaathi.app.data.notifications.SystemNotificationHelper
import com.paysaathi.app.data.repository.DemoSampleGenerationMode
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.TextScaleMode
import com.paysaathi.app.domain.model.ThemeMode
import com.paysaathi.app.ui.components.SectionHeader
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

private enum class PendingDemoAction {
    CLEAR_TRANSACTIONS,
    CLEAR_REAL_UPI_LOGS,
    CLEAR_NOTIFICATIONS,
    RESET_PREFERENCES,
    RESET_ALL_DEMO,
    GENERATE_SAMPLES,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeModeChange: (ThemeMode) -> Unit,
    onTextScaleModeChange: (TextScaleMode) -> Unit,
    onPaymentNotificationsChange: (Boolean) -> Unit,
    onHighRiskAlertsChange: (Boolean) -> Unit,
    onSystemNotificationsChange: (Boolean) -> Unit,
    onSecurityPreCheckTipsChange: (Boolean) -> Unit,
    onHapticFeedbackChange: (Boolean) -> Unit,
    onOpenAbout: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDemoActionInProgress: Boolean = false,
    demoActionMessage: String? = null,
    demoTransactionCount: Int = 0,
    notificationCount: Int = 0,
    realAttemptCount: Int = 0,
    onClearDemoTransactions: () -> Unit = {},
    onClearNotifications: () -> Unit = {},
    onResetPreferences: () -> Unit = {},
    onResetAllDemoData: () -> Unit = {},
    onGenerateSampleTransactions: (DemoSampleGenerationMode) -> Unit = {},
    onClearRealUpiLogs: () -> Unit = {},
) {
    val context = LocalContext.current
    val semantic = MaterialTheme.paySathiColors
    var showLogoutDialog by remember { mutableStateOf(false) }
    var permissionInfoMessage by remember { mutableStateOf<String?>(null) }
    var selectedGenerationMode by remember { mutableStateOf(DemoSampleGenerationMode.SMALL_SAMPLE_SET) }
    var pendingDemoAction by remember { mutableStateOf<PendingDemoAction?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionInfoMessage = null
            SystemNotificationHelper.ensureChannel(context)
            onSystemNotificationsChange(true)
        } else {
            onSystemNotificationsChange(false)
            permissionInfoMessage =
                "System notification permission was not granted. In-app notifications in PaySathi remain active."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Appearance & Accessibility
            item {
                SectionHeader(
                    title = "Appearance",
                    subtitle = "Saved across restarts",
                )
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Theme Mode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = settings.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onThemeModeChange(mode) },
                                    label = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyPrimary,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "Reading Text Size",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                TextScaleMode.NORMAL to "Normal",
                                TextScaleMode.LARGE to "Large",
                                TextScaleMode.EXTRA_LARGE to "Extra Large",
                            ).forEach { (scaleMode, label) ->
                                val selected = settings.textScaleMode == scaleMode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onTextScaleModeChange(scaleMode) },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TealAccent,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // 2. Notification Preferences
            item {
                SectionHeader(
                    title = "Notifications",
                    subtitle = "Control local demo alerts and warnings",
                )
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Simulated Payment Alerts",
                            subtitle = "Save in-app notification on demo payment completion or failure",
                            checked = settings.paymentNotificationsEnabled,
                            onCheckedChange = onPaymentNotificationsChange,
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Shield,
                            title = "High-Risk QR Alerts",
                            subtitle = "Save in-app alert when offline checks detect high-risk QR signs",
                            checked = settings.highRiskAlertsEnabled,
                            onCheckedChange = onHighRiskAlertsChange,
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Android System Notifications",
                            subtitle = "Optional device notification bar alerts when OS permission is granted",
                            checked = settings.systemNotificationsEnabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    permissionInfoMessage = null
                                    onSystemNotificationsChange(false)
                                } else if (
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !SystemNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notificationPermissionLauncher.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                } else {
                                    permissionInfoMessage = null
                                    SystemNotificationHelper.ensureChannel(context)
                                    onSystemNotificationsChange(true)
                                }
                            },
                        )
                    }
                }

                if (permissionInfoMessage != null) {
                    Spacer(modifier = Modifier.padding(top = 8.dp))
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                        border = BorderStroke(1.dp, semantic.cautionBorder),
                    ) {
                        Text(
                            text = permissionInfoMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.cautionContent,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // 3. Security & Haptic Preferences
            item {
                SectionHeader(
                    title = "Safety & Feedback",
                    subtitle = "Pre-payment reminders and tactile feedback",
                )
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Shield,
                            title = "Pre-Payment Safety Reminders",
                            subtitle = "Show verification checklist hints on UPI QR payment preview",
                            checked = settings.showSecurityPreCheckTips,
                            onCheckedChange = onSecurityPreCheckTipsChange,
                        )
                        HorizontalDivider()
                        SettingsSwitchRow(
                            icon = Icons.Rounded.Palette,
                            title = "Haptic Feedback",
                            subtitle = "Subtle vibration feedback when scanning QRs or completing demo steps",
                            checked = settings.hapticFeedbackEnabled,
                            onCheckedChange = onHapticFeedbackChange,
                        )
                    }
                }
            }

            // 4. Demo Management Center & Sample Transaction Generator
            item {
                SectionHeader(
                    title = "Demo Management Center",
                    subtitle = "Manage offline simulated records and sample data",
                )
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Science,
                                    contentDescription = null,
                                    tint = semantic.tealText,
                                )
                                Text(
                                    text = "Simulation Environment",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = semantic.tealContainer,
                            ) {
                                Text(
                                    text = "DEMO MODE ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.tealText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Text(
                            text = "Simulated payments, charts, and demo exports run locally on your device for learning. Choosing 'Pay Using UPI App' opens an external UPI app via Android Intent. Resetting demo data affects only simulated DEMO records and leaves your account and real UPI initiation logs intact.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (demoActionMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.safeContainer,
                                border = BorderStroke(1.dp, semantic.safeBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = demoActionMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semantic.safeContent,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        HorizontalDivider()

                        // Sample Transaction Generator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = semantic.navyText,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Demo Transaction Generator",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = "Optional utility to populate clearly-marked DEMO records for exploring Insights, Charts, Filters, and CSV Export.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DemoSampleGenerationMode.entries.forEach { mode ->
                                val selected = selectedGenerationMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedGenerationMode = mode },
                                    enabled = !isDemoActionInProgress,
                                    label = {
                                        Text(
                                            text = mode.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = TealAccent,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }

                        Text(
                            text = selectedGenerationMode.description,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Button(
                            onClick = { pendingDemoAction = PendingDemoAction.GENERATE_SAMPLES },
                            enabled = !isDemoActionInProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyPrimary,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isDemoActionInProgress) "Processing..." else "Generate Sample Demo Transactions",
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        HorizontalDivider()

                        Text(
                            text = "Demo Data Cleanup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        DemoActionRowButton(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Reset Demo Transaction History",
                            subtitle = "$demoTransactionCount simulated record(s) currently stored",
                            enabled = !isDemoActionInProgress,
                            onClick = { pendingDemoAction = PendingDemoAction.CLEAR_TRANSACTIONS },
                        )

                        DemoActionRowButton(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Clear Real UPI Initiation Logs",
                            subtitle = "$realAttemptCount external UPI initiation log(s) stored locally",
                            enabled = !isDemoActionInProgress,
                            onClick = { pendingDemoAction = PendingDemoAction.CLEAR_REAL_UPI_LOGS },
                        )

                        DemoActionRowButton(
                            icon = Icons.Rounded.NotificationsOff,
                            title = "Clear Notification History",
                            subtitle = "$notificationCount saved in-app notification(s)",
                            enabled = !isDemoActionInProgress,
                            onClick = { pendingDemoAction = PendingDemoAction.CLEAR_NOTIFICATIONS },
                        )

                        DemoActionRowButton(
                            icon = Icons.Rounded.RestartAlt,
                            title = "Reset App Preferences",
                            subtitle = "Restore default Light/System theme, Normal text size & alert settings",
                            enabled = !isDemoActionInProgress,
                            onClick = { pendingDemoAction = PendingDemoAction.RESET_PREFERENCES },
                        )

                        OutlinedButton(
                            onClick = { pendingDemoAction = PendingDemoAction.RESET_ALL_DEMO },
                            enabled = !isDemoActionInProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.25.dp, semantic.alertBorder),
                        ) {
                            Text(
                                text = "Reset All Demo Data",
                                fontWeight = FontWeight.Bold,
                                color = semantic.alertContent,
                            )
                        }
                    }
                }
            }

            // 5. Privacy & App Information
            item {
                SectionHeader(
                    title = "Privacy & App Info",
                )
                Spacer(modifier = Modifier.padding(top = 8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = semantic.tealText,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Local-Only Storage & Privacy",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Your profile, simulated demo transactions, notifications, and settings are saved only on your device using Room and Jetpack DataStore with Android Keystore session protection. PaySathi never asks for UPI PINs or bank passwords.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "App Version",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "PaySathi v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                        HorizontalDivider()

                        Surface(
                            onClick = onOpenAbout,
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "About PaySathi & Disclaimers",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 6. Logout Action
            item {
                Button(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlertRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logout", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.padding(bottom = 12.dp))
            }
        }
    }

    pendingDemoAction?.let { action ->
        val (title, body, confirmLabel, isDestructive) = when (action) {
            PendingDemoAction.CLEAR_TRANSACTIONS -> QuadDemoDialog(
                title = "Reset Demo Transaction History?",
                body = "This removes all simulated demo transactions from this device. Your user account, login session, real UPI initiation logs, notifications, and preferences remain untouched.",
                confirmLabel = "Reset Transactions",
                isDestructive = true,
            )
            PendingDemoAction.CLEAR_REAL_UPI_LOGS -> QuadDemoDialog(
                title = "Clear Real UPI Initiation Logs?",
                body = "This removes local initiation logs for external UPI app launches from this device. It does not affect your actual bank or UPI app transaction history.",
                confirmLabel = "Clear Logs",
                isDestructive = true,
            )
            PendingDemoAction.CLEAR_NOTIFICATIONS -> QuadDemoDialog(
                title = "Clear Notification History?",
                body = "This removes all saved in-app notifications on this device. Your demo transactions and user account remain untouched.",
                confirmLabel = "Clear Notifications",
                isDestructive = true,
            )
            PendingDemoAction.RESET_PREFERENCES -> QuadDemoDialog(
                title = "Reset App Preferences?",
                body = "This restores theme, text size, notification toggles, and safety tip preferences back to their defaults.",
                confirmLabel = "Reset Preferences",
                isDestructive = false,
            )
            PendingDemoAction.RESET_ALL_DEMO -> QuadDemoDialog(
                title = "Reset All Demo Data?",
                body = "This clears simulated demo transactions, clears in-app notifications, and resets app preferences. Your registered user account, active login session, and real UPI initiation logs are preserved.",
                confirmLabel = "Reset All Demo Data",
                isDestructive = true,
            )
            PendingDemoAction.GENERATE_SAMPLES -> QuadDemoDialog(
                title = "Generate Sample Demo Transactions?",
                body = "Adds clearly-marked DEMO records (${selectedGenerationMode.label}) locally for analytics, filters, and export testing. No real money or external UPI calls are involved.",
                confirmLabel = "Generate Samples",
                isDestructive = false,
            )
        }

        AlertDialog(
            onDismissRequest = { pendingDemoAction = null },
            title = { Text(title, fontWeight = FontWeight.Bold) },
            text = { Text(body) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDemoAction = null
                        when (action) {
                            PendingDemoAction.CLEAR_TRANSACTIONS -> onClearDemoTransactions()
                            PendingDemoAction.CLEAR_REAL_UPI_LOGS -> onClearRealUpiLogs()
                            PendingDemoAction.CLEAR_NOTIFICATIONS -> onClearNotifications()
                            PendingDemoAction.RESET_PREFERENCES -> onResetPreferences()
                            PendingDemoAction.RESET_ALL_DEMO -> onResetAllDemoData()
                            PendingDemoAction.GENERATE_SAMPLES -> onGenerateSampleTransactions(selectedGenerationMode)
                        }
                    },
                ) {
                    Text(
                        text = confirmLabel,
                        color = if (isDestructive) semantic.alertContent else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDemoAction = null }) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout of PaySathi?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You will be signed out of your current session on this device. Your saved account, demo history, and settings remain safe locally."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("Confirm Logout", color = AlertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}

private data class QuadDemoDialog(
    val title: String,
    val body: String,
    val confirmLabel: String,
    val isDestructive: Boolean,
)

@Composable
private fun DemoActionRowButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
