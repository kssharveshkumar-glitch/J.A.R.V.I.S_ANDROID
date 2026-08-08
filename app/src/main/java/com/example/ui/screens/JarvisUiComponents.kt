package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HologramCyan.copy(alpha = 0.5f),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(borderColor, borderColor.copy(alpha = 0.05f))
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = GlassBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            content()
        }
    }
}

@Composable
fun AnimatedOrb(
    modifier: Modifier = Modifier,
    isResponding: Boolean = false,
    isListening: Boolean = false,
    onClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "OrbGlow")
    
    // Scale pulse
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isResponding) 600 else if (isListening) 1200 else 2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ScaleScale"
    )

    // Inner rotation
    val angleRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isResponding) 1500 else 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AngleRotation"
    )

    // Glowing shadow blur radius
    val blurRadius = if (isResponding) 24.dp else if (isListening) 16.dp else 8.dp

    Box(
        modifier = modifier
            .size(140.dp)
            .clickable(onClick = onClick)
            .testTag("animated_arc_reactor_orb"),
        contentAlignment = Alignment.Center
    ) {
        // Glowing Background Aura
        Box(
            modifier = Modifier
                .size(100.dp)
                .align(Alignment.Center)
                .alpha(0.3f)
                .blur(blurRadius)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (isListening) NeonPurple else if (isResponding) NeonRed else HologramCyan,
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(50.dp)
                )
        )

        // Arc Reactor Rings Canvas drawing
        Canvas(
            modifier = Modifier
                .size(110.dp * scale)
                .align(Alignment.Center)
        ) {
            val ringColor = when {
                isResponding -> NeonRed
                isListening -> NeonPurple
                else -> HologramCyan
            }

            // Draw outer segmented ring
            drawCircle(
                color = ringColor.copy(alpha = 0.2f),
                radius = size.minDimension / 2.2f,
                style = Stroke(width = 2.dp.toPx())
            )

            // Draw rotating inner telemetry markings
            rotate(angleRotation) {
                // Outer dashes
                for (i in 0 until 360 step 30) {
                    val angleRad = Math.toRadians(i.toDouble())
                    val len = 8.dp.toPx()
                    val gap = 12.dp.toPx()
                    val rOuter = size.minDimension / 2.2f
                    val rInner = rOuter - len

                    val startX = (center.x + Math.cos(angleRad) * rInner).toFloat()
                    val startY = (center.y + Math.sin(angleRad) * rInner).toFloat()
                    val endX = (center.x + Math.cos(angleRad) * rOuter).toFloat()
                    val endY = (center.y + Math.sin(angleRad) * rOuter).toFloat()

                    drawLine(
                        color = ringColor,
                        start = androidx.compose.ui.geometry.Offset(startX, startY),
                        end = androidx.compose.ui.geometry.Offset(endX, endY),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                // Inner core core notches
                for (i in 0 until 360 step 15) {
                    val angleRad = Math.toRadians(i.toDouble() + 15)
                    val len = 4.dp.toPx()
                    val rOuter = size.minDimension / 3.0f
                    val rInner = rOuter - len

                    val startX = (center.x + Math.cos(angleRad) * rInner).toFloat()
                    val startY = (center.y + Math.sin(angleRad) * rInner).toFloat()
                    val endX = (center.x + Math.cos(angleRad) * rOuter).toFloat()
                    val endY = (center.y + Math.sin(angleRad) * rOuter).toFloat()

                    drawLine(
                        color = ringColor.copy(alpha = 0.6f),
                        start = androidx.compose.ui.geometry.Offset(startX, startY),
                        end = androidx.compose.ui.geometry.Offset(endX, endY),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // Center glowing core circle
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, ringColor, Color.Transparent),
                    center = center,
                    radius = size.minDimension / 6f
                ),
                radius = size.minDimension / 4.5f
            )

            // Dynamic voice visualizer waves
            if (isListening || isResponding) {
                val waveCount = 3
                for (w in 0 until waveCount) {
                    val scaleOffset = (scale - 0.95f) * (w + 1)
                    drawCircle(
                        color = ringColor.copy(alpha = (0.4f - w * 0.12f).coerceAtLeast(0f)),
                        radius = (size.minDimension / 1.8f) + (scaleOffset * 60f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun FuturisticHeader(
    title: String,
    subtitle: String = "SYSTEM INTERFACE"
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(HologramCyan, shape = RoundedCornerShape(50.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = HologramCyan,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun GridHudBackground(
    modifier: Modifier = Modifier,
    cameraBackground: @Composable (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
        if (cameraBackground != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                cameraBackground()
            }
            // Put a subtle dark semi-transparent tint over the camera feed to keep the HUD highly readable
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val gridStep = 40.dp.toPx()
                    val alpha = 0.08f
                // Vertical lines
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        color = HologramCyan,
                        start = androidx.compose.ui.geometry.Offset(x, 0f),
                        end = androidx.compose.ui.geometry.Offset(x, size.height),
                        strokeWidth = 0.5.dp.toPx(),
                        alpha = alpha
                    )
                    x += gridStep
                }
                // Horizontal lines
                var y = 0f
                while (y < size.height) {
                    drawLine(
                        color = HologramCyan,
                        start = androidx.compose.ui.geometry.Offset(0f, y),
                        end = androidx.compose.ui.geometry.Offset(size.width, y),
                        strokeWidth = 0.5.dp.toPx(),
                        alpha = alpha
                    )
                    y += gridStep
                }

                // ELEGANT DARK CONCENTRIC TELEMETRY HUD CIRCLES
                val centerOffset = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension / 1.3f
                
                // Outer circle (10% opacity)
                drawCircle(
                    color = HologramCyan.copy(alpha = 0.08f),
                    radius = maxRadius,
                    center = centerOffset,
                    style = Stroke(width = 1.dp.toPx())
                )
                
                // Inner center ring (4% opacity)
                drawCircle(
                    color = HologramCyan.copy(alpha = 0.04f),
                    radius = maxRadius * 0.75f,
                    center = centerOffset,
                    style = Stroke(width = 1.dp.toPx())
                )

                // DECORATIVE HUD CORNER ELEMENTS (rounded-bl-3xl pattern from design)
                val cornerLen = 96.dp.toPx()
                
                // Bottom-Left Bracket
                val blPath = Path().apply {
                    moveTo(0f, size.height - cornerLen)
                    lineTo(0f, size.height - 24.dp.toPx())
                    quadraticTo(0f, size.height, 24.dp.toPx(), size.height)
                    lineTo(cornerLen, size.height)
                }
                drawPath(
                    path = blPath,
                    color = HologramCyan.copy(alpha = 0.15f),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Bottom-Right Bracket
                val brPath = Path().apply {
                    moveTo(size.width, size.height - cornerLen)
                    lineTo(size.width, size.height - 24.dp.toPx())
                    quadraticTo(size.width, size.height, size.width - 24.dp.toPx(), size.height)
                    lineTo(size.width - cornerLen, size.height)
                }
                drawPath(
                    path = brPath,
                    color = HologramCyan.copy(alpha = 0.15f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        )
        content()
    }
}

@Composable
fun TopHudBar(
    viewModel: com.example.ui.JarvisViewModel
) {
    val ramPercent by viewModel.ramPercent.collectAsState()
    val cpuTemp by viewModel.cpuTemp.collectAsState()
    val batteryPercent by viewModel.batteryPercent.collectAsState()
    val customApiKey by viewModel.customApiKey.collectAsState()

    var showKeyDialog by remember { mutableStateOf(false) }

    // Dynamic presentation metrics
    val ramUsedGb = (ramPercent * 0.08f).coerceAtLeast(1.2f)
    val formattedTime = remember {
        val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        sdf.format(java.util.Date())
    }

    val isLocalServerEnabled by viewModel.isLocalServerEnabled.collectAsState()
    val localServerUrl by viewModel.localServerUrl.collectAsState()
    val isOfflineBrainEnabled by viewModel.isOfflineBrainEnabled.collectAsState()

    if (showKeyDialog) {
        val context = LocalContext.current
        var modeSelection by remember {
            mutableStateOf(
                when {
                    isOfflineBrainEnabled -> "offline"
                    isLocalServerEnabled -> "local_server"
                    else -> "cloud"
                }
            )
        }
        var tempUrl by remember { mutableStateOf(localServerUrl) }
        var tempKey by remember { mutableStateOf(customApiKey) }

        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            title = {
                Text(
                    text = "JARVIS CORE RUNNING MODES",
                    color = HologramCyan,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    letterSpacing = 1.sp,
                    fontFamily = FontFamily.Monospace
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Configure how your loyal AI processes requests. Choose to run via Cloud, Local Server, or 100% Offline.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )

                    // Mode selections
                    listOf(
                        "cloud" to "Cloud Engine (Gemini API)",
                        "local_server" to "Local LLM Server (Ollama / LM Studio)",
                        "offline" to "Offline Standalone AI Brain"
                    ).forEach { (modeId, modeTitle) ->
                        val isSelected = modeSelection == modeId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) HologramCyan.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.03f),
                                    RoundedCornerShape(8.dp)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) HologramCyan else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { modeSelection = modeId }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .border(1.5.dp, if (isSelected) HologramCyan else Color.White.copy(alpha = 0.4f), CircleShape)
                                    .padding(3.dp)
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(HologramCyan, CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = modeTitle,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (modeSelection == "cloud") {
                        Text(
                            text = "Cloud Mode requires a Gemini API key. If left blank, Jarvis will attempt to resolve the system's default key.",
                            color = TextCoolGray,
                            fontSize = 11.sp
                        )
                        TextField(
                            value = tempKey,
                            onValueChange = { tempKey = it },
                            placeholder = {
                                Text("AIzaSy...", color = Color.White.copy(alpha = 0.3f), fontSize = 13.sp)
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                                focusedIndicatorColor = HologramCyan,
                                unfocusedIndicatorColor = Color.White.copy(alpha = 0.15f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, HologramCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .testTag("manual_api_key_field")
                        )
                    }

                    if (modeSelection == "local_server") {
                        Text(
                            text = "Provide your PC's IP address and local LLM runner port (e.g. 11434 for Ollama, 1234 for LM Studio).",
                            color = TextCoolGray,
                            fontSize = 11.sp
                        )
                        TextField(
                            value = tempUrl,
                            onValueChange = { tempUrl = it },
                            placeholder = {
                                Text("http://192.168.1.15:11434", color = Color.White.copy(alpha = 0.3f), fontSize = 13.sp)
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                                focusedIndicatorColor = HologramCyan,
                                unfocusedIndicatorColor = Color.White.copy(alpha = 0.15f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, HologramCyan.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .testTag("manual_local_url_field")
                        )
                        Text(
                            text = "💡 Local server must accept network requests. E.g. set OLLAMA_HOST=0.0.0.0 environment variable.",
                            color = Color(0xFFFBBF24),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    if (modeSelection == "offline") {
                        Text(
                            text = "Standalone Offline Mode runs completely offline without network access or LLM servers. Voice actions map straight to local hardware tasks instantly!",
                            color = Color(0xFF4ADE80),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (modeSelection) {
                            "offline" -> {
                                viewModel.saveOfflineBrainConfig(context, true)
                                viewModel.saveLocalServerConfig(context, false, tempUrl)
                            }
                            "local_server" -> {
                                viewModel.saveOfflineBrainConfig(context, false)
                                viewModel.saveLocalServerConfig(context, true, tempUrl)
                            }
                            "cloud" -> {
                                viewModel.saveOfflineBrainConfig(context, false)
                                viewModel.saveLocalServerConfig(context, false, tempUrl)
                                viewModel.saveApiKey(context, tempKey)
                            }
                        }
                        showKeyDialog = false
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = HologramCyan,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("save_api_key_button")
                ) {
                    Text("SAVE CONFIG", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showKeyDialog = false
                    }
                ) {
                    Text("CANCEL", color = NeonRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            containerColor = DarkBg,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.5.dp, HologramCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(16.dp))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "SYSTEM STATUS",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = HologramCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(Color(0xFF4ADE80), RoundedCornerShape(50.dp))
                        )
                        Text(
                            text = "PWR $batteryPercent%",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(Color(0xFFFBBF24), RoundedCornerShape(50.dp))
                        )
                        Text(
                            text = String.format("RAM %.1fGB", ramUsedGb),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IconButton(
                    onClick = { showKeyDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.05f), CircleShape)
                        .border(1.dp, if (customApiKey.isNotEmpty()) Color(0xFF4ADE80).copy(alpha = 0.4f) else HologramCyan.copy(alpha = 0.2f), CircleShape)
                        .testTag("key_config_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = "Config Key",
                        tint = if (customApiKey.isNotEmpty()) Color(0xFF4ADE80) else HologramCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = String.format("TEMP %.0f°C", cpuTemp),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = TextCoolGray,
                        fontSize = 11.sp
                    )
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}
