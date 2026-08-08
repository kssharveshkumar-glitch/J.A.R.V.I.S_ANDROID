package com.example

import android.Manifest
import android.app.SearchManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Preview
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.example.util.LocalObjectDetector
import com.example.util.DetectedObjectInfo
import androidx.compose.ui.text.font.FontFamily
import android.media.AudioManager
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build
import android.os.VibrationEffect
import android.provider.AlarmClock
import android.view.WindowManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.UnsupportedEncodingException
import java.net.URLEncoder
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private val viewModel: JarvisViewModel by viewModels {
        JarvisViewModelFactory(applicationContext)
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null

    // Multimodal Captured Base64 helper image
    private var capturedImageState = mutableStateOf<Bitmap?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Init hardware control wrappers
        initializeSpeechEngine()
        try {
            tts = TextToSpeech(this, this)
        } catch (e: Throwable) {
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
            is SystemCommand.SetVolume -> {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val streamType = AudioManager.STREAM_MUSIC
                val maxVolume = audioManager.getStreamMaxVolume(streamType)
                when (command.level.lowercase()) {
                    "up" -> {
                        audioManager.adjustStreamVolume(streamType, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                        Toast.makeText(context, "Volume increased, Sir.", Toast.LENGTH_SHORT).show()
                    }
                    "down" -> {
                        audioManager.adjustStreamVolume(streamType, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                        Toast.makeText(context, "Volume decreased, Sir.", Toast.LENGTH_SHORT).show()
                    }
                    "mute", "zero" -> {
                        audioManager.setStreamVolume(streamType, 0, AudioManager.FLAG_SHOW_UI)
                        Toast.makeText(context, "Audio channels muted, Sir.", Toast.LENGTH_SHORT).show()
                    }
                    "max" -> {
                        audioManager.setStreamVolume(streamType, maxVolume, AudioManager.FLAG_SHOW_UI)
                        Toast.makeText(context, "Audio set to maximum capacity, Sir.", Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        val pct = command.level.replace("%", "").toIntOrNull()
                        if (pct != null && pct in 0..100) {
                            val target = (maxVolume * (pct / 100f)).toInt()
                            audioManager.setStreamVolume(streamType, target, AudioManager.FLAG_SHOW_UI)
                            Toast.makeText(context, "Volume set to $pct%, Sir.", Toast.LENGTH_SHORT).show()
                        } else {
                            audioManager.adjustStreamVolume(streamType, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                        }
                    }
                }
            }
            is SystemCommand.TriggerVibration -> {
                try {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vibratorManager.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    
                    when (command.type.lowercase()) {
                        "short", "tick" -> {
                            vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                        "long", "heavy" -> {
                            vibrator.vibrate(VibrationEffect.createOneShot(800, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                        "pulse", "double" -> {
                            val timings = longArrayOf(0, 150, 100, 150)
                            val amplitudes = intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                        }
                        else -> {
                            vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
                        }
                    }
                    Toast.makeText(context, "Haptic grid diagnostic executed, Sir.", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Log.e("MainActivity", "Failed to vibrate", e)
                }
            }
            is SystemCommand.MakeCall -> {
                try {
                    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:${command.phoneNumber}")
                    }
                    startActivity(dialIntent)
                    Toast.makeText(context, "Opening communication link, Sir.", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to launch communication dialer.", Toast.LENGTH_SHORT).show()
                }
            }
            is SystemCommand.SendSMS -> {
                try {
                    val smsUri = Uri.parse("smsto:${command.number}")
                    val smsIntent = Intent(Intent.ACTION_SENDTO, smsUri).apply {
                        putExtra("sms_body", command.message)
                    }
                    startActivity(smsIntent)
                    Toast.makeText(context, "Preparing encrypted SMS dispatch, Sir.", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Failed to initialize SMS dispatch.", Toast.LENGTH_SHORT).show()
                }
            }
            is SystemCommand.SetAlarm -> {
                try {
                    val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_HOUR, command.hour)
                        putExtra(AlarmClock.EXTRA_MINUTES, command.minute)
                        putExtra(AlarmClock.EXTRA_MESSAGE, command.label)
                        putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                    }
                    startActivity(alarmIntent)
                    Toast.makeText(context, "Scheduling alarm for ${String.format("%02d:%02d", command.hour, command.minute)}, Sir.", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "AlarmClock API is unresponsive on this platform, Sir.", Toast.LENGTH_SHORT).show()
                }
            }
            is SystemCommand.SetBrightness -> {
                try {
                    val layoutParams = window.attributes
                    when (command.level.lowercase()) {
                        "max", "full", "100" -> {
                            layoutParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                            Toast.makeText(context, "Optic luminance set to max capacity, Sir.", Toast.LENGTH_SHORT).show()
                        }
                        "min", "dim", "0" -> {
                            layoutParams.screenBrightness = 0.05f
                            Toast.makeText(context, "Night mode optic override active, Sir.", Toast.LENGTH_SHORT).show()
                        }
                        "medium", "half", "50" -> {
                            layoutParams.screenBrightness = 0.5f
                            Toast.makeText(context, "Luminance stabilized at 50%, Sir.", Toast.LENGTH_SHORT).show()
                        }
                        else -> {
                            val pct = command.level.replace("%", "").toFloatOrNull()
                            if (pct != null && pct in 0f..100f) {
                                layoutParams.screenBrightness = pct / 100f
                                Toast.makeText(context, "Luminance updated to $pct%, Sir.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    window.attributes = layoutParams
                } catch (e: Exception) {
                    Log.e("MainActivity", "Failed to adjust brightness", e)
                }
            }
            is SystemCommand.MediaControl -> {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                try {
                    when (command.action.lowercase()) {
                        "play" -> {
                            val keyEventDown = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PLAY)
                            val keyEventUp = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PLAY)
                            audioManager.dispatchMediaKeyEvent(keyEventDown)
                            audioManager.dispatchMediaKeyEvent(keyEventUp)
                            Toast.makeText(context, "Resuming media playback stream, Sir.", Toast.LENGTH_SHORT).show()
                        }
                        "pause" -> {
                            val keyEventDown = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE)
                            val keyEventUp = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE)
                            audioManager.dispatchMediaKeyEvent(keyEventDown)
                            audioManager.dispatchMediaKeyEvent(keyEventUp)
                            Toast.makeText(context, "Media stream paused, Sir.", Toast.LENGTH_SHORT).show()
                        }
                        "next" -> {
                            val keyEventDown = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                            val keyEventUp = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                            audioManager.dispatchMediaKeyEvent(keyEventDown)
                            audioManager.dispatchMediaKeyEvent(keyEventUp)
                            Toast.makeText(context, "Skipping to next media block, Sir.", Toast.LENGTH_SHORT).show()
                        }
                        "prev", "previous" -> {
                            val keyEventDown = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                            val keyEventUp = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                            audioManager.dispatchMediaKeyEvent(keyEventDown)
                            audioManager.dispatchMediaKeyEvent(keyEventUp)
                            Toast.makeText(context, "Returning to previous media block, Sir.", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Log.e("MainActivity", "Failed to dispatch media key event", e)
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
        val isCameraBgEnabled by viewModel.isCameraBackgroundEnabled.collectAsState()

        val capturedImage by capturedImageState

        var hasCameraPermission by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            )
        }

        val cameraPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            hasCameraPermission = isGranted
        }

        LaunchedEffect(isCameraBgEnabled) {
            if (isCameraBgEnabled) {
                val isGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (isGranted) {
                    hasCameraPermission = true
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }
        }

        GridHudBackground(
            cameraBackground = {
                if (isCameraBgEnabled && hasCameraPermission && activeTab != "CAMERA") {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CameraBackgroundPreview()
                        
                        val detectedObjects by viewModel.detectedObjects.collectAsState()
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
                                        .background(HologramCyan.copy(alpha = 0.05f), RoundedCornerShape(4.dp))
                                        .border(1.dp, HologramCyan.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                ) {
                                    Text(
                                        text = "${obj.label.uppercase()} [${(obj.score * 100).toInt()}%]",
                                        color = Color.Black,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        ),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .background(HologramCyan.copy(alpha = 0.85f), RoundedCornerShape(bottomEnd = 4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent, // Transparent edge limits
                topBar = {
                    TopHudBar(viewModel = viewModel)
                },
                floatingActionButton = {
                    VoiceListeningFloatingActionButton(
                        isListening = isVoiceListening,
                        onClick = {
                            if (isVoiceListening) stopListeningVoice() else startListeningVoice()
                        }
                    )
                },
                floatingActionButtonPosition = FabPosition.End,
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

    @Composable
    fun CameraBackgroundPreview() {
        val context = LocalContext.current
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        
        val detector = remember { LocalObjectDetector(context) }
        var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

        LaunchedEffect(lifecycleOwner) {
            while (true) {
                try {
                    val bitmap = previewViewRef?.bitmap
                    if (bitmap != null) {
                        val results = detector.analyzeFrame(bitmap)
                        viewModel.updateDetectedObjects(results)
                    }
                } catch (e: Exception) {
                    Log.e("MainActivity", "Error capturing background frame for detection", e)
                }
                kotlinx.coroutines.delay(250) // 4 FPS
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                previewViewRef = previewView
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
                        Log.e("MainActivity", "Error in camera provider setup", exc)
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }
        )
    }
}

@Composable
fun VoiceListeningFloatingActionButton(
    isListening: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "VoiceFabWaves")

    // Define the animation progress for the expanding waves
    val waveProgress1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveProgress1"
    )

    val waveProgress2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, delayMillis = 450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveProgress2"
    )

    val waveProgress3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, delayMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "WaveProgress3"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(96.dp)
            .testTag("voice_listening_fab_container")
    ) {
        if (isListening) {
            // Draw 3 beautiful translucent expanding waves
            listOf(waveProgress1, waveProgress2, waveProgress3).forEach { progress ->
                Box(
                    modifier = Modifier
                        .size(56.dp + (40.dp * progress))
                        .alpha((1f - progress) * 0.7f)
                        .background(
                            color = NeonPurple.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
                        .border(
                            width = 1.5.dp,
                            color = NeonPurple.copy(alpha = 1f - progress),
                            shape = CircleShape
                        )
                )
            }
        }

        // Central floating action button
        FloatingActionButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
            shape = CircleShape,
            containerColor = if (isListening) NeonPurple else HologramCyan,
            contentColor = Color.Black,
            modifier = Modifier
                .size(56.dp)
                .border(1.5.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                .testTag("voice_listening_fab")
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = if (isListening) "Stop voice listening" else "Start voice listening",
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

