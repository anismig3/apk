package com.example.features.barcode

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.barcode.BarcodeGenerator
import com.example.ui.theme.*
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Full-speed offline camera barcode scanner using CameraX + bundled ML Kit Barcode Scanning.
 * Supports EAN-13, EAN-8, UPC-A, UPC-E, and Code 128.
 *
 * When [continuousMode] is true (POS cashier), scans continuously with a short per-code cooldown
 * so cashiers can scan multiple items rapidly without reopening the camera.
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun BarcodeScannerDialog(
    title: String,
    continuousMode: Boolean,
    lastFeedback: String? = null,
    isFeedbackError: Boolean = false,
    onDismiss: () -> Unit,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var torchEnabled by remember { mutableStateOf(false) }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }

    var lastCode by remember { mutableStateOf<String?>(null) }
    var lastScanTime by remember { mutableStateOf(0L) }
    val currentCallback by rememberUpdatedState(onBarcodeDetected)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgPrimary)
        ) {
            if (!hasCameraPermission) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.QrCodeScanner, null, tint = AccentCyanBright, modifier = Modifier.size(56.dp))
                    Text("Camera permission is required for barcode scanning.", color = TextPrimary, textAlign = TextAlign.Center)
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentViolet)
                    ) { Text("Grant Camera") }
                    TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
                }
            } else {
                val previewView = remember { PreviewView(context) }
                val executor = remember { Executors.newSingleThreadExecutor() }
                val scanner = remember {
                    val options = BarcodeScannerOptions.Builder()
                        .setBarcodeFormats(
                            Barcode.FORMAT_EAN_13,
                            Barcode.FORMAT_EAN_8,
                            Barcode.FORMAT_UPC_A,
                            Barcode.FORMAT_UPC_E,
                            Barcode.FORMAT_CODE_128
                        )
                        .build()
                    BarcodeScanning.getClient(options)
                }

                DisposableEffect(lifecycleOwner) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                            )
                            .build()
                        val analysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolutionSelector)
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { ia ->
                                ia.setAnalyzer(executor) { imageProxy ->
                                    val mediaImage = imageProxy.image
                                    if (mediaImage != null) {
                                        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                        scanner.process(image)
                                            .addOnSuccessListener { barcodes ->
                                                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                                                if (raw != null) {
                                                    val clean = BarcodeGenerator.normalizeScan(raw)
                                                    val now = System.currentTimeMillis()
                                                    val cooldownMs = if (clean == lastCode) 950L else 350L
                                                    if (now - lastScanTime >= cooldownMs) {
                                                        lastCode = clean
                                                        lastScanTime = now
                                                        currentCallback(clean)
                                                        if (!continuousMode) {
                                                            onDismiss()
                                                        }
                                                    }
                                                }
                                            }
                                            .addOnCompleteListener { imageProxy.close() }
                                    } else {
                                        imageProxy.close()
                                    }
                                }
                            }
                        try {
                            provider.unbindAll()
                            cameraRef = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        } catch (_: Exception) {
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        runCatching { cameraProviderFuture.get().unbindAll() }
                        scanner.close()
                        executor.shutdown()
                    }
                }

                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                // Dark scrim with cutout viewfinder reticle
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    drawRect(color = Color.Black.copy(alpha = 0.56f))
                    val boxW = size.width * 0.80f
                    val boxH = (boxW * 0.52f).coerceAtMost(240.dp.toPx())
                    val left = (size.width - boxW) / 2f
                    val top = (size.height - boxH) / 2f - 24.dp.toPx()
                    drawRoundRect(
                        color = Color.Transparent,
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(boxW, boxH),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        blendMode = BlendMode.Clear
                    )
                    drawRoundRect(
                        color = if (isFeedbackError) StatusDanger else AccentCyanBright,
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(boxW, boxH),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    // Center laser line
                    drawLine(
                        color = (if (isFeedbackError) StatusDanger else AccentVioletBright).copy(alpha = 0.9f),
                        start = Offset(left + 16.dp.toPx(), top + boxH / 2f),
                        end = Offset(left + boxW - 16.dp.toPx(), top + boxH / 2f),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Top controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(BgPrimary.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .testTag("scanner_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close scanner", tint = TextPrimary)
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = {
                            torchEnabled = !torchEnabled
                            cameraRef?.cameraControl?.enableTorch(torchEnabled)
                        },
                        modifier = Modifier
                            .background(BgPrimary.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                            .testTag("scanner_torch_btn")
                    ) {
                        Icon(
                            if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Torch",
                            tint = if (torchEnabled) StatusWarning else TextPrimary
                        )
                    }
                }

                // Bottom HUD feedback pill
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!lastFeedback.isNullOrBlank()) {
                        Surface(
                            color = if (isFeedbackError) StatusDanger else StatusSuccess,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = lastFeedback,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.titleSmall,
                                color = BgPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        color = BgPrimary.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "EAN-13 · EAN-8 · UPC-A · UPC-E · Code 128",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MonoTextStyle.copy(fontSize = 11.sp, color = TextSecondary)
                        )
                    }
                }
            }
        }
    }
}
