package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.JarvisViewModel
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(
    viewModel: JarvisViewModel,
    attachedImage: Bitmap?,
    onClearAttachedImage: () -> Unit,
    onTriggerSpeech: () -> Unit,
    onStopSpeech: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val chatMessages by viewModel.chatHistory.collectAsState()
    val isResponding by viewModel.isResponding.collectAsState()
    val isListening by viewModel.isVoiceListening.collectAsState()
    val selectedModel by viewModel.selectedModel.collectAsState()

    var textInput by remember { mutableStateFlowOf("") }
    val listState = rememberLazyListState()

    // Auto-scroll on new message arrives
    LaunchedEffect(chatMessages.size, isResponding) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Futuristic Screen Header with Model Toggle Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FuturisticHeader(
                title = "CORE TERMINAL",
                subtitle = "NEURAL LOGS LINK"
            )

            // Database trash icon to wipe history
            IconButton(
                onClick = { viewModel.clearHistory() },
                modifier = Modifier.testTag("clear_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Clear History",
                    tint = NeonRed.copy(alpha = 0.8f)
                )
            }
        }

        // Model Selector segmental scrollable tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(8.dp))
                .border(0.5.dp, HologramCyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .horizontalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "gemini-3.5-flash" to "3.5 Flash",
                "gemini-2.5-flash-lite" to "2.5 Flash Lite",
                "gemini-2.5-flash" to "2.5 Flash",
                "gemma-4-26b" to "Gemma 4 26B",
                "gemma-4-31b" to "Gemma 4 31B",
                "gemini-3.1-pro-preview" to "3.1 Pro (Reasoning)",
                "gemini-3.1-flash-lite-preview" to "3.1 Flash Lite",
                "gemini-2.5-flash-image" to "2.5 Flash Image",
                "gemini-3.1-flash-image-preview" to "3.1 Flash Image Pro"
            ).forEach { (modelId, display) ->
                val isSelected = selectedModel == modelId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSelected) HologramCyan.copy(alpha = 0.15f) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) HologramCyan.copy(alpha = 0.6f) else Color.Transparent,
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { viewModel.setSelectedModel(modelId) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = display,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Color.White else TextCoolGray,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Action warning notice for APK build extraction security
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .background(Color(0x22FF1744), RoundedCornerShape(8.dp))
                .border(0.5.dp, NeonRed.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = NeonRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Proto security active: API key is isolated inside BuildConfig.",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (chatMessages.isEmpty()) {
                item {
                    EmptyChatGreeting()
                }
            } else {
                items(chatMessages) { message ->
                    ChatMessageBubble(message)
                }
            }

            if (isResponding) {
                item {
                    JarvisThinkingLoadingIndicator()
                }
            }
        }

        // Attached image preview footer panel
        if (attachedImage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(GlassBg, RoundedCornerShape(12.dp))
                    .border(0.5.dp, HologramCyan.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = attachedImage.asImageBitmap(),
                        contentDescription = "Attached visual frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "IMAGE ATTACHMENT LOADED",
                            style = MaterialTheme.typography.labelSmall,
                            color = HologramCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Ready to analyze image on send...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextCoolGray
                        )
                    }
                    IconButton(
                        onClick = onClearAttachedImage,
                        modifier = Modifier.testTag("clear_attachment_preview")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear image",
                            tint = NeonRed
                        )
                    }
                }
            }
        }

        // Interactive inputs bar row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Speech activation/listening trigger ring
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) Brush.radialGradient(listOf(NeonPurple, NeonPurple.copy(alpha = 0.2f)))
                        else Brush.radialGradient(listOf(HologramCyan.copy(alpha = 0.1f), Color.Transparent))
                    )
                    .border(
                        width = 1.dp,
                        color = if (isListening) NeonPurple else HologramCyan.copy(alpha = 0.3f),
                        shape = CircleShape
                    )
                    .clickable {
                        if (isListening) onStopSpeech() else onTriggerSpeech()
                    }
                    .testTag("terminal_microphone_trigger"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Voice assistant trigger",
                    tint = if (isListening) Color.White else HologramCyan,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Text input container with glass borders
            TextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = {
                    Text(
                        text = "Initialize terminal query...",
                        color = TextCoolGray.copy(alpha = 0.7f),
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                HologramCyan.copy(alpha = 0.4f),
                                HologramCyan.copy(alpha = 0.05f)
                            )
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("terminal_text_input"),
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = TextCyber,
                    focusedContainerColor = GlassBg,
                    unfocusedContainerColor = GlassBg,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (textInput.isNotBlank() || attachedImage != null) {
                            viewModel.processPrompt(textInput, attachedImage)
                            textInput = ""
                            onClearAttachedImage()
                        }
                    }
                ),
                maxLines = 3
            )

            // Submit chevron arrow
            IconButton(
                onClick = {
                    if (textInput.isNotBlank() || attachedImage != null) {
                        viewModel.processPrompt(textInput, attachedImage)
                        textInput = ""
                        onClearAttachedImage()
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(HologramCyan.copy(alpha = 0.1f))
                    .border(0.5.dp, HologramCyan.copy(alpha = 0.3f), CircleShape)
                    .testTag("terminal_submit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Trigger neural transmit",
                    tint = HologramCyan
                )
            }
        }
    }
}

@Composable
fun EmptyChatGreeting() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(HologramCyan.copy(alpha = 0.05f), CircleShape)
                .border(1.dp, HologramCyan.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap(), // placeholder safe
                contentDescription = null,
                modifier = Modifier.size(50.dp) // customized logo or drawing later
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "J.A.R.V.I.S ONLINE",
            style = MaterialTheme.typography.titleLarge,
            fontFamily = FontFamily.Monospace,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .background(HologramCyan.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                .border(0.5.dp, HologramCyan.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "DEVELOPED BY SHARVESH KUMAR K.S.",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = HologramCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Initialize query via text entry or holographic voice channel. Fully integrated automation services are operational.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextCoolGray,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun ChatMessageBubble(message: com.example.data.database.ChatMessage) {
    val isJarvis = message.sender == "jarvis"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = if (isJarvis) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Column(
            horizontalAlignment = if (isJarvis) Alignment.Start else Alignment.End
        ) {
            // Speaker label
            Text(
                text = if (isJarvis) "⚡ J.A.R.V.I.S." else "⚡ USER CORE",
                style = MaterialTheme.typography.labelSmall,
                color = if (isJarvis) HologramCyan else NeonPurple,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
            )

            // Bubble layout
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .background(
                        if (isJarvis) GlassBg
                        else HologramCyan.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isJarvis) 0.dp else 16.dp,
                            bottomEnd = if (isJarvis) 16.dp else 0.dp
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (isJarvis) HologramCyan.copy(alpha = 0.25f) else NeonPurple.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isJarvis) 0.dp else 16.dp,
                            bottomEnd = if (isJarvis) 16.dp else 0.dp
                        )
                    )
                    .padding(12.dp)
            ) {
                Column {
                    if (message.imagePath != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.3f))
                                .padding(bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = HologramCyan,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        lineHeight = 22.sp
                    )
                }
            }
        }
    }
}

@Composable
fun JarvisThinkingLoadingIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(NeonPurple, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Analyzing uplink data grids...",
            style = MaterialTheme.typography.labelSmall,
            color = NeonPurple,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
    }
}

// Simple state flow modifier helper
fun mutableStateFlowOf(init: String): MutableState<String> {
    return mutableStateOf(init)
}
