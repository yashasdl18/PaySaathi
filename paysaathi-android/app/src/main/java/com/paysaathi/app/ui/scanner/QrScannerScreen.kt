package com.paysaathi.app.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.paysaathi.app.domain.upi.UpiPaymentDetails
import com.paysaathi.app.ui.theme.NavyPrimary
import com.paysaathi.app.ui.theme.TealAccent
import com.paysaathi.app.ui.theme.paySathiColors
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.Flow

@Composable
fun QrScannerScreen(
    onValidUpiScanned: (UpiPaymentDetails) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    resetTrigger: Int = 0,
) {
    QrScannerHost(
        onValidUpiScanned = onValidUpiScanned,
        onBack = onBack,
        modifier = modifier,
        resetTrigger = resetTrigger,
        enableCameraPreview = true,
        injectedQrPayloads = null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QrScannerHost(
    onValidUpiScanned: (UpiPaymentDetails) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    resetTrigger: Int = 0,
    enableCameraPreview: Boolean = true,
    injectedQrPayloads: Flow<String>? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnValidUpiScanned by rememberUpdatedState(onValidUpiScanned)

    var hasCameraPermission by remember {
        mutableStateOf(context.hasCameraPermission())
    }
    var hasRequestedOnce by remember { mutableStateOf(false) }

    val stateMachine = remember {
        QrScannerStateMachine(
            initialHasPermission = hasCameraPermission,
            onValidUpiScanned = { details -> latestOnValidUpiScanned(details) },
        )
    }
    var scannerState by remember { mutableStateOf(stateMachine.uiState) }

    var torchEnabled by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasRequestedOnce = true
        hasCameraPermission = granted
        val permanentlyDenied = if (granted) {
            false
        } else {
            val activity = context.findActivity()
            val showRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } ?: true
            hasRequestedOnce && !showRationale
        }
        scannerState = stateMachine.onPermissionResult(
            granted = granted,
            permanentlyDenied = permanentlyDenied,
        )
    }

    // Request camera permission automatically when entering without permission
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Explicit reset signal when returning from Payment Preview (Scan Again / Back) without recreating camera
    LaunchedEffect(resetTrigger) {
        if (resetTrigger > 0) {
            val grantedNow = context.hasCameraPermission()
            hasCameraPermission = grantedNow
            scannerState = stateMachine.resetForScanAgain(hasCameraPermission = grantedNow)
        }
    }

    // Optional test payload stream for deterministic instrumentation UI verification
    LaunchedEffect(injectedQrPayloads) {
        injectedQrPayloads?.collect { rawValue ->
            scannerState = stateMachine.onQrDetected(rawValue)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = context.hasCameraPermission()
                hasCameraPermission = grantedNow
                scannerState = stateMachine.onResume(hasCameraPermission = grantedNow)
            } else if (event == Lifecycle.Event.ON_STOP) {
                runCatching { boundCamera?.cameraControl?.enableTorch(false) }
                torchEnabled = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun resetScannerToScanning() {
        val grantedNow = context.hasCameraPermission()
        hasCameraPermission = grantedNow
        scannerState = stateMachine.resetForScanAgain(hasCameraPermission = grantedNow)
    }

    fun handleQrPayload(rawValue: String) {
        scannerState = stateMachine.onQrDetected(rawValue)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Scan UPI QR",
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    if (hasCameraPermission && hasFlashUnit) {
                        IconButton(
                            onClick = {
                                val nextTorch = !torchEnabled
                                val applied = runCatching {
                                    boundCamera?.cameraControl?.enableTorch(nextTorch)
                                }.isSuccess
                                torchEnabled = if (applied) nextTorch else false
                            },
                        ) {
                            Icon(
                                imageVector = if (torchEnabled) {
                                    Icons.Rounded.FlashOn
                                } else {
                                    Icons.Rounded.FlashOff
                                },
                                contentDescription = if (torchEnabled) {
                                    "Turn off flashlight"
                                } else {
                                    "Turn on flashlight"
                                },
                                tint = if (torchEnabled) Color(0xFF5EEAD4) else Color.White,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val state = scannerState) {
                is QrScannerUiState.PermissionRequired -> {
                    CameraPermissionRequiredView(
                        permanentlyDenied = state.permanentlyDenied,
                        onRequestPermission = {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        onOpenSettings = {
                            openAppSettingsSafely(context)
                        },
                        onBack = onBack,
                    )
                }

                is QrScannerUiState.CameraUnavailable -> {
                    ScannerStatusMessageView(
                        title = "Camera Unavailable",
                        message = state.message,
                        isWarning = false,
                        onScanAgain = { resetScannerToScanning() },
                        onBack = onBack,
                    )
                }

                is QrScannerUiState.ScannerError -> {
                    ScannerStatusMessageView(
                        title = "Scanner Error",
                        message = state.message,
                        isWarning = false,
                        onScanAgain = { resetScannerToScanning() },
                        onBack = onBack,
                    )
                }

                else -> {
                    // Live CameraX Preview + Frame + Scanning / Invalid / Unsupported states
                    if (enableCameraPreview) {
                        CameraPreviewWithAnalyzer(
                            isAnalyzingEnabled = state is QrScannerUiState.Scanning,
                            onCameraReady = { camera ->
                                boundCamera = camera
                                hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                            },
                            onCameraError = { message ->
                                hasFlashUnit = false
                                torchEnabled = false
                                boundCamera = null
                                scannerState = stateMachine.onCameraUnavailable(message)
                            },
                            onAnalyzerError = { message ->
                                scannerState = stateMachine.onScannerError(message)
                            },
                            onQrDetected = ::handleQrPayload,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                        )
                    }

                    ScannerOverlayFrame(
                        isDetecting = state is QrScannerUiState.QrDetected,
                    )

                    if (state is QrScannerUiState.InvalidQr || state is QrScannerUiState.UnsupportedQr) {
                        val errorMessage = when (state) {
                            is QrScannerUiState.InvalidQr -> state.message
                            is QrScannerUiState.UnsupportedQr -> state.message
                            else -> ""
                        }
                        val cardTitle = if (state is QrScannerUiState.UnsupportedQr) {
                            "Unsupported QR Code"
                        } else {
                            "Invalid UPI QR Code"
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ScannerStatusMessageView(
                                title = cardTitle,
                                message = errorMessage,
                                isWarning = state is QrScannerUiState.UnsupportedQr,
                                onScanAgain = ::resetScannerToScanning,
                                onBack = onBack,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPreviewWithAnalyzer(
    isAnalyzingEnabled: Boolean,
    onCameraReady: (Camera) -> Unit,
    onCameraError: (String) -> Unit,
    onAnalyzerError: (String) -> Unit,
    onQrDetected: (String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestIsAnalyzing by rememberUpdatedState(isAnalyzingEnabled)
    val latestOnQrDetected by rememberUpdatedState(onQrDetected)
    val latestOnCameraReady by rememberUpdatedState(onCameraReady)
    val latestOnCameraError by rememberUpdatedState(onCameraError)
    val latestOnAnalyzerError by rememberUpdatedState(onAnalyzerError)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null
        var imageAnalysis: ImageAnalysis? = null

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                boundProvider = cameraProvider

                if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    latestOnCameraError(
                        "No rear camera was detected on this device for QR scanning."
                    )
                    return@Runnable
                }

                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analyzerUseCase ->
                        analyzerUseCase.setAnalyzer(cameraExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (!latestIsAnalyzing || mediaImage == null) {
                                imageProxy.close()
                                return@setAnalyzer
                            }

                            val inputImage = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees,
                            )

                            barcodeScanner.process(inputImage)
                                .addOnSuccessListener { barcodes ->
                                    if (!latestIsAnalyzing) return@addOnSuccessListener
                                    val detectedValue = barcodes
                                        .firstOrNull { !it.rawValue.isNullOrBlank() }
                                        ?.rawValue
                                    if (detectedValue != null) {
                                        latestOnQrDetected(detectedValue)
                                    }
                                }
                                .addOnFailureListener {
                                    if (!latestIsAnalyzing) return@addOnFailureListener
                                    latestOnAnalyzerError(
                                        "Unable to read QR code right now. Please try scanning again."
                                    )
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        }
                    }

                imageAnalysis = analysis
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis,
                )
                latestOnCameraReady(camera)
            } catch (_: Exception) {
                latestOnCameraError(
                    "Unable to start the camera preview. Please close other camera apps and try again."
                )
            }
        }

        cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                imageAnalysis?.clearAnalyzer()
                boundProvider?.unbindAll()
            } catch (_: Exception) {
                // Safe cleanup on dispose
            }
            barcodeScanner.close()
            cameraExecutor.shutdownNow()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun ScannerOverlayFrame(
    isDetecting: Boolean,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            val frameSide = size.minDimension * 0.66f
            val left = (size.width - frameSide) / 2f
            val top = (size.height - frameSide) * 0.42f

            drawRect(color = Color.Black.copy(alpha = 0.52f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(frameSide, frameSide),
                cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                blendMode = BlendMode.Clear,
            )
            drawRoundRect(
                color = Color(0xFF5EEAD4),
                topLeft = Offset(left, top),
                size = Size(frameSide, frameSide),
                cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx()),
                style = Stroke(width = 3.dp.toPx()),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyPrimary.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color(0xFF5EEAD4).copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isDetecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color(0xFF5EEAD4),
                            strokeWidth = 2.5.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            tint = Color(0xFF5EEAD4),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = if (isDetecting) {
                            "Checking UPI QR code..."
                        } else {
                            "Place the QR code inside the frame"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }

            Text(
                text = "Preview only · PaySathi never sends money from a scan",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun CameraPermissionRequiredView(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val semantic = MaterialTheme.paySathiColors
                Surface(
                    shape = CircleShape,
                    color = semantic.navyContainer,
                    modifier = Modifier.size(72.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = semantic.navyText,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }

                Text(
                    text = "Camera Access Required",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = if (permanentlyDenied) {
                        "Camera permission was turned off. Open Android App Settings to allow Camera access so PaySathi can scan UPI QR codes locally on your phone."
                    } else {
                        "PaySathi needs camera access only to scan UPI payment QR codes and show you a safe preview. No images are saved or uploaded."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (permanentlyDenied) {
                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyPrimary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open App Settings", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TealAccent,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Allow Camera", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Back to Home", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun ScannerStatusMessageView(
    title: String,
    message: String,
    isWarning: Boolean,
    onScanAgain: () -> Unit,
    onBack: () -> Unit,
) {
    val semantic = MaterialTheme.paySathiColors
    val bgColor = if (isWarning) semantic.cautionContainer else semantic.alertContainer
    val tintColor = if (isWarning) semantic.cautionContent else semantic.alertContent

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = bgColor,
                    modifier = Modifier.size(68.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = tintColor,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                )

                // Plain non-clickable text only (never renders arbitrary QR content as clickable links)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Button(
                    onClick = onScanAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Scan Again", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Back", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun openAppSettingsSafely(context: Context) {
    try {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        // Ignore if settings activity cannot be resolved
    }
}
