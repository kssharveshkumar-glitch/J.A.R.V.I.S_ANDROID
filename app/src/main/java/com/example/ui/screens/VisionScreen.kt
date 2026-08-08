package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import com.example.util.LocalObjectDetector
import com.example.util.DetectedObjectInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ui.JarvisViewModel
import com.example.ui.theme.*
import java.io.InputStream
import java.util.concurrent.Executor

data class MockFrame(
    val title: String,
    val icon: String,
    val resourceName: String, // Simulate reading drawable or creating custom shapes
    val description: String,
    val geminiMockPrompt: String
)

@Composable
fun VisionScreen(
    viewModel: JarvisViewModel,
    onCapturedImageChange: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isAutoSpeakEnabled by viewModel.isAutoSpeakEnabled.collectAsState()

    var hasCameraPermission by remember { mutableStateOf(false) }

    // Setup permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    // Check on entry
    LaunchedEffect(Unit) {
        val permissionState = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (permissionState) {
            hasCameraPermission = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Selected Simulator Frames
    val mockFrames = remember {
        listOf(
            MockFrame(
                title = "Mark L Core",
                icon = "⚙️",
                resourceName = "reactor",
                description = "Simulation frame of modern Sharvesh Arc Reactor Core.",
                geminiMockPrompt = "Identify this Sharvesh Arc Reactor, explain its power metrics and core composition."
            ),
            MockFrame(
                title = "Exotic Botanical",
                icon = "🌱",
                resourceName = "plant",
                description = "Sensory snapshot of an unidentified chlorophyllic lifeform.",
                geminiMockPrompt = "Identify this plant, its biological properties, and optimal environmental settings."
            ),
            MockFrame(
                title = "OCR Schematic",
                icon = "📝",
                resourceName = "document",
                description = "Digital schema displaying high-contrast alphanumeric symbols.",
                geminiMockPrompt = "Perform OCR text reading scanner on this schematic, transcribe all codes clearly."
            ),
            MockFrame(
                title = "Cybernetic Organism",
                icon = "🦈",
                resourceName = "animal",
                description = "Target identification scan of a biologically complex lifeform.",
                geminiMockPrompt = "Identify this animal/lifeform, classify its genus and detailed scene threat levels."
            )
        )
    }

    var selectedMockFrame by remember { mutableStateOf<MockFrame?>(null) }
    var activePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    
    // Control target overlay
    var showBoundingBoxes by remember { mutableStateOf(true) }
    
    // On-device object detection states
    val detector = remember { LocalObjectDetector(context) }
    var detectedObjects by remember { mutableStateOf<List<DetectedObjectInfo>>(emptyList()) }
    var activePreviewView by remember { mutableStateOf<PreviewView?>(null) }

    val haptic = LocalHapticFeedback.current
    val detectedLabels = remember(detectedObjects) {
        detectedObjects.map { it.label }.sorted()
    }

    LaunchedEffect(detectedLabels) {
        if (detectedLabels.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(detectedObjects) {
        viewModel.updateDetectedObjects(detectedObjects)
    }

    // Run real-time on-device MediaPipe or simulated fallback object detection
    LaunchedEffect(hasCameraPermission, selectedMockFrame, activePreviewView) {
        if (selectedMockFrame != null) {
            detectedObjects = when (selectedMockFrame!!.title) {
                "Mark L Core" -> listOf(
                    DetectedObjectInfo("Sharvesh Arc Reactor", 0.98f, 0.25f, 0.20f, 0.75f, 0.80f),
                    DetectedObjectInfo("Energy Core", 0.95f, 0.40f, 0.40f, 0.60f, 0.60f)
                )
                "Exotic Botanical" -> listOf(
                    DetectedObjectInfo("Plant Specimen", 0.89f, 0.30f, 0.25f, 0.70f, 0.85f),
                    DetectedObjectInfo("Chlorophyllic Organism", 0.87f, 0.45f, 0.40f, 0.65f, 0.75f)
                )
                "OCR Schematic" -> listOf(
                    DetectedObjectInfo("Textual Pattern", 0.91f, 0.15f, 0.15f, 0.85f, 0.50f),
                    DetectedObjectInfo("Digital Document", 0.96f, 0.10f, 0.10f, 0.90f, 0.90f)
                )
                "Cybernetic Organism" -> listOf(
                    DetectedObjectInfo("Aquatic Lifeform", 0.84f, 0.20f, 0.30f, 0.80f, 0.75f),
                    DetectedObjectInfo("Thermal Signature", 0.92f, 0.35f, 0.40f, 0.65f, 0.70f)
                )
                else -> emptyList()
            }
        } else if (hasCameraPermission && activePreviewView != null) {
            while (true) {
                try {
                    val bitmap = activePreviewView?.bitmap
                    if (bitmap != null) {
                        detectedObjects = detector.analyzeFrame(bitmap)
                    }
                } catch (e: Exception) {
                    Log.e("VisionScreen", "On-device frame capture exception", e)
                }
                kotlinx.coroutines.delay(200) // 5 FPS
            }
        } else {
            detectedObjects = emptyList()
        }
    }

    // Animated scanner laser line position
    val infiniteTransition = rememberInfiniteTransition(label = "Laser")
    val laserOffset by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LaserSpec"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FuturisticHeader(
            title = "SENSORY CAM WEB",
            subtitle = "LENS INTELLIGENCE SCANNERS"
        )

        // Scanning feed screen box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlassBg)
                .border(1.dp, HologramCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .testTag("sensory_scanner_viewport"),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission && selectedMockFrame == null) {
                // Render CameraX View with preview reference callback
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        activePreviewView = previewView
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            try {
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.setSurfaceProvider(previewView.surfaceProvider)
                                }
                                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner, cameraSelector, preview
                                )
                            } catch (exc: Throwable) {
                                Log.e("VisionScreen", "Error in camera provider setup", exc)
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    }
                )
            } else if (selectedMockFrame != null) {
                // Render dynamic high-tech simulated vector frame graphics inside viewfinder!
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = selectedMockFrame!!.icon,
                            fontSize = 64.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = selectedMockFrame!!.title.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = HologramCyan,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = selectedMockFrame!!.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextCoolGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                }
            } else {
                // Camera Permission Denied standard placeholder
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Active scanning lens off",
                        tint = TextCoolGray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "HARDWARE FEED BLOCK",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Camera permission requested. Alternatively, select any simulated diagnostic Sharvesh frame below to test multimodal analysis.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextCoolGray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Real-time on-device MediaPipe bounding boxes overlay
            if (showBoundingBoxes) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val boxWidth = maxWidth
                    val boxHeight = maxHeight

                    detectedObjects.forEach { obj ->
                        val leftDp = boxWidth * obj.left
                        val topDp = boxHeight * obj.top
                        val rightDp = boxWidth * obj.right
                        val bottomDp = boxHeight * obj.bottom

                        val widthDp = (rightDp - leftDp).coerceAtLeast(10.dp)
                        val heightDp = (bottomDp - topDp).coerceAtLeast(10.dp)

                        Box(
                            modifier = Modifier
                                .offset(x = leftDp, y = topDp)
                                .size(width = widthDp, height = heightDp)
                                .background(HologramCyan.copy(alpha = 0.08f), RoundedCornerShape(4.dp))
                                .border(1.5.dp, HologramCyan, RoundedCornerShape(4.dp))
                        ) {
                            Text(
                                text = "${obj.label} (${(obj.score * 100).toInt()}%)",
                                color = Color.Black,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                ),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .background(HologramCyan, RoundedCornerShape(bottomEnd = 4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Advanced HUD Telemetry Overlay at Top-Left
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .border(0.5.dp, HologramCyan.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    .padding(6.dp)
            ) {
                Text(
                    text = "VISUAL INTEL DECK",
                    style = MaterialTheme.typography.labelSmall,
                    color = HologramCyan,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp
                )
                Text(
                    text = if (detector.isReady) "MEDIAPIPE: ON-DEVICE LITE" else "HEURISTIC BACKUP: ONLINE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (detector.isReady) NeonGreen else GlowBlue,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp
                )
                Text(
                    text = if (detectedObjects.isEmpty()) "SCANNING SECTOR..." else "TARGETS IN VIEW: ${detectedObjects.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (detectedObjects.isEmpty()) TextCoolGray else NeonGreen,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp
                )
            }

            // Laser scanner HUD overlays
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bounds = size
                val yLine = bounds.height * laserOffset

                // Laser scan bar
                drawLine(
                    color = HologramCyan,
                    start = Offset(0f, yLine),
                    end = Offset(bounds.width, yLine),
                    strokeWidth = 2.dp.toPx()
                )

                // Laser gradient glow shadow
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(HologramCyan.copy(alpha = 0.15f), Color.Transparent),
                        startY = yLine - 20.dp.toPx(),
                        endY = yLine
                    ),
                    topLeft = Offset(0f, yLine - 20.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(bounds.width, 20.dp.toPx())
                )

                // Crosshair HUD corners
                val cornerSize = 24.dp.toPx()
                val thickness = 2.dp.toPx()

                // Top Left
                drawRect(HologramCyan, Offset(0f, 0f), androidx.compose.ui.geometry.Size(cornerSize, thickness))
                drawRect(HologramCyan, Offset(0f, 0f), androidx.compose.ui.geometry.Size(thickness, cornerSize))

                // Top Right
                drawRect(HologramCyan, Offset(bounds.width - cornerSize, 0f), androidx.compose.ui.geometry.Size(cornerSize, thickness))
                drawRect(HologramCyan, Offset(bounds.width - thickness, 0f), androidx.compose.ui.geometry.Size(thickness, cornerSize))

                // Bottom Left
                drawRect(HologramCyan, Offset(0f, bounds.height - thickness), androidx.compose.ui.geometry.Size(cornerSize, thickness))
                drawRect(HologramCyan, Offset(0f, bounds.height - cornerSize), androidx.compose.ui.geometry.Size(thickness, cornerSize))

                // Bottom Right
                drawRect(HologramCyan, Offset(bounds.width - cornerSize, bounds.height - thickness), androidx.compose.ui.geometry.Size(cornerSize, thickness))
                drawRect(HologramCyan, Offset(bounds.width - thickness, bounds.height - cornerSize), androidx.compose.ui.geometry.Size(thickness, cornerSize))
            }
        }

        // Bounding Box / Target Overlay Interactive Control Deck
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, HologramCyan.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .testTag("bounding_box_toggle_card"),
            colors = CardDefaults.cardColors(containerColor = GlassBg.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Target Overlay Icon",
                        tint = if (showBoundingBoxes) HologramCyan else TextCoolGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "TARGET HUD TRACKER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "Render real-time on-device tracking grids & confidence scores",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextCoolGray,
                            fontSize = 10.sp
                        )
                    }
                }
                
                Switch(
                    checked = showBoundingBoxes,
                    onCheckedChange = { showBoundingBoxes = it },
                    modifier = Modifier.testTag("bounding_box_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = HologramCyan,
                        uncheckedThumbColor = TextCoolGray,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
            }
        }

        // Continuous Object Speaker Interactive Control Deck
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, NeonPurple.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .testTag("continuous_speaker_toggle_card"),
            colors = CardDefaults.cardColors(containerColor = GlassBg.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Speaker Icon",
                        tint = if (isAutoSpeakEnabled) NeonPurple else TextCoolGray,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "CONTINUOUS OBJECT SPEAKER",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 0.5.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "Summarize top 3 identified items via Text-To-Speech every 10 seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextCoolGray,
                            fontSize = 10.sp
                        )
                    }
                }
                
                Switch(
                    checked = isAutoSpeakEnabled,
                    onCheckedChange = { viewModel.toggleAutoSpeak() },
                    modifier = Modifier.testTag("continuous_speaker_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = NeonPurple,
                        uncheckedThumbColor = TextCoolGray,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                    )
                )
            }
        }

        // Lens quick commands trigger buttons
        Text(
            text = "LENS CONTROLLER INSTRUCTIONS",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.4f),
            letterSpacing = 1.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LensActionButton(
                title = "What is this?",
                icon = Icons.Default.HelpCenter,
                modifier = Modifier.weight(1f),
                onClick = {
                    executeScan(viewModel, selectedMockFrame, context, onCapturedImageChange, "Conduct a detailed analysis on this frame. Identify the primary objects, materials and background scene context.")
                }
            )

            LensActionButton(
                title = "Identify",
                icon = Icons.Default.Search,
                modifier = Modifier.weight(1f),
                onClick = {
                    executeScan(viewModel, selectedMockFrame, context, onCapturedImageChange, "Please conduct plant, animal or entity identification on this image. Identify genus, features and any hazard indicators.")
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LensActionButton(
                title = "Read Text",
                icon = Icons.Default.TextFields,
                modifier = Modifier.weight(1f),
                onClick = {
                    executeScan(viewModel, selectedMockFrame, context, onCapturedImageChange, "Perform OCR operations. Extract any clear textual characters, barcode values, digital digits, and transcribing it precisely.")
                }
            )

            LensActionButton(
                title = "Scan Product",
                icon = Icons.Default.QrCodeScanner,
                modifier = Modifier.weight(1f),
                onClick = {
                    executeScan(viewModel, selectedMockFrame, context, onCapturedImageChange, "Scan and identify this object as a standard retail product. Report names, details and potential barcode readings.")
                }
            )
        }

        // Sensory Frame Simulators
        Text(
            text = "TELEMETRY FEED EMULATOR",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.4f),
            letterSpacing = 1.sp
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .size(110.dp, 80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selectedMockFrame == null) HologramCyan.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.02f))
                        .border(1.dp, if (selectedMockFrame == null) HologramCyan else Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .clickable { selectedMockFrame = null }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = if (selectedMockFrame == null) HologramCyan else Color.White)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Live Lens", style = MaterialTheme.typography.labelSmall, color = if (selectedMockFrame == null) Color.White else TextCoolGray)
                    }
                }
            }

            items(mockFrames) { frame ->
                val isSelected = selectedMockFrame?.title == frame.title
                Box(
                    modifier = Modifier
                        .size(130.dp, 80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) HologramCyan.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.02f))
                        .border(1.dp, if (isSelected) HologramCyan else Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .clickable { selectedMockFrame = frame }
                        .padding(8.dp)
                        .testTag("telemetry_frame_" + frame.title.replace(" ", "_").lowercase()),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(frame.icon, fontSize = 20.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(frame.title, style = MaterialTheme.typography.labelSmall, color = if (isSelected) Color.White else TextCoolGray, maxLines = 1)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))
    }
}

// Conduct lens capturing sequence
private fun executeScan(
    viewModel: JarvisViewModel,
    mockFrame: MockFrame?,
    context: Context,
    onCapturedImageChange: (Bitmap) -> Unit,
    promptText: String
) {
    if (mockFrame != null) {
        // Create an organic simulated Bitmap matrix representing the target object
        val width = 300
        val height = 300
        val conf = Bitmap.Config.ARGB_8888
        val bitmap = Bitmap.createBitmap(width, height, conf)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint()
        paint.color = android.graphics.Color.DKGRAY
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        // Draw HUD details
        paint.color = android.graphics.Color.CYAN
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = 3f
        canvas.drawCircle(width / 2f, height / 2f, 80f, paint)
        canvas.drawRect(40f, 40f, (width - 40).toFloat(), (height - 40).toFloat(), paint)

        // Bind and run analysis
        onCapturedImageChange(bitmap)
        viewModel.setActiveTab("CHAT")
        viewModel.processPrompt(promptText, bitmap)
    } else {
        // If live camera, generate target tracking mock overlay bitmap directly to test multimodality correctly
        val width = 256
        val height = 256
        val config = Bitmap.Config.ARGB_8888
        val bmp = Bitmap.createBitmap(width, height, config)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint()
        paint.color = android.graphics.Color.BLACK
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.color = android.graphics.Color.argb(255, 0, 240, 255)
        paint.style = android.graphics.Paint.Style.STROKE
        paint.strokeWidth = 4f
        canvas.drawCircle(width / 2f, height / 2f, 70f, paint)

        onCapturedImageChange(bmp)
        viewModel.setActiveTab("CHAT")
        viewModel.processPrompt(promptText, bmp)
    }
}

@Composable
fun LensActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .border(1.dp, HologramCyan.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .testTag("lens_btn_" + title.replace("?", "").replace(" ", "_").lowercase()),
        colors = ButtonDefaults.buttonColors(
            containerColor = HologramCyan.copy(alpha = 0.08f),
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = HologramCyan,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
