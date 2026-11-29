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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.paysaathi.app.BuildConfig
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.model.UserAccount
import com.paysaathi.app.domain.payment.PaymentAmountValidator
import com.paysaathi.app.domain.upi.ManualUpiPaymentValidator
import com.paysaathi.app.domain.upi.PersonalUpiProfileResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuilder
import com.paysaathi.app.domain.validation.AuthValidator
import com.paysaathi.app.ui.theme.AlertRed
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@Composable
fun ProfileScreen(
    user: UserAccount,
    isSavingProfile: Boolean = false,
    profileStatusMessage: String? = null,
    profileError: String? = null,
    onClearProfileMessages: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onEditProfile: (fullName: String, email: String, onResult: (String?) -> Unit) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAbout: (() -> Unit)? = null,
    appSettings: AppSettings = AppSettings(),
    onSavePersonalUpiDetails: (upiId: String, displayName: String, onResult: (PersonalUpiProfileResult) -> Unit) -> Unit = { _, _, cb ->
        cb(PersonalUpiProfileResult.Invalid(summaryMessage = "Personal UPI settings unavailable."))
    },
    onClearPersonalUpiDetails: () -> Unit = {},
    onOpenReceiveMoneyQr: () -> Unit = {},
) {
    val semantic = MaterialTheme.paySathiColors
    var showEditDialog by remember { mutableStateOf(false) }
    var showMyUpiDialog by remember { mutableStateOf(false) }
    var showRemoveUpiConfirmDialog by remember { mutableStateOf(false) }
    var upiFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
        }

        if (profileStatusMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.safeContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = profileStatusMessage,
                        color = semantic.safeContent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        if (profileError != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.alertContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = profileError,
                        color = semantic.alertContent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        // User Profile Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = NavyPrimary,
                        modifier = Modifier.size(76.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "User Profile Icon",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "+91 ${user.mobileNumber}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (user.createdAtMillis > 0L) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Account Created: ${PaymentAmountValidator.formatTimestamp(user.createdAtMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.tealContainer,
                        ) {
                            Text(
                                text = if (user.isDemoAccount) "Local Demo Account" else "DEMO MODE — No Real Money",
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.tealText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            onClearProfileMessages()
                            showEditDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Profile", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Phase 13: My UPI Details (Personal UPI ID & Display Name for Receive Money QR)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = TealAccent,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = "My UPI Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.navyContainer,
                        ) {
                            Text(
                                text = if (appSettings.hasPersonalUpiDetails) "SAVED LOCALLY" else "NOT SET",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.navyText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (upiFeedbackMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.safeContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = upiFeedbackMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = semantic.safeContent,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    if (appSettings.hasPersonalUpiDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Display Name: ${appSettings.resolvedPersonalDisplayName(user.fullName)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Personal UPI ID: ${appSettings.personalUpiId}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        Text(
                            text = "Add your own UPI ID and display name locally to generate a personal Receive Money QR code.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.cautionContainer,
                        border = BorderStroke(1.dp, semantic.cautionBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = PersonalUpiQrBuilder.PROFILE_OWNERSHIP_DISCLAIMER,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.cautionContent,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    if (appSettings.hasPersonalUpiDetails) {
                        Button(
                            onClick = onOpenReceiveMoneyQr,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("profile_generate_receive_qr_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealAccent,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generate Receive Money QR", fontWeight = FontWeight.Bold)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    upiFeedbackMessage = null
                                    showMyUpiDialog = true
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("profile_edit_upi_button"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit UPI Details", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showRemoveUpiConfirmDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("profile_remove_upi_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, semantic.alertBorder),
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = semantic.alertContent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Remove", fontWeight = FontWeight.Bold, color = semantic.alertContent)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                upiFeedbackMessage = null
                                showMyUpiDialog = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("profile_add_upi_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.AlternateEmail, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add My UPI Details", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Options Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            ) {
                Column {
                    ProfileMenuRow(
                        icon = Icons.Rounded.Settings,
                        title = "Settings",
                        subtitle = "Theme, alerts, safety tips & app preferences",
                        onClick = onOpenSettings,
                    )
                    HorizontalDivider()
                    ProfileMenuRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = "Help & Support",
                        subtitle = "Guides and emergency helpline information",
                        onClick = { showHelpDialog = true },
                    )
                    HorizontalDivider()
                    ProfileMenuRow(
                        icon = Icons.Rounded.Info,
                        title = "About PaySathi",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} · Offline Demo Safety Companion",
                        onClick = {
                            if (onOpenAbout != null) {
                                onOpenAbout()
                            } else {
                                showAboutDialog = true
                            }
                        },
                    )
                }
            }
        }

        // Logout Button (with confirmation dialog)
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
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = user.fullName,
            initialEmail = user.email,
            mobileNumber = user.mobileNumber,
            isSaving = isSavingProfile,
            onSave = onEditProfile,
            onDismiss = { showEditDialog = false },
        )
    }

    if (showMyUpiDialog) {
        MyUpiDetailsDialog(
            initialUpiId = appSettings.personalUpiId,
            initialDisplayName = appSettings.personalDisplayName.ifBlank { user.fullName },
            onSave = { upiId, displayName, onComplete ->
                onSavePersonalUpiDetails(upiId, displayName) { result ->
                    when (result) {
                        is PersonalUpiProfileResult.Valid -> {
                            upiFeedbackMessage = "Saved personal UPI ID locally: ${result.upiId}"
                            onComplete(null)
                        }
                        is PersonalUpiProfileResult.Invalid -> {
                            onComplete(result.summaryMessage)
                        }
                    }
                }
            },
            onDismiss = { showMyUpiDialog = false },
        )
    }

    if (showRemoveUpiConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveUpiConfirmDialog = false },
            title = { Text("Remove My UPI Details?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes your saved personal UPI ID and display name from this device. You can add it again anytime."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveUpiConfirmDialog = false
                        onClearPersonalUpiDetails()
                        upiFeedbackMessage = "Removed personal UPI details from this device."
                    },
                    modifier = Modifier.testTag("profile_confirm_remove_upi_button"),
                ) {
                    Text("Remove", color = AlertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveUpiConfirmDialog = false }) {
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
                    "You will be signed out of your current session on this device. Your saved account remains available when you log back in."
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

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Help & Support", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "PaySathi stores your demo profile and encrypted session locally on your phone. " +
                        "For real cybercrime emergencies in India, dial 1930 or visit cybercrime.gov.in."
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About PaySathi", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "PaySathi — Your Digital Payments Safety Companion (v${BuildConfig.VERSION_NAME}).\n\n" +
                        "Local Demo Persistence & Offline QR Safety Checks. Designed with senior-friendly clarity, high contrast, and safety-first workflows."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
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
private fun EditProfileDialog(
    initialName: String,
    initialEmail: String,
    mobileNumber: String,
    isSaving: Boolean,
    onSave: (String, String, (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (error != null) {
                    Text(
                        text = error!!,
                        color = AlertRed,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Full Name") },
                    singleLine = true,
                    enabled = !isSaving,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        error = null
                    },
                    label = { Text("Email Address") },
                    singleLine = true,
                    enabled = !isSaving,
                )
                OutlinedTextField(
                    value = "+91 $mobileNumber",
                    onValueChange = {},
                    label = { Text("Mobile Number") },
                    supportingText = { Text("Mobile number cannot be edited in local demo mode.") },
                    singleLine = true,
                    enabled = false,
                    readOnly = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val localErr = AuthValidator.validateFullName(name)
                        ?: AuthValidator.validateEmail(email)
                    if (localErr != null) {
                        error = localErr
                    } else {
                        onSave(name, email) { err ->
                            if (err == null) {
                                onDismiss()
                            } else {
                                error = err
                            }
                        }
                    }
                }
            ) {
                Text(if (isSaving) "Saving..." else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun MyUpiDetailsDialog(
    initialUpiId: String,
    initialDisplayName: String,
    onSave: (upiId: String, displayName: String, onComplete: (String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var upiId by rememberSaveable { mutableStateOf(initialUpiId) }
    var displayName by rememberSaveable { mutableStateOf(initialDisplayName) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("My UPI Details", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (error != null) {
                    Text(
                        text = error!!,
                        color = AlertRed,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                OutlinedTextField(
                    value = upiId,
                    onValueChange = {
                        upiId = it
                        error = null
                    },
                    label = { Text("Your UPI ID *") },
                    placeholder = { Text("yourname@okaxis") },
                    supportingText = { Text("Example: name@okaxis or mobile@ybl") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.testTag("profile_upi_id_input"),
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it
                        error = null
                    },
                    label = { Text("Display Name (Optional)") },
                    placeholder = { Text("Name shown to payers") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.testTag("profile_upi_name_input"),
                )
                Text(
                    text = "PaySathi does not bank-verify your UPI ID. Double-check spelling before sharing your Receive QR.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val localValidation = ManualUpiPaymentValidator.validatePersonalUpiProfile(
                        rawUpiId = upiId,
                        rawDisplayName = displayName,
                    )
                    if (localValidation is PersonalUpiProfileResult.Invalid) {
                        error = localValidation.summaryMessage
                    } else {
                        onSave(upiId, displayName) { err ->
                            if (err == null) {
                                onDismiss()
                            } else {
                                error = err
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("profile_upi_save_button"),
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
