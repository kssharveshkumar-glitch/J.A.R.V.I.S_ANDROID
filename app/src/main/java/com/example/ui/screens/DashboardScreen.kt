package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.JarvisViewModel
import com.example.ui.SystemCommand
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// Holographic Cyber Vibe Theme Color Definitions
val CyberGreen = Color(0xFF00FF66)
val CyberOrange = Color(0xFFEA580C)
val CyberRed = Color(0xFFEF4444)
val CyberYellow = Color(0xFFEAB308)
val CyberBlue = Color(0xFF00D1FF)
val DeepBlack = Color(0xFF020205)
val CyberMutedGreen = Color(0xFF064E3B)
val CyberTerminalGray = Color(0xFF1E293B)
val GlowGreenAlpha = Color(0x3300FF66)

// Advanced Evolving Colors for Central Reactor
val ElectricMagenta = Color(0xFFFF007F)
val ElectricPurple = Color(0xFF8B5CF6)
val ElectricCyan = Color(0xFF00E5FF)
val BrightGold = Color(0xFFFFD700)

@Composable
fun DashboardScreen(viewModel: JarvisViewModel, onLaunchCommand: (SystemCommand) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Collect stats from ViewModel
    val battery by viewModel.batteryPercent.collectAsState()
    val ram by viewModel.ramPercent.collectAsState()
    val storage by viewModel.storagePercent.collectAsState()
    val cpuTemp by viewModel.cpuTemp.collectAsState()
    val netSpeed by viewModel.networkSpeed.collectAsState()
    val isListening by viewModel.isVoiceListening.collectAsState()

    // Advanced dynamic layout and transparency parameters
    val scaleMult by viewModel.uiScaleMultiplier.collectAsState()
    val glassOpacity by viewModel.uiGlassAlpha.collectAsState()
    val isCameraBgEnabled by viewModel.isCameraBackgroundEnabled.collectAsState()

    // Prompt input state
    var textPromptInput by remember { mutableStateOf("") }

    // Diagnostic/Telemetry Ticking Log Feed state
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val activityLogs = remember {
        mutableStateListOf(
            "[${timeFormatter.format(Date())}] SYSTEM INITIALIZED",
            "[${timeFormatter.format(Date())}] CORE SYSTEMS: ONLINE",
            "[${timeFormatter.format(Date())}] MEM: CHECK OK",
            "[${timeFormatter.format(Date())}] DATABASE SYNC: COMPLETE",
            "[${timeFormatter.format(Date())}] THREAT SCAN: CLEAR",
            "[${timeFormatter.format(Date())}] J.A.R.V.I.S LISTENING..."
        )
    }

    // Dynamic ticking loops to append holographic console diagnostic updates
    LaunchedEffect(Unit) {
        viewModel.refreshStats(context)
        val phrases = listOf(
            "DIAGNOSTIC: MULTI-BAND SWEEP COMPLETE",
            "SECURITY: ENCRYPTION LINK RE-KEYED",
            "THERMALS: STABLE OPERATING TEMPERATURES",
            "CORES: RE-CALIBRATING REACTOR MATRIX",
            "UPLINK: SHARVESH MAIN NET CONNECTED",
            "DATA: MEMORY GRID BUFFER PURGED",
            "NETWORK: INCOMING FIREWALL SHIELD RE-ARMED",
            "PROTOCOL: DETECTED SHARVESH ADMIN OVERLAY"
        )
        while (true) {
            delay(5000)
            val timestamp = timeFormatter.format(Date())
            activityLogs.add("[$timestamp] ${phrases.random()}")
            if (activityLogs.size > 8) {
                activityLogs.removeAt(0)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isCameraBgEnabled) Color.Transparent else DeepBlack)
            .graphicsLayer {
                scaleX = scaleMult
                scaleY = scaleMult
                clip = false
            }
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Sci-Fi Header Block
        HudHeader(
            modelText = "J.A.R.V.I.S • MK X.01",
            titleText = "J.A.R.V.I.S",
            statusText = "ONLINE",
            subtitleText = "Just A Rather Very Intelligent System"
        )

        // 2. Main Concentric Holographic Radar/Core (The Arc Reactor Orbit visualizer)
        HolographicRadarCore(isListening = isListening)

        // Rows content for Monitor Telemetry & Log
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Column 1: System Monitor Progress Indicators
            Column(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HudCard(title = "SYSTEM MONITOR") {
                    SystemMonitorItem(label = "CPU", value = "47%", progress = 0.47f, color = CyberRed)
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemMonitorItem(label = "GPU", value = "51%", progress = 0.51f, color = CyberGreen)
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemMonitorItem(label = "MEMORY", value = "$ram%", progress = ram / 100f, color = CyberYellow)
                    Spacer(modifier = Modifier.height(10.dp))
                    SystemMonitorItem(label = "DISK", value = "$storage%", progress = storage / 100f, color = CyberGreen)

                    Divider(modifier = Modifier.padding(vertical = 12.dp), color = CyberGreen.copy(alpha = 0.2f), thickness = 0.5.dp)

                    // Additional text stats matching the original mockup UI list
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextRow(label = "NETWORK", value = "↑ 112 MB/s\n↓ 72 MB/s", alignStart = false, color = CyberBlue)
                        TextRow(label = "UPTIME", value = "23:17:22", color = CyberYellow)
                        TextRow(label = "POWER", value = "PCKG: ${battery}% | CPU: ${String.format("%.0f°C", cpuTemp)}")
                        TextRow(label = "STATUS", value = "OPTIMAL", color = CyberGreen, boldValue = true)
                    }
                }
            }

            // Column 2: Activity Log Widget
            Column(
                modifier = Modifier.weight(1.0f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HudCard(
                    title = "• ACTIVITY LOG",
                    headerRight = {
                        Text(
                            text = "CLEAR",
                            color = CyberGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { activityLogs.clear() }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activityLogs.forEach { logItem ->
                            val isListeningLog = logItem.contains("LISTENING")
                            Text(
                                text = logItem,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (isListeningLog) CyberOrange else CyberGreen.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Middle Commands row panel (Quick Access / Voice / Command Input)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Access Buttons Column
            Column(
                modifier = Modifier.weight(1.0f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudCard(title = "QUICK ACCESS") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        QuickAccessButton(title = "AI CORE", active = true) { viewModel.setActiveTab("CHAT") }
                        QuickAccessButton(title = "TACTICAL MAP") { /* Scrolls down */ }
                        QuickAccessButton(title = "SECURE COMMS") { onLaunchCommand(SystemCommand.OpenApp("whatsapp")) }
                        QuickAccessButton(title = "DIAGNOSTICS") { viewModel.refreshStats(context) }
                        QuickAccessButton(title = "DATA VAULT") { viewModel.setActiveTab("DATABASE") }
                        QuickAccessButton(title = "CONFIGURATION") { onLaunchCommand(SystemCommand.OpenApp("settings")) }
                    }
                }
            }

            // Voice Command Panel Column
            Column(
                modifier = Modifier.weight(1.1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudCard(title = "• VOICE COMMAND") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberGreen.copy(alpha = 0.04f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, CyberGreen.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Mic Indicator",
                            tint = CyberGreen,
                            modifier = Modifier
                                .size(28.dp)
                                .background(CyberGreen.copy(alpha = 0.1f), RoundedCornerShape(50.dp))
                                .padding(4.dp)
                        )
                        // Moving animated waveform block
                        AnimatedWaveformWidget(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp),
                            color = CyberGreen
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "SPEAK CLEARLY • J.A.R.V.I.S IS ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = CyberGreen,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 9.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "⎋ TUNE COMMAND MODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = CyberGreen.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 4. Command Input Core
                HudCard(title = "• COMMAND INPUT") {
                    OutlinedTextField(
                        value = textPromptInput,
                        onValueChange = { textPromptInput = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("terminal_dashboard_prompt_input"),
                        placeholder = {
                            Text(
                                "Type a command or question...",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = CyberGreen.copy(alpha = 0.4f),
                                fontSize = 11.sp
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = {
                            if (textPromptInput.isNotBlank()) {
                                viewModel.processPrompt(textPromptInput)
                                textPromptInput = ""
                            }
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = CyberGreen.copy(alpha = 0.3f),
                            focusedContainerColor = CyberTerminalGray,
                            unfocusedContainerColor = CyberTerminalGray.copy(alpha = 0.6f)
                        ),
                        trailingIcon = {
                            IconButton(onClick = {
                                if (textPromptInput.isNotBlank()) {
                                    viewModel.processPrompt(textPromptInput)
                                    textPromptInput = ""
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Send,
                                    contentDescription = "Send text prompt to Jarvis",
                                    tint = CyberGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (textPromptInput.isNotBlank()) {
                                viewModel.processPrompt(textPromptInput)
                                textPromptInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberMutedGreen),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .border(0.5.dp, CyberGreen, RoundedCornerShape(4.dp)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "EXECUTE",
                            color = CyberGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // SMART OFFLINE LOCAL INTERCEPT ENGINE
                HudCard(
                    title = "• SMART LOCAL INTERCEPT ENGINE"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STATUS: ONLINE • STANDALONE SECURE",
                                color = CyberBlue,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                            Text(
                                text = "BYPASS CLOUD: TRUE",
                                color = CyberGreen,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }

                        Divider(color = CyberBlue.copy(alpha = 0.2f), thickness = 0.5.dp)

                        Text(
                            text = "Say any of these natural language commands to trigger immediate local execution without internet roundtrips:",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )

                        // Intercept category chips / grid
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            LocalCommandRow("FLASHLIGHT", "\"turn on flashlight\", \"torch off\"")
                            LocalCommandRow("VOLUME", "\"volume up\", \"volume max\", \"volume 60%\"")
                            LocalCommandRow("BRIGHTNESS", "\"max brightness\", \"brightness 40%\"")
                            LocalCommandRow("SYSTEM APPS", "\"open camera\", \"open settings\", \"open gallery\"")
                            LocalCommandRow("HAPTICS", "\"vibrate short\", \"haptic tick\", \"vibrate pulse\"")
                            LocalCommandRow("TASK & NOTE", "\"add task buy milk\", \"add note call mom\"")
                            LocalCommandRow("ALARM & ALERTS", "\"set alarm at 08:30\", \"set reminder at 15:30\"")
                            LocalCommandRow("SEARCH LINK", "\"google apple stocks\", \"youtube acdc\"")
                            LocalCommandRow("HUD VISOR", "\"camera background\", \"tactical background\"")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // VOICE DIRECTIVE AUDIT LOG (LAST 5)
                HudCard(
                    title = "• VOICE DIRECTIVE AUDIT LOG",
                    headerRight = {
                        Text(
                            text = "CLEAR ALL",
                            color = CyberRed,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            modifier = Modifier
                                .clickable { viewModel.clearVoiceCommandLogs() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .border(0.5.dp, CyberRed.copy(alpha = 0.4f), RoundedCornerShape(3.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("clear_voice_directive_logs")
                        )
                    }
                ) {
                    val logs by viewModel.lastFiveVoiceCommandLogs.collectAsState()
                    if (logs.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp)
                                .testTag("voice_command_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = CyberGreen.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "AWAITING TELEMETRY DATA",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = CyberGreen.copy(alpha = 0.4f),
                                fontSize = 8.sp
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_command_logs_list"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            logs.forEach { logItem ->
                                VoiceCommandLogItemRow(logItem)
                            }
                        }
                    }
                }
            }
        }

        // 5. Threat Level & Tactical Dot Map Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Bottom Left: Threat diagnostics
            Column(
                modifier = Modifier.weight(0.9f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudCard(title = "▲ THREAT LEVEL") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(CyberYellow.copy(alpha = 0.08f), RoundedCornerShape(50.dp))
                                .border(1.dp, CyberYellow.copy(alpha = 0.5f), RoundedCornerShape(50.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "⨂",
                                color = CyberYellow,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "LOW",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = CyberYellow,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "All systems normal.\nNo active threats detected.",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CyberGreen,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 14.sp
                        )
                    }
                }
            }

            // Bottom Right: Vector Dot Matrix Map
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudCard(title = "• TACTICAL WORLD TRACKER") {
                    TacticalWorldDotMap(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                    )
                }
            }
        }

        // 6. Security Creator Verified Card Custom Credentials
        HudCard(title = "VERIFIED INVENTOR credentials") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(CyberGreen.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .border(0.5.dp, CyberGreen.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = "Verified Identity Key Icon",
                        tint = CyberGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "SYSTEM ARCHITECT & DEV",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 9.sp
                    )
                    Text(
                        text = "Sharvesh Kumar K.S.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Access node root authorization verified.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen.copy(alpha = 0.6f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // --- J.A.R.V.I.S MULTI-SYSTEM ADVANCED CONTROL PANEL ---
        val masterName by viewModel.masterName.collectAsState()
        val jarvisAccent by viewModel.jarvisAccent.collectAsState()
        val isMuted by viewModel.isMicrophoneMuted.collectAsState()
        val soundDeviceStatus by viewModel.soundDeviceStatus.collectAsState()
        val isPlanActive by viewModel.isPlanActive.collectAsState()
        val autonomousLogs by viewModel.autonomousLogs.collectAsState()
        val rttLatencyJitter by viewModel.rttLatencyJitter.collectAsState()
        val webcamStatus by viewModel.visualAwarenessMode.collectAsState()
        val terminalLogs by viewModel.terminalShellLogs.collectAsState()

        var userEditedName by remember { mutableStateOf(masterName) }
        var userEditedAccent by remember { mutableStateOf(jarvisAccent) }

        LaunchedEffect(masterName, jarvisAccent) {
            userEditedName = masterName
            userEditedAccent = jarvisAccent
        }

        HudCard(title = "⚙ J.A.R.V.I.S ADVANCED SYS-CONTROL GRID", glassAlpha = glassOpacity) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                
                // 1. ADAPTIVE/RESIZABLE UI & TRANSPARENCY MANUAL CALIBRATORS
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "▼ RESIZABLE HUD & GLASS DECK CALIBRATIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Glass Opacity: ${String.format("%.0f%%", glassOpacity * 100)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextCoolGray,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Slider(
                                value = glassOpacity,
                                onValueChange = { newVal ->
                                    viewModel.savePreferences(
                                        context = context,
                                        name = masterName,
                                        accent = jarvisAccent,
                                        glassAlpha = newVal,
                                        scale = scaleMult
                                    )
                                },
                                valueRange = 0.2f..1.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyberGreen,
                                    activeTrackColor = CyberGreen,
                                    inactiveTrackColor = CyberGreen.copy(alpha = 0.15f)
                                ),
                                modifier = Modifier.height(28.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HUD Scale Mult: ${String.format("%.1fx", scaleMult)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextCoolGray,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Slider(
                                value = scaleMult,
                                onValueChange = { newVal ->
                                    viewModel.savePreferences(
                                        context = context,
                                        name = masterName,
                                        accent = jarvisAccent,
                                        glassAlpha = glassOpacity,
                                        scale = newVal
                                    )
                                },
                                valueRange = 0.7f..1.3f,
                                colors = SliderDefaults.colors(
                                    thumbColor = CyberGreen,
                                    activeTrackColor = CyberGreen,
                                    inactiveTrackColor = CyberGreen.copy(alpha = 0.15f)
                                ),
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }
                }

                Divider(color = CyberGreen.copy(alpha = 0.1f), thickness = 0.5.dp)

                // 2. PERSISTENT SYSTEM PROFILE MEMORY (LOCAL DB/PREFS SECURED)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "▼ PERSISTENT BIOMETRIC PROFILE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    
                    OutlinedTextField(
                        value = userEditedName,
                        onValueChange = { userEditedName = it },
                        label = { Text("Master Account Identity Name", color = CyberGreen.copy(alpha = 0.5f), fontSize = 10.sp) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontFamily = FontFamily.Monospace),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = CyberGreen.copy(alpha = 0.25f),
                            focusedLabelColor = CyberGreen
                        )
                    )

                    OutlinedTextField(
                        value = userEditedAccent,
                        onValueChange = { userEditedAccent = it },
                        label = { Text("Jarvis Speech Accent Synthesis", color = CyberGreen.copy(alpha = 0.5f), fontSize = 10.sp) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White, fontFamily = FontFamily.Monospace),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = CyberGreen.copy(alpha = 0.25f),
                            focusedLabelColor = CyberGreen
                        )
                    )

                    Text(
                        text = "▼ ACTIVE VOICE ACCENT PRESETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen.copy(alpha = 0.7f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val voicePresets = listOf(
                            "British (Paul Bettany Voice)",
                            "American Male (Robotic Style)",
                            "Irish Accent (F.R.I.D.A.Y Voice)",
                            "Australian Accent (OzTech Voice)",
                            "Indian Accent (Support Voice)",
                            "Deep Cyborg Space Drone",
                            "Futuristic Hologram AI"
                        )
                        voicePresets.forEach { preset ->
                            val isSelected = userEditedAccent.trim().lowercase() == preset.trim().lowercase()
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) CyberGreen.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.02f),
                                        RoundedCornerShape(4.dp)
                                    )
                                    .border(
                                        width = 0.5.dp,
                                        color = if (isSelected) CyberGreen else CyberGreen.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        userEditedAccent = preset
                                        viewModel.savePreferences(
                                            context = context,
                                            name = userEditedName,
                                            accent = preset,
                                            glassAlpha = glassOpacity,
                                            scale = scaleMult
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = preset.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isSelected) CyberGreen else Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            viewModel.savePreferences(
                                context = context,
                                name = userEditedName,
                                accent = userEditedAccent,
                                glassAlpha = glassOpacity,
                                scale = scaleMult
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberMutedGreen.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth().height(28.dp).border(0.5.dp, CyberGreen, RoundedCornerShape(4.dp)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "SYNC & COMMIT BIOMETRIC PROFILE",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = CyberGreen,
                            fontSize = 9.sp
                        )
                    }
                }

                Divider(color = CyberGreen.copy(alpha = 0.1f), thickness = 0.5.dp)

                // 3. LOW LATENCY VOICE CONVERSATION PORTAL & SOUNDDEVICE MONITORING
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "▼ ULTRA-LOW LATENCY REAL-TIME VOICE GRID",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberGreen.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                            .border(0.5.dp, CyberGreen.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(if (isMuted) CyberRed.copy(alpha = 0.2f) else CyberGreen.copy(alpha = 0.1f), CircleShape)
                                .border(1.dp, if (isMuted) CyberRed else CyberGreen, CircleShape)
                                .clickable {
                                    viewModel.toggleMicrophoneMute(context)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Toggle Mute",
                                tint = if (isMuted) CyberRed else CyberGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMuted) "SOUNDDEVICE LINK: MUTED" else "SOUNDDEVICE LINK: CALIBRATED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMuted) CyberRed else CyberGreen,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            Text(
                                text = soundDeviceStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextCoolGray,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, CyberBlue.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                            .padding(6.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(CyberGreen, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LATENCY JITTER REPORT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberBlue,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(
                                text = rttLatencyJitter,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Divider(color = CyberGreen.copy(alpha = 0.1f), thickness = 0.5.dp)

                // 3B. TACTICAL VISOR OVERLAY GRID (CAMERA BACKGROUND)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "▼ TACTICAL VISOR OVERLAY (CAMERA BACKGROUND)",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberGreen.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                            .border(0.5.dp, CyberGreen.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(if (isCameraBgEnabled) CyberGreen.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.02f), CircleShape)
                                .border(1.dp, if (isCameraBgEnabled) CyberGreen else CyberGreen.copy(alpha = 0.25f), CircleShape)
                                .clickable {
                                    viewModel.toggleCameraBackground(context)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCameraBgEnabled) Icons.Default.CameraAlt else Icons.Default.VideocamOff,
                                contentDescription = "Toggle Camera Background",
                                tint = if (isCameraBgEnabled) CyberGreen else TextCoolGray,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCameraBgEnabled) "TACTICAL FEED: TRANSMITTING" else "TACTICAL FEED: OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCameraBgEnabled) CyberGreen else TextCoolGray,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            Text(
                                text = if (isCameraBgEnabled) "Using live back camera as HUD background portal" else "Using classic sci-fi holographic grid background",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextCoolGray,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Divider(color = CyberGreen.copy(alpha = 0.1f), thickness = 0.5.dp)

                // 4. INTERACTIVE UNIX SHELL / LOCAL SYSTEM CONTROL COMMANDS
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "▼ INTERACTIVE LOCAL TERMINAL / SYSTEM SHELL",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Execute manual commands like: ls, sysinfo, compile, plan, clear",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextCoolGray,
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace
                    )

                    var simTerminalInput by remember { mutableStateOf("") }
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                            .border(1.dp, CyberGreen.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            terminalLogs.takeLast(8).forEach { logLine ->
                                Text(
                                    text = logLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (logLine.startsWith("$")) CyberBlue else CyberGreen
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = simTerminalInput,
                            onValueChange = { simTerminalInput = it },
                            placeholder = { Text("root@jarvis:~$", color = CyberGreen.copy(alpha = 0.3f), fontSize = 10.sp) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontFamily = FontFamily.Monospace),
                            modifier = Modifier.weight(1f).height(46.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (simTerminalInput.isNotBlank()) {
                                    viewModel.executeTerminalSimCommand(simTerminalInput)
                                    simTerminalInput = ""
                                }
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberGreen,
                                unfocusedBorderColor = CyberGreen.copy(alpha = 0.2f)
                            )
                        )
                        Button(
                            onClick = {
                                if (simTerminalInput.isNotBlank()) {
                                    viewModel.executeTerminalSimCommand(simTerminalInput)
                                    simTerminalInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberMutedGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.height(38.dp).border(0.5.dp, CyberGreen, RoundedCornerShape(4.dp)),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("RUN", color = CyberGreen, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Divider(color = CyberGreen.copy(alpha = 0.1f), thickness = 0.5.dp)

                // 5. AUTONOMOUS TASK PLANNER SEQUENCE VIEWER
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "▼ AUTONOMOUS PLANNING ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        if (isPlanActive) {
                            CircularProgressIndicator(
                                color = CyberOrange,
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.dp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberOrange.copy(alpha = 0.02f), RoundedCornerShape(4.dp))
                            .border(0.5.dp, CyberOrange.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            autonomousLogs.forEach { log ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "• ",
                                        color = CyberOrange,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp
                                    )
                                    Text(
                                        text = log,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.runAutonomousPlannerSimulation() },
                        enabled = !isPlanActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberOrange.copy(alpha = 0.15f),
                            disabledContainerColor = CyberOrange.copy(alpha = 0.05f)
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.fillMaxWidth().height(28.dp).border(0.5.dp, if (isPlanActive) CyberOrange.copy(alpha = 0.3f) else CyberOrange, RoundedCornerShape(4.dp)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = if (isPlanActive) "PLANNING ACTIVE..." else "CALIBRATE AUTONOMOUS STACKS",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isPlanActive) CyberOrange.copy(alpha = 0.6f) else CyberOrange,
                            fontSize = 9.sp
                        )
                    }
                }

                Divider(color = CyberGreen.copy(alpha = 0.1f), thickness = 0.5.dp)

                // 6. VISUAL AWARENESS & ADVANCED FILE SAMPLER SYSTEM
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "▼ DYNAMIC CAM SCANNER & ADVANCED FILE HANDLER",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.toggleVisualAwareness() },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(28.dp).border(0.5.dp, CyberBlue, RoundedCornerShape(4.dp)),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("TOGGLE CAM SYNC", color = CyberBlue, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        }

                        Button(
                            onClick = {
                                viewModel.executeTerminalSimCommand("explain code")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberGreen.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.weight(1f).height(28.dp).border(0.5.dp, CyberGreen.copy(alpha = 0.7f), RoundedCornerShape(4.dp)),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("SCAN FILES/PDF/CODE", color = CyberGreen, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                        }
                    }

                    // Status output displays
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LENS PREVIEW FEED: $webcamStatus",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (webcamStatus.contains("ACTIVE")) CyberGreen else TextCoolGray,
                            fontSize = 7.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Shutdown action bypass
        Button(
            onClick = { onLaunchCommand(SystemCommand.CloseApp) },
            colors = ButtonDefaults.buttonColors(containerColor = CyberRed.copy(alpha = 0.15f)),
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .border(0.5.dp, CyberRed, RoundedCornerShape(4.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = "Exit icon",
                    tint = CyberRed,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "INITIATE CORES SHUTDOWN",
                    color = CyberRed,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 7. Dynamic Hud Parameters SubFooter
        FooterTelemetrySpecs()
    }
}

// Custom Sci-Fi UI Border Wrapper Card
@Composable
fun HudCard(
    title: String,
    glassAlpha: Float = 0.85f,
    headerRight: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = CyberGreen.copy(alpha = 0.4f * glassAlpha),
                shape = RoundedCornerShape(4.dp)
            ),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(
            containerColor = DeepBlack.copy(alpha = glassAlpha)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = CyberGreen,
                    letterSpacing = 1.sp
                )
                if (headerRight != null) {
                    headerRight()
                }
            }
            // Card Content
            content()
        }
    }
}

// Header Area Component matching "J.A.R.V.I.S. • MK X.01" Top HUD bar in mockup image
@Composable
fun HudHeader(
    modelText: String,
    titleText: String,
    statusText: String,
    subtitleText: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, CyberGreen.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .background(CyberGreen.copy(alpha = 0.02f))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "◿  $modelText",
                style = MaterialTheme.typography.labelSmall,
                color = CyberGreen.copy(alpha = 0.6f),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val heartbeatTime = remember {
                    val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                    sdf.format(Date())
                }
                var liveClock by remember { mutableStateOf(heartbeatTime) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1000)
                        liveClock = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                    }
                }
                Text(
                    text = liveClock,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(CyberGreen, RoundedCornerShape(50.dp))
                )
            }
        }
        Divider(modifier = Modifier.padding(vertical = 4.dp), color = CyberGreen.copy(alpha = 0.2f), thickness = 0.5.dp)
        Text(
            text = subtitleText.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = CyberGreen,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            fontSize = 9.sp,
            letterSpacing = 1.5.sp
        )
    }
}

// Breathtaking Concentric Holographic Rotating Radar Core (Original mockup center circular holographic scan)
@Composable
fun HolographicRadarCore(isListening: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "HudeRadar")

    // Dynamic rotation animations representing diagnostics & orbits
    val rotationAngle1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate1"
    )
    val rotationAngle2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotate2"
    )
    val rotationAngleFast by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotateFast"
    )
    val rotationAngleSlow by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(38000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotateSlow"
    )
    val rotationAngleMedium by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotateMedium"
    )
    val pulseRatio by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp),
        contentAlignment = Alignment.Center
    ) {
        // Core diagnostic circles drawing
        Canvas(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f)
        ) {
            val centerLoc = center
            val baseRadius = size.minDimension / 2.1f * pulseRatio

            // Outer Orbit bounds 5% opacity cyan helper line
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.08f),
                radius = baseRadius,
                center = centerLoc,
                style = Stroke(width = 1.dp.toPx())
            )

            // 1. Core sweeps of many different evolving holographic colors (rotate1 & rotateSlow)
            rotate(rotationAngle1) {
                // Vibrant gold and red sweeps
                drawArc(
                    color = BrightGold,
                    startAngle = 10f,
                    sweepAngle = 40f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 0.95f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 0.95f, baseRadius * 0.95f)
                )
                drawArc(
                    color = CyberRed,
                    startAngle = 75f,
                    sweepAngle = 45f,
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 0.95f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 0.95f, baseRadius * 0.95f)
                )
                drawArc(
                    color = ElectricMagenta,
                    startAngle = 150f,
                    sweepAngle = 55f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 0.95f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 0.95f, baseRadius * 0.95f)
                )
                drawArc(
                    color = ElectricPurple,
                    startAngle = 240f,
                    sweepAngle = 60f,
                    useCenter = false,
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 0.95f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 0.95f, baseRadius * 0.95f)
                )
                drawArc(
                    color = CyberBlue,
                    startAngle = 310f,
                    sweepAngle = 35f,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 0.95f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 0.95f, baseRadius * 0.95f)
                )
            }

            rotate(rotationAngleSlow) {
                // Secondary outer color sweeps moving reverse. Red, Orange, and Green.
                drawArc(
                    color = CyberOrange,
                    startAngle = 15f,
                    sweepAngle = 50f,
                    useCenter = false,
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 1.0f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 1.0f, baseRadius * 1.0f)
                )
                drawArc(
                    color = CyberGreen,
                    startAngle = 170f,
                    sweepAngle = 75f,
                    useCenter = false,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 1.0f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 1.0f, baseRadius * 1.0f)
                )
                drawArc(
                    color = ElectricCyan,
                    startAngle = 280f,
                    sweepAngle = 60f,
                    useCenter = false,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    size = size * 1.0f,
                    topLeft = centerLoc - androidx.compose.ui.geometry.Offset(baseRadius * 1.0f, baseRadius * 1.0f)
                )
            }

            // 2. High-Tech Orbiting Dot Particles (Stardust/Quantum Energy orbiting around the core)
            rotate(rotationAngleFast) {
                val orbitRadiusFactor1 = 0.88f
                // We plot multiple colorful dots that orbit around the core representing running analytical tasks
                val dotColors = listOf(ElectricMagenta, BrightGold, ElectricCyan, CyberGreen, CyberRed)
                dotColors.forEachIndexed { index, color ->
                    val angleOffsetRad = Math.toRadians((index * (360.0 / dotColors.size)).toDouble())
                    val dotRadius = baseRadius * orbitRadiusFactor1
                    val dX = (centerLoc.x + Math.cos(angleOffsetRad) * dotRadius).toFloat()
                    val dY = (centerLoc.y + Math.sin(angleOffsetRad) * dotRadius).toFloat()
                    drawCircle(
                        color = color,
                        radius = 3.5.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(dX, dY)
                    )
                    // Faded small tail of light on outer orbit
                    val tailAngleRad = angleOffsetRad - Math.toRadians(12.0)
                    val tX = (centerLoc.x + Math.cos(tailAngleRad) * dotRadius).toFloat()
                    val tY = (centerLoc.y + Math.sin(tailAngleRad) * dotRadius).toFloat()
                    drawCircle(
                        color = color.copy(alpha = 0.4f),
                        radius = 2.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(tX, tY)
                    )
                }
            }

            // Secondary nested inner tracking circles rotates in the opposite direction
            rotate(rotationAngle2) {
                drawCircle(
                    color = ElectricCyan.copy(alpha = 0.3f),
                    radius = baseRadius * 0.8f,
                    center = centerLoc,
                    style = Stroke(width = 1.dp.toPx())
                )
                // Concentric inner arc notch indicators of different telemetry colors
                for (angle in 0 until 360 step 20) {
                    val angleRad = Math.toRadians(angle.toDouble())
                    val r1 = baseRadius * 0.77f
                    val r2 = baseRadius * 0.83f
                    val sX = (centerLoc.x + Math.cos(angleRad) * r1).toFloat()
                    val sY = (centerLoc.y + Math.sin(angleRad) * r1).toFloat()
                    val eX = (centerLoc.x + Math.cos(angleRad) * r2).toFloat()
                    val eY = (centerLoc.y + Math.sin(angleRad) * r2).toFloat()

                    // Assign evolving color scheme to notches
                    val notchColor = when {
                        angle < 120 -> CyberGreen.copy(alpha = 0.6f)
                        angle < 240 -> ElectricCyan.copy(alpha = 0.6f)
                        else -> BrightGold.copy(alpha = 0.6f)
                    }

                    drawLine(
                        color = notchColor,
                        start = androidx.compose.ui.geometry.Offset(sX, sY),
                        end = androidx.compose.ui.geometry.Offset(eX, eY),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }

            // Central core circular crosshair targeting guides in Electric Cyan
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.18f),
                radius = baseRadius * 0.55f,
                center = centerLoc,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Dynamic grid telemetry markings
            val rMax = baseRadius * 0.92f
            drawLine(
                color = ElectricCyan.copy(alpha = 0.2f),
                start = androidx.compose.ui.geometry.Offset(centerLoc.x - rMax, centerLoc.y),
                end = androidx.compose.ui.geometry.Offset(centerLoc.x + rMax, centerLoc.y),
                strokeWidth = 0.5.dp.toPx()
            )
            drawLine(
                color = ElectricCyan.copy(alpha = 0.2f),
                start = androidx.compose.ui.geometry.Offset(centerLoc.x, centerLoc.y - rMax),
                end = androidx.compose.ui.geometry.Offset(centerLoc.x, centerLoc.y + rMax),
                strokeWidth = 0.5.dp.toPx()
            )

            // Inner primary circular core reactor node - TRANSFORMS INTO THE BEAUTIFUL "BLUE BALL" SYSTEM CORE
            // Soft glowing Electric Cyan & Deep Royal Blue radial gradient of extraordinary beauty
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricCyan.copy(alpha = 0.75f), CyberBlue.copy(alpha = 0.35f), Color.Transparent),
                    center = centerLoc,
                    radius = baseRadius * 0.45f
                ),
                radius = baseRadius * 0.5f
            )

            // Double solid inner glass bounding rings in vibrant CyberBlue
            drawCircle(
                color = CyberBlue.copy(alpha = 0.7f),
                radius = baseRadius * 0.38f,
                center = centerLoc,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.85f),
                radius = baseRadius * 0.35f,
                center = centerLoc,
                style = Stroke(width = 1.0.dp.toPx())
            )

            // Concentric white-hot energy core inside the center of the blue ball engine for physical depth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), ElectricCyan.copy(alpha = 0.3f), Color.Transparent),
                    center = centerLoc,
                    radius = baseRadius * 0.18f
                ),
                radius = baseRadius * 0.18f
            )
        }

        // Concentric Central Core HUD text - layered gracefully above the blue ball core
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "SYSTEM ANALYSIS",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan.copy(alpha = 0.7f),
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "J.A.R.V.I.S",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White,
                fontSize = 18.sp,
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "REACTOR POWER\nMAXIMAL",
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan.copy(alpha = 0.8f),
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                textAlign = TextAlign.Center,
                lineHeight = 10.sp
            )
        }

        // Bottom subtext mapping "● LISTENING..." status indicator
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-4).dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                color = if (isListening) CyberRed else CyberGreen,
                                shape = RoundedCornerShape(50.dp)
                            )
                    )
                    Text(
                        text = if (isListening) "LISTENING" else "STANDBY ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = if (isListening) CyberRed else CyberGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                }

                // Decorative waveform divider in text symbols resembling screenshot
                Text(
                    text = "нннннııIıIıIıııннн",
                    color = CyberGreen.copy(alpha = 0.4f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

// System monitor custom item with narrow sleek telemetry bar
@Composable
fun SystemMonitorItem(
    label: String,
    value: String,
    progress: Float,
    color: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1200, easing = EaseOutCubic),
        label = "MetricAnim"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = Color.White.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        // Modern slim bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(2.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress)
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}

// Outlined generic info row
@Composable
fun TextRow(
    label: String,
    value: String,
    alignStart: Boolean = true,
    color: Color = CyberGreen,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = if (alignStart) Alignment.CenterVertically else Alignment.Top
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 9.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = color,
            fontWeight = if (boldValue) FontWeight.Bold else FontWeight.Normal,
            fontSize = 9.sp,
            textAlign = TextAlign.End
        )
    }
}

// Quick Access custom Green button mimicking rounded capsule from mockup
@Composable
fun QuickAccessButton(
    title: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .border(
                width = 0.5.dp,
                color = if (active) CyberGreen else CyberGreen.copy(alpha = 0.3f),
                shape = RoundedCornerShape(15.dp)
            )
            .background(
                color = if (active) CyberMutedGreen.copy(alpha = 0.3f) else Color.Transparent,
                shape = RoundedCornerShape(15.dp)
            )
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .testTag("diag_quick_access_" + title.replace(" ", "_").lowercase()),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 1.sp
        )
    }
}

// Glowing live audio waveform widget
@Composable
fun AnimatedWaveformWidget(
    modifier: Modifier = Modifier,
    color: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Oscilloscope")
    val ticker by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Ticker"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val barCount = 18
        val gap = 4.dp.toPx()
        val totalGaps = (barCount - 1) * gap
        val barWidth = (width - totalGaps) / barCount

        for (i in 0 until barCount) {
            val angle = i * 0.45f + ticker
            val sineVal = Math.sin(angle.toDouble()).toFloat()
            val cosVal = Math.cos((angle * 1.5).toDouble()).toFloat()
            // Random jitter representation
            val rawFactor = (sineVal + cosVal) / 2f
            val factor = Math.abs(rawFactor).coerceIn(0.1f, 1f)

            val x = i * (barWidth + gap)
            val barHeight = height * factor
            val y = (height - barHeight) / 2f

            drawRect(
                color = color.copy(alpha = (0.3f + 0.7f * factor)),
                topLeft = androidx.compose.ui.geometry.Offset(x, y),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
            )
        }
    }
}

// Breathtaking Vector Dot-Matrix World Map Canvas plotter
@Composable
fun TacticalWorldDotMap(modifier: Modifier = Modifier) {
    val worldMapPattern = remember {
        listOf(
            "          ....                        ......                 ....... ",
            "       ..........                     .........           ........... ",
            "     ..............                  ...........         ............",
            "    ................                .............       ............ ",
            "    ................           ...................     ............. ",
            "     ..............            ....................     ...........  ",
            "       ..........              .....................     .........   ",
            "         ......                 ...................       .......    ",
            "          ....                   .................         .....     ",
            "          ...                      .............                     ",
            "           .                         .........                       ",
            "                                       .....              ........   ",
            "                                        ...              ..........  ",
            "                                         .                ........   ",
            "                                                             ..      "
        )
    }

    Canvas(modifier = modifier.background(Color.Transparent)) {
        val rows = worldMapPattern.size
        val cols = worldMapPattern[0].length
        val cellWidth = size.width / cols
        val cellHeight = size.height / rows

        for (r in 0 until rows) {
            val line = worldMapPattern[r]
            for (c in 0 until line.length) {
                if (c < line.length && line[c] == '.') {
                    val cx = c * cellWidth + cellWidth / 2f
                    val cy = r * cellHeight + cellHeight / 2f
                    // Plot highly-detailed green tracking pixels
                    drawCircle(
                        color = CyberGreen.copy(alpha = 0.5f),
                        radius = 1.2.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                }
            }
        }
    }
}

// SubFooter with advanced cyber telemetry credentials matching mockup parameters
@Composable
fun FooterTelemetrySpecs() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "SECURITY LEVEL: MAXIMUM  •  ENCRYPTION: AES-256  •  ACCESS: JARVIS  •  DEFENSES: ACTIVE  •  PROTOCOL: ACTIVE",
            style = MaterialTheme.typography.labelSmall,
            color = CyberGreen.copy(alpha = 0.4f),
            fontFamily = FontFamily.Monospace,
            fontSize = 7.5.sp,
            textAlign = TextAlign.Center,
            letterSpacing = 0.5.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "VER. 6.1.4  •  PROTOCOL ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = CyberGreen,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .background(CyberGreen, RoundedCornerShape(50.dp))
            )
        }
    }
}

@Composable
fun VoiceCommandLogItemRow(log: com.example.data.database.VoiceCommandLog) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val timeStr = timeFormatter.format(Date(log.timestamp))

    val statusColor = when {
        log.status.startsWith("EXECUTED") -> CyberGreen
        log.status.startsWith("RESPONDED") -> CyberBlue
        log.status.startsWith("FAILED") -> CyberRed
        log.status == "PENDING" -> CyberYellow
        else -> Color.White
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.02f), RoundedCornerShape(4.dp))
            .border(0.5.dp, CyberGreen.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .padding(8.dp)
            .testTag("voice_command_log_item_${log.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[$timeStr]",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    fontFamily = FontFamily.Monospace,
                    color = CyberGreen.copy(alpha = 0.6f)
                )
            )

            Box(
                modifier = Modifier
                    .background(statusColor.copy(alpha = 0.12f), RoundedCornerShape(3.dp))
                    .border(0.5.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = log.status,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = log.command,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = Color.White
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LocalCommandRow(category: String, examples: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CyberBlue.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
            .border(0.5.dp, CyberBlue.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .padding(vertical = 5.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = category,
            color = CyberBlue,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontSize = 8.5.sp,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = examples,
            color = Color.White.copy(alpha = 0.85f),
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
