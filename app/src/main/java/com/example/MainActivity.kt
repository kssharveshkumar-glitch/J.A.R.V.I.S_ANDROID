package com.example

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.database.AppDatabase
import com.example.data.database.AssistantRepository
import com.example.ui.JarvisViewModel
import com.example.ui.JarvisViewModelFactory
import com.example.ui.SystemCommand
import com.example.ui.screens.*
import com.example.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.UnsupportedEncodingException
import java.net.URLEncoder
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private lateinit var db: AppDatabase
    private lateinit var repository: AssistantRepository
    private val viewModel: JarvisViewModel by viewModels {
        JarvisViewModelFactory(repository)
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    // Multimodal Captured Base64 helper image
    private var capturedImageState = mutableStateOf<Bitmap?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Init databases local persistence
        db = AppDatabase.getDatabase(this)
        repository = AssistantRepository(db)

        // Init hardware control wrappers
        initializeSpeechEngine()
        try {
            tts = TextToSpeech(this, this)
        } catch (e: Exception) {
            Log.e("MainActivity", "TTS initialization failed: ${e.message}", e)
            tts = null
        }

        // Listen VM command pipeline events
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.commandFlow.collect { cmd ->
                    executeAgentCommand(cmd)
                }
            }
        }

        // Periodically refresh battery stat metrics
        viewModel.refreshStats(this)

        setContent {
            MyApplicationTheme {
                MainAppLayout()
            }
        }
    }

    private fun initializeSpeechEngine() {
        try {
            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {}
                        override fun onBeginningOfSpeech() {}
                        override fun onRmsChanged(rmsdB: Float) {}
                        override fun onBufferReceived(buffer: ByteArray?) {}
                        override fun onEndOfSpeech() {
                            viewModel.setVoiceListening(false)
                        }
                        override fun onError(error: Int) {
                            viewModel.setVoiceListening(false)
                            val errorMsg = when(error) {
                                SpeechRecognizer.ERROR_NO_MATCH -> "No speech matching grid detected, Sir."
                                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Sensory pipelines are busy, Sir."
                                else -> "Speech decoding disrupted, Sir code: $error."
                            }
                            Log.w("MainActivity", "Speech Error: $errorMsg")
                        }
                        override fun onResults(results: Bundle?) {
                            viewModel.setVoiceListening(false)
                            val data = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val phrase = data?.firstOrNull()
                            if (!phrase.isNullOrBlank()) {
                                viewModel.processPrompt(phrase, capturedImageState.value)
                                capturedImageState.value = null // reset image state on send
                            }
                        }
                        override fun onPartialResults(partialResults: Bundle?) {}
                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }
            } else {
                Log.w("MainActivity", "Speech Recognition is not available on this device.")
            }
        } catch (e: Throwable) {
            Log.e("MainActivity", "Failed to initialize SpeechRecognizer engine", e)
            speechRecognizer = null
        }
    }

    private fun startListeningVoice() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try {
            viewModel.setVoiceListening(true)
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            viewModel.setVoiceListening(false)
            Toast.makeText(this, "Speech diagnostics not ready.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopListeningVoice() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            // ignore failure
        }
        viewModel.setVoiceListening(false)
    }

    private fun executeAgentCommand(command: SystemCommand) {
        val context = this
        when (command) {
            is SystemCommand.ToggleFlashlight -> {
                val camManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                try {
                    val cameraId = camManager.cameraIdList.firstOrNull()
                    if (cameraId != null) {
                        camManager.setTorchMode(cameraId, command.turnOn)
                    }
                } catch (e: Exception) {
                    Log.e("MainActivity", "Toggling flashlight failed", e)
                }
            }
            is SystemCommand.OpenApp -> {
                handleAppLaunch(command.target)
            }
            is SystemCommand.Speak -> {
                applyVoiceAccent()
                tts?.speak(command.text, TextToSpeech.QUEUE_FLUSH, null, "JrvsTtsSpeech")
            }
            is SystemCommand.CreateNote -> {
                Toast.makeText(context, "Note logged: ${command.title}", Toast.LENGTH_SHORT).show()
            }
            is SystemCommand.CreateTask -> {
                Toast.makeText(context, "Task logged: ${command.title}", Toast.LENGTH_SHORT).show()
            }
            is SystemCommand.CreateReminder -> {
                Toast.makeText(context, "Reminder logged: ${command.title} at ${command.time}", Toast.LENGTH_SHORT).show()
            }
            is SystemCommand.SendWhatsApp -> {
                sendWhatsAppText(command.message)
            }
            is SystemCommand.Navigate -> {
                try {
                    val encoded = URLEncoder.encode(command.destination, "UTF-8")
                    val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encoded")).apply {
                        setPackage("com.google.android.apps.maps")
                    }
                    startActivity(mapIntent)
                } catch (e: Exception) {
                    try {
                        val encoded = URLEncoder.encode(command.destination, "UTF-8")
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")))
                    } catch (ex: Exception) {
                        // fallback
                    }
                }
            }
            is SystemCommand.WebSearch -> {
                try {
                    val encoded = URLEncoder.encode(command.query, "UTF-8")
                    val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                        putExtra(SearchManager.QUERY, command.query)
                    }
                    startActivity(searchIntent)
                } catch (e: Exception) {
                    try {
                        val encoded = URLEncoder.encode(command.query, "UTF-8")
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")))
                    } catch (ex: Exception) {
                        // fallback
                    }
                }
            }
            is SystemCommand.YouTubeSearch -> {
                try {
                    val encoded = URLEncoder.encode(command.query, "UTF-8")
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$encoded")))
                } catch (e: Exception) {
                    // ignore
                }
            }
            is SystemCommand.CloseApp -> {
                try {
                    finishAndRemoveTask()
                } catch (e: Exception) {
                    finish()
                }
            }
        }
    }

    private fun handleAppLaunch(targetName: String) {
        val pm = packageManager
        try {
            val intent = when (targetName.lowercase().trim()) {
                "camera" -> Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                "gallery" -> Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
                "settings" -> Intent(android.provider.Settings.ACTION_SETTINGS)
                "calculator" -> {
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_CALCULATOR)
                    }
                }
                "contacts" -> Intent(Intent.ACTION_VIEW, Uri.parse("content://contacts/people"))
                "whatsapp" -> pm.getLaunchIntentForPackage("com.whatsapp") ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com"))
                "chrome" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                "youtube" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                else -> pm.getLaunchIntentForPackage(targetName) ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$targetName"))
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            Log.e("MainActivity", "Error launching target flow: ", e)
            Toast.makeText(this, "Target diagnostics bypass not available.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendWhatsAppText(message: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            `package` = "com.whatsapp"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: Exception) {
            try {
                val encoded = URLEncoder.encode(message, "UTF-8")
                val waWebUri = Uri.parse("https://api.whatsapp.com/send?text=$encoded")
                startActivity(Intent(Intent.ACTION_VIEW, waWebUri))
            } catch (ex: Exception) {
                Toast.makeText(this, "WhatsApp link failed to instantiate.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun applyVoiceAccent() {
        val textToSpeech = tts ?: return
        val currentAccent = try { viewModel.jarvisAccent.value } catch (e: Exception) { "British" }
        
        try {
            // Reset to defaults
            textToSpeech.setPitch(1.0f)
            textToSpeech.setSpeechRate(1.0f)
            textToSpeech.setLanguage(Locale.US)
            
            val voices = try { textToSpeech.voices } catch (ex: Exception) { null }
            
            when {
                currentAccent.contains("British", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale.UK)
                    textToSpeech.setPitch(0.85f)
                    textToSpeech.setSpeechRate(1.05f)
                    if (!voices.isNullOrEmpty()) {
                        val matchingVoice = voices.find { voice ->
                            val nameLower = voice.name.lowercase()
                            voice.locale.language == Locale.UK.language &&
                            (nameLower.contains("male") || nameLower.contains("-m-") || nameLower.contains("m-local"))
                        } ?: voices.find { voice -> voice.locale.language == Locale.UK.language }
                        if (matchingVoice != null) {
                            textToSpeech.voice = matchingVoice
                        }
                    }
                }
                currentAccent.contains("Irish", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale("en", "IE"))
                    textToSpeech.setPitch(1.15f)
                    textToSpeech.setSpeechRate(1.02f)
                    if (!voices.isNullOrEmpty()) {
                        val matchingVoice = voices.find { voice ->
                            voice.locale.country.lowercase() == "ie" &&
                            voice.name.lowercase().contains("female")
                        } ?: voices.find { voice -> voice.locale.country.lowercase() == "ie" }
                        if (matchingVoice != null) {
                            textToSpeech.voice = matchingVoice
                        }
                    }
                }
                currentAccent.contains("Australian", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale("en", "AU"))
                    textToSpeech.setPitch(0.95f)
                    textToSpeech.setSpeechRate(1.00f)
                    if (!voices.isNullOrEmpty()) {
                        val matchingVoice = voices.find { voice ->
                            voice.locale.country.lowercase() == "au"
                        }
                        if (matchingVoice != null) {
                            textToSpeech.voice = matchingVoice
                        }
                    }
                }
                currentAccent.contains("American", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale.US)
                    textToSpeech.setPitch(1.0f)
                    textToSpeech.setSpeechRate(1.08f)
                    if (!voices.isNullOrEmpty()) {
                        val matchingVoice = voices.find { voice ->
                            voice.locale.language == Locale.US.language &&
                            voice.name.lowercase().contains("male")
                        } ?: voices.find { voice -> voice.locale.language == Locale.US.language }
                        if (matchingVoice != null) {
                            textToSpeech.voice = matchingVoice
                        }
                    }
                }
                currentAccent.contains("Indian", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale("en", "IN"))
                    textToSpeech.setPitch(0.95f)
                    textToSpeech.setSpeechRate(1.02f)
                    if (!voices.isNullOrEmpty()) {
                        val matchingVoice = voices.find { voice ->
                            voice.locale.country.lowercase() == "in"
                        }
                        if (matchingVoice != null) {
                            textToSpeech.voice = matchingVoice
                        }
                    }
                }
                currentAccent.contains("Cyborg", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale.US)
                    textToSpeech.setPitch(0.55f)
                    textToSpeech.setSpeechRate(0.85f)
                }
                currentAccent.contains("Hologram", ignoreCase = true) -> {
                    textToSpeech.setLanguage(Locale.US)
                    textToSpeech.setPitch(1.45f)
                    textToSpeech.setSpeechRate(1.15f)
                }
                else -> {
                    textToSpeech.setLanguage(Locale.US)
                    textToSpeech.setPitch(0.85f)
                    textToSpeech.setSpeechRate(1.05f)
                    if (!voices.isNullOrEmpty()) {
                        val maleVoice = voices.find { voice ->
                            val nameLower = voice.name.lowercase()
                            (nameLower.contains("male") || nameLower.contains("-m-") || nameLower.contains("m-local")) &&
                            (voice.locale.language == Locale.US.language || voice.locale.language == "en")
                        } ?: voices.find { voice -> voice.name.lowercase().contains("male") }
                        if (maleVoice != null) {
                            textToSpeech.voice = maleVoice
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error applying voice accent preset", e)
        }
    }

    override fun onInit(status: Int) {
        try {
            if (status == TextToSpeech.SUCCESS) {
                applyVoiceAccent()
                tts?.speak(
                    "Jarvis is online. Systems fully operational, Sir.",
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "InitSpeechSpk"
                )
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Error in onInit of TTS", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            speechRecognizer?.destroy()
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            // ignore
        }
    }

    // Centered Scaffold Composer UI Layout
    @Composable
    fun MainAppLayout() {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            viewModel.loadApiKey(context)
            viewModel.loadPreferences(context)
        }

        val activeTab by viewModel.activeTab.collectAsState()
        val isVoiceListening by viewModel.isVoiceListening.collectAsState()
        val isResponding by viewModel.isResponding.collectAsState()

        val capturedImage by capturedImageState

        GridHudBackground {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent, // Transparent edge limits
                topBar = {
                    TopHudBar(viewModel = viewModel)
                },
                bottomBar = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlassBg)
                            .border(
                                width = 1.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(HologramCyan.copy(alpha = 0.25f), Color.Transparent)
                                ),
                                shape = RoundedCornerShape(0.dp)
                            )
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tab HUD Metric
                            NavBarIcon(
                                title = "HUD Core",
                                icon = Icons.Default.Hvac,
                                isActive = activeTab == "HUD",
                                onClick = { viewModel.setActiveTab("HUD") }
                            )

                            // Tab Chat log
                            NavBarIcon(
                                title = "Terminal",
                                icon = Icons.Default.Terminal,
                                isActive = activeTab == "CHAT",
                                onClick = { viewModel.setActiveTab("CHAT") }
                            )

                            // CENTRAL GLOWING PULSATING REACTOR ORB
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .offset(y = (-14).dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AnimatedOrb(
                                    isResponding = isResponding,
                                    isListening = isVoiceListening,
                                    onClick = {
                                        if (isVoiceListening) stopListeningVoice() else startListeningVoice()
                                    }
                                )
                            }

                            // Tab Vision scan
                            NavBarIcon(
                                title = "Lens Preview",
                                icon = Icons.Default.CenterFocusWeak,
                                isActive = activeTab == "CAMERA",
                                onClick = { viewModel.setActiveTab("CAMERA") }
                            )

                            // Tab local database storage
                            NavBarIcon(
                                title = "SHARVESH DB",
                                icon = Icons.Default.Dns,
                                isActive = activeTab == "DATABASE",
                                onClick = { viewModel.setActiveTab("DATABASE") }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeTab) {
                        "HUD" -> DashboardScreen(
                            viewModel = viewModel,
                            onLaunchCommand = { executeAgentCommand(it) }
                        )
                        "CHAT" -> ChatScreen(
                            viewModel = viewModel,
                            attachedImage = capturedImage,
                            onClearAttachedImage = { capturedImageState.value = null },
                            onTriggerSpeech = { startListeningVoice() },
                            onStopSpeech = { stopListeningVoice() }
                        )
                        "CAMERA" -> VisionScreen(
                            viewModel = viewModel,
                            onCapturedImageChange = { capturedImageState.value = it }
                        )
                        "DATABASE" -> DatabaseScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }

    @Composable
    fun NavBarIcon(
        title: String,
        icon: ImageVector,
        isActive: Boolean,
        onClick: () -> Unit
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp, horizontal = 12.dp)
                .testTag("nav_bar_item_" + title.replace(" ", "_").lowercase()),
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isActive) HologramCyan else TextCoolGray,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = if (isActive) Color.White else TextCoolGray,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
