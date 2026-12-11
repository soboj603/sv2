package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.QrCode2
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ai.ScanMode
import com.example.data.local.ScanHistoryEntity
import com.example.ui.ScanUiState
import com.example.ui.components.MayaCircleIconButton
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaNeonPillButton
import com.example.ui.theme.LocalMayaColors
import com.example.ui.theme.RoseError
import java.nio.ByteBuffer

@Composable
fun ScanScreen(
    scanUiState: ScanUiState,
    scanHistory: List<ScanHistoryEntity>,
    onAnalyzeBitmap: (Bitmap, String, String?, ScanMode) -> Unit,
    onSaveScanToMemory: (String, String) -> Unit,
    onDeleteScan: (Long) -> Unit,
    onResetState: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var questionText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(ScanMode.SMART_VISION) }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showLiveCamera by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeScaledBitmap(context, uri)
            if (bmp != null) {
                selectedBitmap = bmp
                onAnalyzeBitmap(bmp, uri.lastPathSegment ?: "Gallery Image", questionText.ifBlank { null }, selectedMode)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showLiveCamera = true
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (showLiveCamera) {
            CameraCaptureView(
                onCapture = { bmp ->
                    showLiveCamera = false
                    selectedBitmap = bmp
                    onAnalyzeBitmap(bmp, "Camera Scan", questionText.ifBlank { null }, selectedMode)
                },
                onClose = { showLiveCamera = false }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "Maya Vision Scan",
                            style = MaterialTheme.typography.headlineLarge,
                            color = mayaColors.textPrimary
                        )
                        Text(
                            text = "Camera OCR (Bengali & English) • Barcode/QR • AI Vision",
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaColors.cyanGlow
                        )
                    }
                }

                item {
                    MayaGlassCard(contentPadding = PaddingValues(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScanMode.entries.forEach { mode ->
                                    val active = selectedMode == mode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (active) mayaColors.cyanGlow else mayaColors.glassSoft)
                                            .border(
                                                1.dp,
                                                if (active) mayaColors.cyanGlow else mayaColors.glassBorder,
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable { selectedMode = mode }
                                            .padding(vertical = 8.dp, horizontal = 6.dp)
                                            .testTag("scan_mode_${mode.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (active) mayaColors.onAccent else mayaColors.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = questionText,
                                onValueChange = { questionText = it },
                                placeholder = {
                                    Text(
                                        "Optional: Ask something about the scan...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mayaColors.textMuted
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = mayaColors.cyanGlow,
                                    unfocusedBorderColor = mayaColors.glassBorder,
                                    focusedTextColor = mayaColors.textPrimary,
                                    unfocusedTextColor = mayaColors.textPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MayaNeonPillButton(
                                    text = "Camera Scan",
                                    icon = Icons.Filled.CameraAlt,
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) showLiveCamera = true
                                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "scan_camera_button"
                                )

                                MayaNeonPillButton(
                                    text = "Pick Image",
                                    icon = Icons.Filled.PhotoLibrary,
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    testTag = "scan_gallery_button"
                                )
                            }
                        }
                    }
                }

                selectedBitmap?.let { bmp ->
                    item {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Scanned image preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.dp, mayaColors.cyanGlow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        )
                    }
                }

                when (scanUiState) {
                    is ScanUiState.Analyzing -> {
                        item {
                            val scanPulse = rememberInfiniteTransition(label = "scan_sweep")
                            val sweepProgress by scanPulse.animateFloat(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 1200),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "scan_sweep_pos"
                            )
                            MayaGlassCard(borderColor = mayaColors.cyanGlow.copy(alpha = 0.65f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = mayaColors.cyanGlow,
                                            strokeWidth = 2.5.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Text(
                                            text = "Extracting OCR text & analyzing image with Gemini Vision...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = mayaColors.textPrimary
                                        )
                                    }
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    ) {
                                        drawRect(color = mayaColors.cyanGlow.copy(alpha = 0.16f))
                                        val beamW = size.width * 0.34f
                                        drawRect(
                                            color = mayaColors.cyanGlow,
                                            topLeft = androidx.compose.ui.geometry.Offset((size.width - beamW) * sweepProgress, 0f),
                                            size = androidx.compose.ui.geometry.Size(beamW, size.height)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is ScanUiState.Success -> {
                        item {
                            MayaGlassCard(borderColor = mayaColors.cyanGlow.copy(alpha = 0.6f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${scanUiState.scan.detectedType} • ${scanUiState.scan.language}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = mayaColors.cyanGlow
                                        )
                                        IconButton(onClick = onResetState) {
                                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = mayaColors.textSecondary)
                                        }
                                    }
                                    Text(
                                        text = scanUiState.scan.aiSummary,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = mayaColors.textPrimary
                                    )
                                    if (scanUiState.scan.extractedText.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(mayaColors.subtleSurface)
                                                .border(1.dp, mayaColors.glassBorder, RoundedCornerShape(14.dp))
                                                .padding(12.dp)
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "OCR Extracted Text",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = mayaColors.cyanGlow
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(scanUiState.scan.extractedText))
                                                        }
                                                    ) {
                                                        Icon(
                                                            Icons.Filled.ContentCopy,
                                                            contentDescription = "Copy OCR text",
                                                            tint = mayaColors.cyanGlow,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = scanUiState.scan.extractedText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = mayaColors.textSecondary
                                                )
                                            }
                                        }
                                    }
                                    scanUiState.insights.forEach { insight ->
                                        Text(
                                            text = "• $insight",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = mayaColors.textSecondary
                                        )
                                    }

                                    if (scanUiState.barcodeValue.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(mayaColors.cyanGlow.copy(alpha = 0.12f))
                                                .border(1.dp, mayaColors.cyanGlow.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                                .padding(12.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Filled.QrCode2,
                                                        contentDescription = null,
                                                        tint = mayaColors.cyanGlow,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = "Decoded Barcode / QR Payload",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = mayaColors.cyanGlow
                                                    )
                                                }
                                                Text(
                                                    text = scanUiState.barcodeValue,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = mayaColors.textPrimary
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    MayaNeonPillButton(
                                                        text = "Copy",
                                                        icon = Icons.Filled.ContentCopy,
                                                        onClick = {
                                                            clipboard.setText(AnnotatedString(scanUiState.barcodeValue))
                                                        }
                                                    )
                                                    if (scanUiState.barcodeValue.startsWith("http://", ignoreCase = true) ||
                                                        scanUiState.barcodeValue.startsWith("https://", ignoreCase = true)
                                                    ) {
                                                        MayaNeonPillButton(
                                                            text = "Open Link",
                                                            icon = Icons.Filled.OpenInBrowser,
                                                            onClick = {
                                                                try {
                                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(scanUiState.barcodeValue))
                                                                    context.startActivity(intent)
                                                                } catch (_: Exception) {
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        MayaNeonPillButton(
                                            text = "Save to Yaadein",
                                            icon = Icons.Filled.BookmarkAdd,
                                            onClick = {
                                                val details = buildString {
                                                    append(scanUiState.scan.aiSummary)
                                                    if (scanUiState.barcodeValue.isNotBlank()) {
                                                        append("\nBarcode/QR: ${scanUiState.barcodeValue}")
                                                    }
                                                    if (scanUiState.scan.extractedText.isNotBlank()) {
                                                        append("\nOCR: ${scanUiState.scan.extractedText}")
                                                    }
                                                }
                                                onSaveScanToMemory("Scan: ${scanUiState.scan.detectedType}", details)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    is ScanUiState.Error -> {
                        item {
                            MayaGlassCard(borderColor = RoseError) {
                                Text(
                                    text = scanUiState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoseError
                                )
                            }
                        }
                    }

                    ScanUiState.Idle -> {}
                }

                item {
                    Text(
                        text = "Scan Result History",
                        style = MaterialTheme.typography.titleMedium,
                        color = mayaColors.textPrimary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                if (scanHistory.isEmpty()) {
                    item {
                        MayaGlassCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.DocumentScanner,
                                    contentDescription = null,
                                    tint = mayaColors.cyanGlow
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "No scans yet. Capture a document, note, or object with Camera or Photo Picker.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaColors.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(scanHistory, key = { it.id }) { item ->
                        MayaGlassCard(contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.detectedType} (${item.language})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mayaColors.cyanGlow
                                    )
                                    IconButton(onClick = { onDeleteScan(item.id) }) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Delete scan",
                                            tint = mayaColors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.aiSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaColors.textPrimary
                                )
                                if (item.extractedText.isNotBlank()) {
                                    Text(
                                        text = "OCR: ${item.extractedText.take(140)}${if (item.extractedText.length > 140) "..." else ""}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = mayaColors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraCaptureView(
    onCapture: (Bitmap) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val imageCapture = remember { ImageCapture.Builder().build() }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        try {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = surfaceProvider
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture
                            )
                        } catch (e: Exception) {
                            Log.e("ScanCamera", "Camera bind failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        MayaCircleIconButton(
            icon = Icons.Filled.Close,
            contentDescription = "Close camera",
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
        )

        MayaNeonPillButton(
            text = "Capture & Scan",
            icon = Icons.Filled.CameraAlt,
            onClick = {
                imageCapture.takePicture(
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bmp = imageProxyToBitmap(image)
                            image.close()
                            if (bmp != null) onCapture(bmp)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e("ScanCamera", "Capture failed", exception)
                        }
                    }
                )
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    return try {
        val buffer: ByteBuffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        scaleDownBitmap(raw, 1280)
    } catch (_: Exception) {
        null
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        scaleDownBitmap(raw, 1280)
    } catch (_: Exception) {
        null
    }
}

private fun scaleDownBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= maxDim && h <= maxDim) return bitmap
    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
    return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt(), (h * ratio).toInt(), true)
}
