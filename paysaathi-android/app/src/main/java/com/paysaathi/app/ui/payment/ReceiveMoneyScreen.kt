package com.paysaathi.app.ui.payment

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.paysaathi.app.data.export.AndroidExportHelper
import com.paysaathi.app.domain.model.AppSettings
import com.paysaathi.app.domain.qr.QrCodeGenerationResult
import com.paysaathi.app.domain.qr.QrCodeGenerator
import com.paysaathi.app.domain.qr.QrCodeMatrix
import com.paysaathi.app.domain.upi.PersonalUpiQrBuildResult
import com.paysaathi.app.domain.upi.PersonalUpiQrBuilder
import com.paysaathi.app.ui.components.PaySathiEmptyStateCard
import com.paysaathi.app.ui.theme.CautionAmber
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveMoneyScreen(
    appSettings: AppSettings,
    userFullName: String,
    onGoToProfileSetup: () -> Unit,
    onReturnToDashboard: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current
    val semantic = MaterialTheme.paySathiColors

    var requestedAmountInput by rememberSaveable { mutableStateOf("") }
    var noteInput by rememberSaveable { mutableStateOf("") }
    var regenerateSeed by remember { mutableIntStateOf(0) }
    var actionStatusMessage by remember { mutableStateOf<String?>(null) }
    var actionIsError by remember { mutableStateOf(false) }

    val resolvedDisplayName = remember(appSettings, userFullName) {
        appSettings.resolvedPersonalDisplayName(userFullName)
    }

    val qrBuildResult = remember(
        appSettings.personalUpiId,
        resolvedDisplayName,
        requestedAmountInput,
        noteInput,
        regenerateSeed,
    ) {
        if (!appSettings.hasPersonalUpiDetails) {
            null
        } else {
            PersonalUpiQrBuilder.buildReceivePaymentUri(
                personalUpiId = appSettings.personalUpiId,
                personalDisplayName = resolvedDisplayName,
                optionalAmountInput = requestedAmountInput,
                optionalNoteInput = noteInput,
            )
        }
    }

    val qrMatrixResult = remember(qrBuildResult, regenerateSeed) {
        val valid = qrBuildResult as? PersonalUpiQrBuildResult.Valid ?: return@remember null
        QrCodeGenerator.generate(valid.upiUriString)
    }

    val saveQrDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { targetUri ->
        val validBuild = qrBuildResult as? PersonalUpiQrBuildResult.Valid
        val matrix = (qrMatrixResult as? QrCodeGenerationResult.Success)?.matrix
        if (targetUri == null || validBuild == null || matrix == null) {
            return@rememberLauncherForActivityResult
        }
        val bitmap = AndroidExportHelper.renderQrMatrixToBitmap(matrix)
        val saved = try {
            AndroidExportHelper.writeBitmapPngToUri(context, targetUri, bitmap)
        } finally {
            bitmap.recycle()
        }
        if (saved) {
            actionIsError = false
            actionStatusMessage = "QR code image saved cleanly."
        } else {
            actionIsError = true
            actionStatusMessage = "Unable to save QR image to the selected location."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Receive Money", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!appSettings.hasPersonalUpiDetails) {
                PaySathiEmptyStateCard(
                    icon = Icons.Rounded.QrCode2,
                    title = "Set Up My UPI Details First",
                    description = "Save your personal UPI ID and display name in Profile so PaySathi can generate an offline Receive Money QR code for others to scan.",
                )

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                    border = BorderStroke(1.5.dp, semantic.cautionBorder),
                ) {
                    Text(
                        text = PersonalUpiQrBuilder.PROFILE_OWNERSHIP_DISCLAIMER,
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.cautionContent,
                        modifier = Modifier.padding(16.dp),
                    )
                }

                Button(
                    onClick = onGoToProfileSetup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 54.dp)
                        .testTag("receive_setup_profile_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Go to Profile -> My UPI Details", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onReturnToDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("receive_return_dashboard_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Return to Dashboard", fontWeight = FontWeight.Bold)
                }
            } else {
                val validBuild = qrBuildResult as? PersonalUpiQrBuildResult.Valid
                val invalidBuild = qrBuildResult as? PersonalUpiQrBuildResult.Invalid
                val validMatrix = (qrMatrixResult as? QrCodeGenerationResult.Success)?.matrix
                val qrMatrixError = (qrMatrixResult as? QrCodeGenerationResult.Error)?.message

                // Profile & QR Card
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = resolvedDisplayName.ifEmpty { "PaySathi User" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.navyContainer,
                        ) {
                            Text(
                                text = appSettings.personalUpiId,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.navyText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }

                        if (validBuild?.isFixedAmount == true && validBuild.formattedInr != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = semantic.cautionContainer,
                                border = BorderStroke(1.dp, semantic.cautionBorder),
                            ) {
                                Text(
                                    text = "FIXED REQUESTED AMOUNT: ${validBuild.formattedInr}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.cautionContent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = semantic.tealContainer,
                            ) {
                                Text(
                                    text = "Open Amount QR (Payer enters amount)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.tealText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }

                        if (validMatrix != null) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .fillMaxWidth(0.84f)
                                    .aspectRatio(1f),
                            ) {
                                QrCodeCanvas(
                                    matrix = validMatrix,
                                    contentDescriptionText = "Personal UPI QR code for ${appSettings.personalUpiId}",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(8.dp)
                                        .testTag("receive_qr_canvas"),
                                )
                            }
                        } else if (invalidBuild != null || qrMatrixError != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = semantic.alertContainer,
                                border = BorderStroke(1.dp, semantic.alertBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = invalidBuild?.summaryMessage ?: qrMatrixError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semantic.alertContent,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }

                        Text(
                            text = "Ask the payer to scan this QR code with any UPI app (PhonePe, Google Pay, BHIM, or Paytm), check your UPI ID and name, and authorize in their app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        if (validBuild?.isFixedAmount == true) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.cautionContainer,
                                border = BorderStroke(1.dp, semantic.cautionBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "This QR specifies a fixed amount (${validBuild.formattedInr}). Remind the payer to verify both your UPI ID and requested amount before confirming.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = semantic.cautionContent,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                if (actionStatusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (actionIsError) semantic.alertContainer else semantic.safeContainer,
                        border = BorderStroke(
                            1.dp,
                            if (actionIsError) semantic.alertBorder else semantic.safeBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = actionStatusMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (actionIsError) semantic.alertContent else semantic.safeContent,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Optional Amount & Note Request Controls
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
                            Text(
                                text = "Optional Requested Amount & Note",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            if (requestedAmountInput.isNotBlank() || noteInput.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        requestedAmountInput = ""
                                        noteInput = ""
                                        actionStatusMessage = null
                                    },
                                ) {
                                    Text("Clear", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider()

                        OutlinedTextField(
                            value = requestedAmountInput,
                            onValueChange = {
                                requestedAmountInput = it
                                actionStatusMessage = null
                            },
                            label = { Text("Request Specific Amount (Optional, INR)") },
                            placeholder = { Text("Leave blank for open amount") },
                            prefix = {
                                Text(
                                    text = "₹ ",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            },
                            isError = invalidBuild?.amountError != null,
                            supportingText = {
                                Text(
                                    text = invalidBuild?.amountError
                                        ?: "Optional: leave empty so the payer enters the amount.",
                                    color = if (invalidBuild?.amountError != null) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Next,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receive_amount_input"),
                        )

                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = {
                                noteInput = it
                                actionStatusMessage = null
                            },
                            label = { Text("Payment Note (Optional)") },
                            placeholder = { Text("e.g. Lunch split") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Notes, contentDescription = null)
                            },
                            isError = invalidBuild?.noteError != null,
                            supportingText = {
                                if (invalidBuild?.noteError != null) {
                                    Text(
                                        text = invalidBuild.noteError,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Done,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receive_note_input"),
                        )
                    }
                }

                // Mandatory Disclaimers
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = semantic.cautionContainer),
                    border = BorderStroke(1.5.dp, semantic.cautionBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = CautionAmber,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Incoming Payments Not Independently Verified",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.cautionContent,
                            )
                            Text(
                                text = PersonalUpiQrBuilder.INCOMING_VERIFICATION_DISCLAIMER,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.cautionContent,
                            )
                            Text(
                                text = PersonalUpiQrBuilder.PROFILE_OWNERSHIP_DISCLAIMER,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.cautionContent,
                            )
                        }
                    }
                }

                // QR Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            if (validBuild != null && validMatrix != null) {
                                val bitmap = AndroidExportHelper.renderQrMatrixToBitmap(validMatrix)
                                val file = try {
                                    AndroidExportHelper.writeQrPngToCache(
                                        context = context,
                                        filename = AndroidExportHelper.buildSuggestedReceiveQrFilename(
                                            validBuild.payeeUpiId
                                        ),
                                        bitmap = bitmap,
                                    )
                                } finally {
                                    bitmap.recycle()
                                }
                                val shared = AndroidExportHelper.shareFile(
                                    context = context,
                                    file = file,
                                    mimeType = "image/png",
                                    chooserTitle = "Share PaySathi Receive QR",
                                    shareSubject = "UPI Receive QR - ${validBuild.payeeUpiId}",
                                    extraText = buildShareCaption(validBuild),
                                )
                                actionIsError = !shared
                                actionStatusMessage = if (shared) {
                                    "Opened Android share sheet for your QR code."
                                } else {
                                    "No compatible share app is available on this device."
                                }
                            }
                        },
                        enabled = validBuild != null && validMatrix != null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("receive_share_qr_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TealAccent,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share QR", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (validBuild != null) {
                                saveQrDocumentLauncher.launch(
                                    AndroidExportHelper.buildSuggestedReceiveQrFilename(validBuild.payeeUpiId)
                                )
                            }
                        },
                        enabled = validBuild != null && validMatrix != null,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("receive_save_qr_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save QR", fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(appSettings.personalUpiId))
                            actionIsError = false
                            actionStatusMessage = "Copied ${appSettings.personalUpiId} to clipboard."
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("receive_copy_upi_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy UPI ID", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            regenerateSeed += 1
                            actionIsError = false
                            actionStatusMessage = "QR code regenerated from your saved UPI details."
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("receive_regenerate_qr_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Regenerate QR", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onReturnToDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("receive_return_dashboard_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Return to Dashboard", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun QrCodeCanvas(
    matrix: QrCodeMatrix,
    contentDescriptionText: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.semantics {
            contentDescription = contentDescriptionText
        },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = Color.White)
            val quietModules = QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES
            val totalModules = matrix.size + quietModules * 2
            val canvasSide = minOf(size.width, size.height)
            val moduleSize = canvasSide / totalModules.toFloat()
            val offsetX = (size.width - canvasSide) / 2f
            val offsetY = (size.height - canvasSide) / 2f

            for (y in 0 until matrix.size) {
                val top = kotlin.math.round((offsetY + (y + quietModules) * moduleSize).toDouble()).toFloat()
                val bottom = kotlin.math.round((offsetY + (y + 1 + quietModules) * moduleSize).toDouble()).toFloat()
                for (x in 0 until matrix.size) {
                    if (matrix[x, y]) {
                        val left = kotlin.math.round((offsetX + (x + quietModules) * moduleSize).toDouble()).toFloat()
                        val right = kotlin.math.round((offsetX + (x + 1 + quietModules) * moduleSize).toDouble()).toFloat()
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(x = left, y = top),
                            size = Size(
                                width = (right - left).coerceAtLeast(1f),
                                height = (bottom - top).coerceAtLeast(1f),
                            ),
                        )
                    }
                }
            }
        }
    }
}

private fun buildShareCaption(build: PersonalUpiQrBuildResult.Valid): String {
    val namePart = build.displayName?.let { "$it · " }.orEmpty()
    val amountPart = build.formattedInr?.let { " | Requested Amount: $it" }.orEmpty()
    return "UPI ID: $namePart${build.payeeUpiId}$amountPart (Scan QR in your UPI app and verify recipient details before authorizing.)"
}
