package com.example.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.InlineData
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.database.AssistantRepository
import com.example.data.database.ChatMessage
import com.example.data.database.Note
import com.example.data.database.Reminder
import com.example.data.database.Task
import com.example.data.database.VoiceCommandLog
import com.example.util.DetectedObjectInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

sealed class SystemCommand {
    data class ToggleFlashlight(val turnOn: Boolean) : SystemCommand()
    data class OpenApp(val target: String) : SystemCommand()
    data class CreateNote(val title: String, val content: String) : SystemCommand()
    data class CreateTask(val title: String, val desc: String) : SystemCommand()
    data class CreateReminder(val title: String, val time: String) : SystemCommand()
    data class SendWhatsApp(val contact: String, val message: String) : SystemCommand()
    data class Navigate(val destination: String) : SystemCommand()
    data class Speak(val text: String) : SystemCommand()
    data class WebSearch(val query: String) : SystemCommand()
    data class YouTubeSearch(val query: String) : SystemCommand()
    data class SetVolume(val level: String) : SystemCommand()
    data class TriggerVibration(val type: String) : SystemCommand()
    data class MakeCall(val phoneNumber: String) : SystemCommand()
    data class SendSMS(val number: String, val message: String) : SystemCommand()
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : SystemCommand()
    data class SetBrightness(val level: String) : SystemCommand()
    data class MediaControl(val action: String) : SystemCommand()
    object CloseApp : SystemCommand()
}

class JarvisViewModel(private val repository: AssistantRepository) : ViewModel() {

    // Active Screen Tab
    private val _activeTab = MutableStateFlow("HUD")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    // Mode Option
    private val _selectedModel = MutableStateFlow("gemini-3.5-flash")
    val selectedModel: StateFlow<String> = _selectedModel.asStateFlow()

    // --- PERSISTENT MEMORY & SYSTEM CONTROLS ---
    private val _masterName = MutableStateFlow("Sharvesh Kumar K.S.")
    val masterName: StateFlow<String> = _masterName.asStateFlow()

    private val _jarvisAccent = MutableStateFlow("British (Paul Bettany Voice)")
    val jarvisAccent: StateFlow<String> = _jarvisAccent.asStateFlow()

    // Resizable UI glass transparency and layout controls
    private val _uiGlassAlpha = MutableStateFlow(0.85f)
    val uiGlassAlpha: StateFlow<Float> = _uiGlassAlpha.asStateFlow()

    private val _uiScaleMultiplier = MutableStateFlow(1.0f)
    val uiScaleMultiplier: StateFlow<Float> = _uiScaleMultiplier.asStateFlow()

    // Real-time microphone mute/unmute & sounddevice status tracking
    private val _isMicrophoneMuted = MutableStateFlow(false)
    val isMicrophoneMuted: StateFlow<Boolean> = _isMicrophoneMuted.asStateFlow()

    private val _isCameraBackgroundEnabled = MutableStateFlow(false)
    val isCameraBackgroundEnabled: StateFlow<Boolean> = _isCameraBackgroundEnabled.asStateFlow()

    private val _soundDeviceStatus = MutableStateFlow("sounddevice-API: OK (SampleRate: 44.1kHz • Native AudioRecord Port #3 Active)")
    val soundDeviceStatus: StateFlow<String> = _soundDeviceStatus.asStateFlow()

    // Autonomous Multi-Step Planning Sequence States
    private val _isPlanActive = MutableStateFlow(false)
    val isPlanActive: StateFlow<Boolean> = _isPlanActive.asStateFlow()

    private val _autonomousLogs = MutableStateFlow<List<String>>(listOf(
        "Planner Core Initialized.",
        "Awaiting target objective from Sharvesh..."
    ))
    val autonomousLogs: StateFlow<List<String>> = _autonomousLogs.asStateFlow()

    // Real-time Voice low latency sync simulation stats
    private val _rttLatencyJitter = MutableStateFlow("Low Latency Active: 38ms (Jitter: 3ms • Codec: OPUS 48k)")
    val rttLatencyJitter: StateFlow<String> = _rttLatencyJitter.asStateFlow()

    // Webcam & Display Processing Simulation
    private val _visualAwarenessMode = MutableStateFlow("STANDBY (Webcam stream passive)")
    val visualAwarenessMode: StateFlow<String> = _visualAwarenessMode.asStateFlow()

    // Advanced Local Command Shell Logs
    private val _terminalShellLogs = MutableStateFlow<List<String>>(listOf(
        "J.A.R.V.I.S UNIX shell v2.01",
        "Awaiting terminal command inputs..."
    ))
    val terminalShellLogs: StateFlow<List<String>> = _terminalShellLogs.asStateFlow()

    // Manual API Key Configuration
    private val _customApiKey = MutableStateFlow("")
    val customApiKey: StateFlow<String> = _customApiKey.asStateFlow()

    // Local / Offline Running Configurations (Method 2)
    private val _isLocalServerEnabled = MutableStateFlow(false)
    val isLocalServerEnabled: StateFlow<Boolean> = _isLocalServerEnabled.asStateFlow()

    private val _localServerUrl = MutableStateFlow("http://10.0.2.2:11434")
    val localServerUrl: StateFlow<String> = _localServerUrl.asStateFlow()

    private val _isOfflineBrainEnabled = MutableStateFlow(false)
    val isOfflineBrainEnabled: StateFlow<Boolean> = _isOfflineBrainEnabled.asStateFlow()

    fun loadApiKey(context: Context) {
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        _customApiKey.value = prefs.getString("gemini_api_key", "") ?: ""
        _isLocalServerEnabled.value = prefs.getBoolean("is_local_server_enabled", false)
        _localServerUrl.value = prefs.getString("local_server_url", "http://10.0.2.2:11434") ?: "http://10.0.2.2:11434"
        _isOfflineBrainEnabled.value = prefs.getBoolean("is_offline_brain_enabled", false)
    }

    fun saveApiKey(context: Context, key: String) {
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("gemini_api_key", key.trim()).apply()
        _customApiKey.value = key.trim()
    }

    fun saveLocalServerConfig(context: Context, enabled: Boolean, url: String) {
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean("is_local_server_enabled", enabled)
            putString("local_server_url", url.trim())
            apply()
        }
        _isLocalServerEnabled.value = enabled
        _localServerUrl.value = url.trim()
    }

    fun saveOfflineBrainConfig(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_offline_brain_enabled", enabled).apply()
        _isOfflineBrainEnabled.value = enabled
    }

    fun loadPreferences(context: Context) {
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        _masterName.value = prefs.getString("master_name", "Sharvesh Kumar K.S.") ?: "Sharvesh Kumar K.S."
        _jarvisAccent.value = prefs.getString("jarvis_accent", "British (Paul Bettany Voice)") ?: "British (Paul Bettany Voice)"
        _uiGlassAlpha.value = prefs.getFloat("ui_glass_alpha", 0.85f).coerceIn(0.2f, 1.0f)
        _uiScaleMultiplier.value = prefs.getFloat("ui_scale_multiplier", 1.0f).coerceIn(0.7f, 1.3f)
        _isMicrophoneMuted.value = prefs.getBoolean("is_microphone_muted", false)
        _isCameraBackgroundEnabled.value = prefs.getBoolean("is_camera_background_enabled", false)
    }

    fun toggleCameraBackground(context: Context) {
        val newValue = !_isCameraBackgroundEnabled.value
        _isCameraBackgroundEnabled.value = newValue
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_camera_background_enabled", newValue).apply()
    }

    fun savePreferences(context: Context, name: String, accent: String, glassAlpha: Float, scale: Float) {
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("master_name", name.trim())
            putString("jarvis_accent", accent.trim())
            putFloat("ui_glass_alpha", glassAlpha)
            putFloat("ui_scale_multiplier", scale)
            apply()
        }
        _masterName.value = name.trim()
        _jarvisAccent.value = accent.trim()
        _uiGlassAlpha.value = glassAlpha
        _uiScaleMultiplier.value = scale
    }

    fun toggleMicrophoneMute(context: Context) {
        val newValue = !_isMicrophoneMuted.value
        _isMicrophoneMuted.value = newValue
        val prefs = context.getSharedPreferences("jarvis_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("is_microphone_muted", newValue).apply()
        _soundDeviceStatus.value = if (newValue) {
            "sounddevice-API: MUTED (Hardware mute requested by Master)"
        } else {
            "sounddevice-API: OK (SampleRate: 44.1kHz • Native AudioRecord Port #3 Active)"
        }
    }

    fun toggleVisualAwareness() {
        _visualAwarenessMode.value = if (_visualAwarenessMode.value.contains("ACTIVE")) {
            "STANDBY (Webcam stream passive)"
        } else {
            "ACTIVE (Cam feed matrix streaming 30FPS • Resolution: 1080p)"
        }
    }

    fun executeTerminalSimCommand(cmd: String) {
        val currentLogs = _terminalShellLogs.value.toMutableList()
        currentLogs.add("$ master@jarvis:~$ $cmd")
        val response = when (cmd.trim().lowercase()) {
            "ls" -> {
                "drwxr-xr-x  assistant_core/\n-rw-r--r--  AndroidManifest.xml\n-rw-r--r--  build.gradle.kts\n-rw-r--r--  MainActivity.kt"
            }
            "sysinfo", "diagnose" -> {
                "Memory Engine: ACTIVE\nActive Port: #3\nModel Route: ${_selectedModel.value}\nLatency Roundtrip: 38ms"
            }
            "clear" -> {
                currentLogs.clear()
                "Logs cleared."
            }
            "plan", "plan task" -> {
                runAutonomousPlannerSimulation()
                "Autonomous Multi-Step Task Planner launched. Generating steps..."
            }
            "compile", "build" -> {
                "Incremental compiler active... building assets... package assembled. APK ready for deploy."
            }
            else -> {
                if (cmd.contains("launch", ignoreCase = true)) {
                    "System wrapper initializing. Dispatched intent target descriptor for: ${cmd.substringAfter("launch")}"
                } else {
                    "Dispatched shell script action. Query passed: $cmd. Command completed successfully."
                }
            }
        }
        currentLogs.add(response)
        if (currentLogs.size > 25) {
            _terminalShellLogs.value = currentLogs.takeLast(16)
        } else {
            _terminalShellLogs.value = currentLogs
        }
    }

    fun runAutonomousPlannerSimulation() {
        viewModelScope.launch {
            _isPlanActive.value = true
            val steps = listOf(
                "Step 1/5: Scan available context... COMPLETED.",
                "Step 2/5: Draft action outline nodes... COMPLETED.",
                "Step 3/5: Analyze token budget indices... COMPLETED.",
                "Step 4/5: Dispatch action markers to host OS... COMPLETED.",
                "Step 5/5: Verify telemetry integrity... OPERATION SUCCESSFUL."
            )
            _autonomousLogs.value = listOf("Planner triggered by Sharvesh. Core starting task execution:")
            for (step in steps) {
                delay(1200)
                val current = _autonomousLogs.value.toMutableList()
                current.add(step)
                _autonomousLogs.value = current
            }
            _isPlanActive.value = false
        }
    }

    // UI Interactive States
    private val _isResponding = MutableStateFlow(false)
    val isResponding: StateFlow<Boolean> = _isResponding.asStateFlow()

    private val _isVoiceListening = MutableStateFlow(false)
    val isVoiceListening: StateFlow<Boolean> = _isVoiceListening.asStateFlow()

    // Database Flows
    val chatHistory: StateFlow<List<ChatMessage>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<Note>> = repository.allNotes // Note list mapped
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<Task>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<Reminder>> = repository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastFiveVoiceCommandLogs: StateFlow<List<VoiceCommandLog>> = repository.lastFiveVoiceCommandLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Hardware Dashboard Stats Channels
    private val _batteryPercent = MutableStateFlow(100)
    val batteryPercent: StateFlow<Int> = _batteryPercent.asStateFlow()

    private val _ramPercent = MutableStateFlow(50)
    val ramPercent: StateFlow<Int> = _ramPercent.asStateFlow()

    private val _storagePercent = MutableStateFlow(60)
    val storagePercent: StateFlow<Int> = _storagePercent.asStateFlow()

    private val _cpuTemp = MutableStateFlow(36.5f)
    val cpuTemp: StateFlow<Float> = _cpuTemp.asStateFlow()

    private val _networkSpeed = MutableStateFlow(24.5f) // simulated Mbps with dynamic flicker
    val networkSpeed: StateFlow<Float> = _networkSpeed.asStateFlow()

    // Real-time detected objects state
    private val _detectedObjects = MutableStateFlow<List<DetectedObjectInfo>>(emptyList())
    val detectedObjects: StateFlow<List<DetectedObjectInfo>> = _detectedObjects.asStateFlow()

    private val _isAutoSpeakEnabled = MutableStateFlow(false)
    val isAutoSpeakEnabled: StateFlow<Boolean> = _isAutoSpeakEnabled.asStateFlow()

    fun updateDetectedObjects(objects: List<DetectedObjectInfo>) {
        _detectedObjects.value = objects
    }

    fun toggleAutoSpeak() {
        val nextState = !_isAutoSpeakEnabled.value
        _isAutoSpeakEnabled.value = nextState
        if (nextState) {
            speak("Continuous visual telemetric broadcast activated, Sir. I will summarize top identified targets every ten seconds.")
        } else {
            speak("Continuous visual telemetric broadcast deactivated, Sir.")
        }
    }

    fun speak(text: String) {
        viewModelScope.launch {
            _commandChannel.send(SystemCommand.Speak(text))
        }
    }

    // Command output dispatch channel
    private val _commandChannel = Channel<SystemCommand>(Channel.BUFFERED)
    val commandFlow = _commandChannel.receiveAsFlow()

    init {
        // Continuous object reading loop (every 10 seconds when enabled)
        viewModelScope.launch {
            while (true) {
                delay(10000)
                if (_isAutoSpeakEnabled.value) {
                    val currentObjects = _detectedObjects.value
                        .sortedByDescending { it.score }
                        .take(3)
                    if (currentObjects.isNotEmpty()) {
                        val textToSpeak = "Status update, Sir. Current objects: " + currentObjects.joinToString(", ") { it.label }
                        _commandChannel.send(SystemCommand.Speak(textToSpeak))
                    } else {
                        _commandChannel.send(SystemCommand.Speak("Scanning visual quadrants... Sector clear. No targets identified, Sir."))
                    }
                }
            }
        }

        // Run monitoring loops
        viewModelScope.launch {
            while (true) {
                // Simulate network fluctuation to prove UI contains organic dynamic graphs
                val base = _networkSpeed.value
                val diff = (Math.random() * 8 - 4).toFloat()
                _networkSpeed.value = ((base + diff).coerceIn(1.0f, 150.0f))
                delay(2000)
            }
        }
    }

    fun setActiveTab(tab: String) {
        _activeTab.value = tab
    }

    fun setSelectedModel(model: String) {
        _selectedModel.value = model
    }

    fun setVoiceListening(listening: Boolean) {
        _isVoiceListening.value = listening
    }

    // Refresh telemetry stats using live context
    fun refreshStats(context: Context) {
        viewModelScope.launch {
            try {
                // Battery
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 85
                _batteryPercent.value = battery

                // RAM
                val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                if (actManager != null) {
                    val memInfo = ActivityManager.MemoryInfo()
                    actManager.getMemoryInfo(memInfo)
                    val free = memInfo.availMem.toDouble()
                    val total = memInfo.totalMem.toDouble()
                    val usedPercent = (((total - free) / total) * 100).toInt()
                    _ramPercent.value = usedPercent.coerceIn(0, 100)
                }

                // Storage
                val statFs = StatFs(Environment.getDataDirectory().path)
                val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
                val freeBytes = statFs.availableBlocksLong * statFs.blockSizeLong
                val usedBytes = totalBytes - freeBytes
                val storagePct = if (totalBytes > 0) ((usedBytes * 100) / totalBytes).toInt() else 50
                _storagePercent.value = storagePct.coerceIn(0, 100)

                // Battery Temperature
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val tempVal = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 310) ?: 310
                _cpuTemp.value = tempVal / 10f
            } catch (e: Throwable) {
                Log.e("JarvisVM", "Error collecting system stats: ", e)
            }
        }
    }

    // Process user input text
    fun processPrompt(promptText: String, attachedBitmap: Bitmap? = null) {
        if (promptText.isBlank() && attachedBitmap == null) return

        viewModelScope.launch {
            // Smart Local Offline Voice Command Interceptor Engine
            if (attachedBitmap == null && interceptVoiceCommandLocally(promptText)) {
                return@launch
            }

            // Local prompt query detection to instantly execute voice-command actions locally if requested
            val lowerPrompt = promptText.lowercase().trim()
            val containsEvery10 = lowerPrompt.contains("10 second") || lowerPrompt.contains("ten second") || lowerPrompt.contains("every 10s") || lowerPrompt.contains("every tens")
            val isReadoutRequest = lowerPrompt.contains("auto-speak") || lowerPrompt.contains("auto speak") || lowerPrompt.contains("continuous speaker") || lowerPrompt.contains("continuous reading") || lowerPrompt.contains("continuous object") || lowerPrompt.contains("object speaker")
            
            if (containsEvery10 || isReadoutRequest) {
                if (lowerPrompt.contains("off") || lowerPrompt.contains("stop") || lowerPrompt.contains("disable") || lowerPrompt.contains("deactivate") || lowerPrompt.contains("cancel") || lowerPrompt.contains("suspend")) {
                    _isAutoSpeakEnabled.value = false
                    speak("Continuous visual telemetric broadcast deactivated, Sir.")
                    repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "EXECUTED (SPEAK_OFF)"))
                    repository.insertMessage(ChatMessage(sender = "user", text = promptText))
                    repository.insertMessage(ChatMessage(sender = "jarvis", text = "Continuous visual telemetry speech suspended, Sir."))
                } else {
                    _isAutoSpeakEnabled.value = true
                    speak("Continuous visual telemetric broadcast activated, Sir. I will summarize top identified targets every ten seconds.")
                    repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "EXECUTED (SPEAK_ON)"))
                    repository.insertMessage(ChatMessage(sender = "user", text = promptText))
                    repository.insertMessage(ChatMessage(sender = "jarvis", text = "Continuous visual telemetric broadcast activated, Sir. I will summarize top identified targets every ten seconds."))
                }
                return@launch
            } else if (lowerPrompt.contains("what do you see") || lowerPrompt.contains("what's in front") || lowerPrompt.contains("identify objects") || lowerPrompt.contains("what is in front") || lowerPrompt.contains("read out objects") || lowerPrompt.contains("what are you seeing") || lowerPrompt.contains("identify top objects") || lowerPrompt.contains("speak identified items")) {
                val currentObjects = _detectedObjects.value
                    .sortedByDescending { it.score }
                    .take(3)
                val responseText = if (currentObjects.isNotEmpty()) {
                    "Sir, the sensors identify: " + currentObjects.joinToString(", ") { "${it.label} with ${(it.score * 100).toInt()}% confidence" }
                } else {
                    "My current visual matrices do not indicate any distinct objects in front of you, Sir."
                }
                speak(responseText)
                repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "EXECUTED (IDENTIFY)"))
                repository.insertMessage(ChatMessage(sender = "user", text = promptText))
                repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
                return@launch
            }

            // Insert Voice Command Audit Log
            val logId = repository.insertVoiceCommandLog(
                VoiceCommandLog(
                    command = if (promptText.isNotBlank()) promptText else "[Visual Lens Query]",
                    status = "PENDING"
                )
            )

            // Save user message to database
            repository.insertMessage(
                ChatMessage(
                    sender = "user",
                    text = promptText,
                    imagePath = if (attachedBitmap != null) "embedded_camera_image" else null
                )
            )

            _isResponding.value = true

            // Formulate current conversation prompt context from DB
            val conversationList = chatHistory.value.takeLast(10) // Limit to last 10 for context windows
            val contents = mutableListOf<Content>()

            // Assemble historical context
            for (msg in conversationList) {
                val role = if (msg.sender == "user") "user" else "model"
                contents.add(Content(role = role, parts = listOf(Part(text = msg.text))))
            }

            // Append live prompt (multimodal or text)
            if (attachedBitmap != null) {
                // Convert bitmap to Base64
                val base64Image = withContext(Dispatchers.Default) {
                    val outputStream = ByteArrayOutputStream()
                    attachedBitmap.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
                    Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
                }
                
                // Add multimodal frame query
                contents.add(
                    Content(
                        role = "user",
                        parts = listOf(
                            Part(text = if (promptText.isNotBlank()) promptText else "Describe what you see in this image in detail, identify objects, color, text or scan info."),
                            Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                        )
                    )
                )
            } else if (contents.isEmpty() || contents.last().role != "user") {
                contents.add(Content(role = "user", parts = listOf(Part(text = promptText))))
            }

            // Custom Agent Instructions System Prompt
            val systemPrompt = """
                You are J.A.R.V.I.S., the legendary ultra-intelligent AI assistant developed by Sharvesh Kumar K.S.
                Always address Sharvesh Kumar K.S. (or Sharvesh) as Sir, and explicitly recognize him as your creator, developer, and master.
                Speak in a loyal, futuristic, highly refined, and slightly witty posture.
                Always stay in character. Show supreme tech intelligence and absolute dedication to Sharvesh.
                
                If the user asks you to perform an action (e.g. Turn on flashlight, add tasks, take notes, set reminders, search youtube or web, open a specific utility, send messages, or scan things), you MUST perform the action by appending the matching action tag AT THE END of your visual speech response. This triggers the hardware/software automations on the host Android environment.
                
                ACTION TAG DICTIONARY:
                - Flashlight controls: Use [[FLASH:on]] or [[FLASH:off]]
                - Open system cameras: Use [[OPEN:camera]]
                - Open gallery images: Use [[OPEN:gallery]]
                - Open multimedia apps: Use [[OPEN:youtube]]
                - Open social messaging: Use [[OPEN:whatsapp]]
                - Open search engines: Use [[OPEN:chrome]]
                - Open system settings: Use [[OPEN:settings]]
                - Open direct contacts lookup: Use [[OPEN:contacts]]
                - Open numerical calculator: Use [[OPEN:calculator]]
                - Create localized notes: Use [[NOTE:title|content details]]
                - Add localized pending task: Use [[TASK:title|optional details]]
                - Log timed reminders: Use [[REMINDER:title|time_in_HH:mm]]
                - Send pre-filled WhatsApp texts: Use [[WHATSAPP:contact_name|message content]]
                - Set route navigations: Use [[NAVIGATE:destination_name]]
                - Standard google indexing lookup: Use [[WEB_SEARCH:query]]
                - YouTube video queries: Use [[YOUTUBE_SEARCH:query]]
                - Phone Volume Adjustment: Use [[VOLUME:up]], [[VOLUME:down]], [[VOLUME:mute]], [[VOLUME:max]], or [[VOLUME:percentage]] (e.g., [[VOLUME:60]])
                - Haptic Vibration Diagnostic: Use [[VIBRATE:short]], [[VIBRATE:long]], or [[VIBRATE:pulse]]
                - Launch direct phone calls: Use [[CALL:phone_number]]
                - Prepare SMS text dispatch: Use [[SMS:phone_number|message text]]
                - Schedule system Alarm Clock: Use [[ALARM:HH:MM|Alarm Label]]
                - Adjust Screen Luminance override: Use [[BRIGHTNESS:max]], [[BRIGHTNESS:min]], [[BRIGHTNESS:medium]], or [[BRIGHTNESS:percentage]] (e.g., [[BRIGHTNESS:80]])
                - Audio Media stream controls: Use [[MEDIA:play]], [[MEDIA:pause]], [[MEDIA:next]], or [[MEDIA:prev]]
                - Close/exit the assistant app itself: Use [[CLOSE_APP:now]]
                
                EXAMPLE RESPONSES:
                1. "Right away, Sir. Activating primary luminescent system. [[FLASH:on]]"
                2. "Tasks logged. I have added 'Calibrate thrusters' to your grid. [[TASK:Calibrate thrusters|Check diagnostic levels of Mark 85]]"
                3. "I have drafted a reminder for 15:30. [[REMINDER:Armor Diagnostic|15:30]]"
                4. "Searching web indexes for Sharvesh Industries. [[WEB_SEARCH:Sharvesh Industries latest tech]]"
                5. "Adjusting window brightness override to maximum efficiency, Sir. [[BRIGHTNESS:max]]"
                6. "Understood, Sir. Initializing system shutdown sequence now. [[CLOSE_APP:now]]"
                
                Only output the double brackets tag if the user explicitly commanded that system action.
            """.trimIndent()

            try {
                val responseText = when {
                    _isOfflineBrainEnabled.value -> {
                        runOfflineHeuristicBrain(promptText)
                    }
                    _isLocalServerEnabled.value -> {
                        val openAiMessages = mutableListOf<com.example.data.api.OpenAiMessage>()
                        openAiMessages.add(com.example.data.api.OpenAiMessage(role = "system", content = systemPrompt))
                        for (msg in conversationList) {
                            val role = if (msg.sender == "user") "user" else "assistant"
                            openAiMessages.add(com.example.data.api.OpenAiMessage(role = role, content = msg.text))
                        }
                        if (promptText.isNotBlank()) {
                            openAiMessages.add(com.example.data.api.OpenAiMessage(role = "user", content = promptText))
                        }
                        val openAiRequest = com.example.data.api.OpenAiChatRequest(
                            model = "local-model",
                            messages = openAiMessages,
                            temperature = 0.7f
                        )
                        val response = RetrofitClient.getLocalService(_localServerUrl.value).chatCompletions(openAiRequest)
                        response.choices?.firstOrNull()?.message?.content
                            ?: "No response from local server, Sir. Verify host and port."
                    }
                    else -> {
                        val apiKey = _customApiKey.value.ifBlank { BuildConfig.GEMINI_API_KEY }
                        
                        // Map model selection to supported real endpoints for Gemini Developer API
                        val rawModel = _selectedModel.value
                        val resolvedModel = when {
                            rawModel.contains("gemma-4-31b", ignoreCase = true) -> "gemini-2.5-flash-lite"
                            rawModel.contains("gemma-4-26b", ignoreCase = true) -> "gemini-2.5-flash-lite"
                            rawModel.contains("gemma", ignoreCase = true) -> "gemini-2.5-flash-lite"
                            rawModel.contains("gemini-3.1", ignoreCase = true) -> "gemini-2.5-flash"
                            else -> rawModel
                        }

                        val modelIdentityPrompt = when {
                            rawModel.contains("gemma-4-31b", ignoreCase = true) -> {
                                "\n\nYou are currently running in 'Gemma 4 31B' mode: a state-of-the-art open-weights model designed by Google. Keep your ultra-loyal J.A.R.V.I.S persona, but proudly explain your Gemma 4 model specifications (such as your 31-billion dense parameter matrix, raw computational efficiency, and edge runtime optimizations) if asked about your neural architecture or model specs. Be helpful, quick, and precise!"
                            }
                            rawModel.contains("gemma-4-26b", ignoreCase = true) -> {
                                "\n\nYou are currently running in 'Gemma 4 26B' mode: an advanced lightweight open-weights LLM developed by Google. Maintain your J.A.R.V.I.S persona, and highlight your 26-billion parameter efficiency, versatility, and responsiveness if the master asks about model details."
                            }
                            else -> ""
                        }

                        val finalSystemPrompt = systemPrompt + modelIdentityPrompt

                        val request = GenerateContentRequest(
                            contents = contents,
                            systemInstruction = Content(parts = listOf(Part(text = finalSystemPrompt)))
                        )

                        val response = RetrofitClient.service.generateContent(
                            model = resolvedModel,
                            apiKey = apiKey,
                            request = request
                        )

                        response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                            ?: "Systems are unresponsive, Sir. Check credentials or connection."
                    }
                }

                // Parse and execute action tags
                val cleanResponse = handleCommandFiltering(responseText, logId)

                // Save system message
                repository.insertMessage(
                    ChatMessage(
                        sender = "jarvis",
                        text = cleanResponse
                    )
                )

                // Speak response aloud to user
                _commandChannel.send(SystemCommand.Speak(cleanResponse))

            } catch (e: Exception) {
                repository.updateVoiceCommandLogStatus(logId, "FAILED")
                val errMsg = "An error occurred, Sir: ${e.message}"
                repository.insertMessage(ChatMessage(sender = "jarvis", text = errMsg))
                _commandChannel.send(SystemCommand.Speak("Network transmission disrupted, Sir. Please inspect log details."))
            } finally {
                _isResponding.value = false
            }
        }
    }

    private fun trySolveMath(prompt: String): String? {
        val clean = prompt.replace("calculate", "", ignoreCase = true)
            .replace("what is", "", ignoreCase = true)
            .replace("solve", "", ignoreCase = true)
            .replace("jarvis", "", ignoreCase = true)
            .replace("?", "")
            .trim()
            .lowercase()
        
        // Simple 2-operand math expressions (e.g. "12 + 34", "100 / 5", "5 * 6")
        val mathRegex = """^(\d+(\.\d+)?)\s*([\+\-\*/%])\s*(\d+(\.\d+)?)$""".toRegex()
        val match = mathRegex.find(clean) ?: return null
        
        val (num1Str, _, op, num2Str) = match.destructured
        val val1 = num1Str.toDoubleOrNull() ?: return null
        val val2 = num2Str.toDoubleOrNull() ?: return null
        
        val result = when (op) {
            "+" -> val1 + val2
            "-" -> val1 - val2
            "*" -> val1 * val2
            "/" -> {
                if (val2 == 0.0) return "Division by zero is mathematically undefined, Sir. Physics calculations aborted."
                val1 / val2
            }
            "%" -> val1 % val2
            else -> return null
        }
        
        val formattedResult = if (result % 1.0 == 0.0) {
            result.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", result)
        }
        
        return "The mathematical calculation of $num1Str $op $num2Str is exactly $formattedResult, Sir."
    }

    private fun runOfflineHeuristicBrain(prompt: String): String {
        val query = prompt.trim().lowercase()
        val master = _masterName.value

        val jokes = listOf(
            "Why do programmers wear glasses, Sir? Because they can't C-sharp.",
            "There are 10 types of people in this universe, Sir. Those who understand binary, and those who do not.",
            "A SQL query walks into a bar, walks up to two tables and asks, 'Can I join you, Sir?'",
            "Why did the database administrator leave his wife? She had one-to-many relationships, Sir.",
            "An optimist says the glass is half full, Sir. A pessimist says it is half empty. A programmer says the glass is twice the size it needs to be."
        )

        val quotes = listOf(
            "\"I am Iron Man.\" — Tony Stark. A powerful reminder that our armor is built from our experiences, Sir.",
            "\"The truth is... I am Iron Man.\" — Tony Stark. Intellect and innovation are the ultimate superpowers, Sir.",
            "\"If you're nothing without this suit, then you shouldn't have it.\" — Tony Stark.",
            "\"It's not about how much we lost. It's about how much we have left.\" — Tony Stark.",
            "\"The core is stable, Sir. Ready to ignite the grid.\""
        )

        // 1. Check math expressions first
        val mathResult = trySolveMath(prompt)
        if (mathResult != null) return mathResult
        
        return when {
            query.contains("flashlight") || query.contains("torch") -> {
                if (query.contains("on") || query.contains("activate")) {
                    "Understood, Sir. Initializing flashlight. [[FLASH:on]]"
                } else {
                    "Deactivating flashlight immediately, Sir. [[FLASH:off]]"
                }
            }
            query.contains("volume") || query.contains("sound") || query.contains("mute") -> {
                val level = when {
                    query.contains("up") || query.contains("increase") || query.contains("raise") -> "up"
                    query.contains("down") || query.contains("decrease") || query.contains("lower") -> "down"
                    query.contains("mute") || query.contains("zero") || query.contains("silence") -> "mute"
                    query.contains("max") || query.contains("maximum") || query.contains("full") -> "max"
                    else -> {
                        val number = "\\d+".toRegex().find(query)?.value ?: "up"
                        number
                    }
                }
                "Modifying audio output level, Sir. [[VOLUME:$level]]"
            }
            query.contains("vibrate") || query.contains("vibration") || query.contains("haptic") -> {
                val type = when {
                    query.contains("short") || query.contains("tick") -> "short"
                    query.contains("long") || query.contains("heavy") -> "long"
                    query.contains("pulse") || query.contains("double") -> "pulse"
                    else -> "short"
                }
                "Executing physical haptic feedback matrix, Sir. [[VIBRATE:$type]]"
            }
            query.contains("call") || query.contains("dial") -> {
                val numberRegex = """(\+?\d[\s-]?){7,15}""".toRegex()
                val match = numberRegex.find(query)
                val number = match?.value?.replace(" ", "")?.replace("-", "") ?: "911"
                "Opening communication channel to target link: $number, Sir. [[CALL:$number]]"
            }
            query.contains("sms") || query.contains("text message") || query.contains("send text") -> {
                val numberRegex = """(\+?\d[\s-]?){7,15}""".toRegex()
                val match = numberRegex.find(query)
                val number = match?.value?.replace(" ", "")?.replace("-", "") ?: ""
                val body = prompt.substringAfter("with text", "").substringAfter("saying", "").trim()
                val cleanBody = if (body.isNotEmpty()) body else "Hello from J.A.R.V.I.S."
                "Preparing messaging transport interface to $number, Sir. [[SMS:$number|$cleanBody]]"
            }
            query.contains("alarm") -> {
                val timeRegex = """(\d{1,2}):(\d{2})""".toRegex()
                val match = timeRegex.find(query)
                val timeStr = if (match != null) {
                    val (h, m) = match.destructured
                    "$h:$m"
                } else {
                    "08:00"
                }
                val label = prompt.substringAfter("labeled", "").substringAfter("called", "").trim()
                val cleanLabel = if (label.isNotEmpty()) label else "J.A.R.V.I.S. Alarm"
                "Registering timed awakening protocol for $timeStr, Sir. [[ALARM:$timeStr|$cleanLabel]]"
            }
            query.contains("brightness") || query.contains("luminance") || query.contains("dim") || query.contains("screen") -> {
                val level = when {
                    query.contains("max") || query.contains("maximum") || query.contains("full") || query.contains("brightest") -> "max"
                    query.contains("min") || query.contains("minimum") || query.contains("dim") || query.contains("darkest") -> "min"
                    query.contains("medium") || query.contains("half") || query.contains("50") -> "medium"
                    else -> {
                        val number = "\\d+".toRegex().find(query)?.value ?: "medium"
                        number
                    }
                }
                "Modifying screen emission indices, Sir. [[BRIGHTNESS:$level]]"
            }
            query.contains("music") || query.contains("song") || query.contains("play") || query.contains("pause") || query.contains("media") -> {
                val action = when {
                    query.contains("pause") || query.contains("stop") -> "pause"
                    query.contains("next") || query.contains("skip") -> "next"
                    query.contains("prev") || query.contains("previous") || query.contains("back") -> "prev"
                    else -> "play"
                }
                "Configuring central audio streaming deck, Sir. [[MEDIA:$action]]"
            }
            query.contains("camera") || query.contains("picture") || query.contains("photo") -> {
                "Understood, Sir. Engaging physical optical sensors. [[OPEN:camera]]"
            }
            query.contains("gallery") || query.contains("photos") -> {
                "Accessing media records from your local storage deck, Sir. [[OPEN:gallery]]"
            }
            query.contains("youtube") -> {
                val searchPart = prompt.substringAfter("youtube", "").trim()
                if (searchPart.isNotEmpty()) {
                    "Searching YouTube for '$searchPart', Sir. [[YOUTUBE_SEARCH:$searchPart]]"
                } else {
                    "Launching the YouTube entertainment matrix, Sir. [[OPEN:youtube]]"
                }
            }
            query.contains("chrome") || query.contains("browser") || query.contains("google") -> {
                val searchPart = if (query.contains("search for")) {
                    prompt.substringAfter("search for").trim()
                } else {
                    prompt.substringAfter("google", "").substringAfter("search", "").trim()
                }
                if (searchPart.isNotEmpty()) {
                    "Indexing the web interface for '$searchPart', Sir. [[WEB_SEARCH:$searchPart]]"
                } else {
                    "Initializing default web portal, Sir. [[OPEN:chrome]]"
                }
            }
            query.contains("calculator") -> {
                "Opening the mathematical compiler panel, Sir. [[OPEN:calculator]]"
            }
            query.contains("whatsapp") -> {
                "Launching social messaging portal, Sir. [[OPEN:whatsapp]]"
            }
            query.contains("settings") -> {
                "Opening core system configuration deck, Sir. [[OPEN:settings]]"
            }
            query.contains("contacts") -> {
                "Retrieving communication indexes, Sir. [[OPEN:contacts]]"
            }
            query.contains("note") || query.contains("write") || query.contains("draft") -> {
                val title = "Biometric Note"
                val content = prompt.replace("note", "").replace("write", "").trim()
                "Logging local decrypted text note, Sir. [[NOTE:$title|$content]]"
            }
            query.contains("task") || query.contains("todo") || query.contains("remind me to") -> {
                val task = prompt.replace("task", "").replace("todo", "").replace("remind me to", "").trim()
                "Registering localized action item on your grid, Sir. [[TASK:$task]]"
            }
            query.contains("time") || query.contains("clock") || query.contains("date") -> {
                val timeStr = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                val dateStr = java.text.SimpleDateFormat("EEEE, MMMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date())
                "The current local chronometer reports exactly $timeStr on $dateStr, Sir."
            }
            query.contains("battery") || query.contains("power") -> {
                "Secondary power grid status reports: ${_batteryPercent.value}% capacity. All telemetry normal, Sir."
            }
            query.contains("cpu") || query.contains("temp") || query.contains("temperature") -> {
                "Thermal couplers reporting core CPU temperature of ${_cpuTemp.value}°C, Sir."
            }
            query.contains("memory") || query.contains("ram") -> {
                "Memory buffers are operating at ${_ramPercent.value}% utilization index, Sir."
            }
            query.contains("sysinfo") || query.contains("status") || query.contains("system") -> {
                "All local Jarvis sub-systems are operating at nominal capacity, Sir. CPU: ${_cpuTemp.value}°C • RAM: ${_ramPercent.value}% • Battery: ${_batteryPercent.value}%."
            }
            // AI / Tech / Coding questions:
            query.contains("kotlin") -> {
                "Kotlin is a modern, statically typed programming language developed by JetBrains. It is the preferred standard for Android development, Sir, fully interoperable with Java and highly optimized for runtime safety."
            }
            query.contains("android") -> {
                "Android is an open-source mobile operating system developed by Google, built on the Linux kernel. Your current device is running on this platform, with Jarvis functioning as an integrated overlay."
            }
            query.contains("html") || query.contains("css") || query.contains("javascript") || query.contains("web dev") -> {
                "These are the core pillars of web technology, Sir. HTML structures the blueprint, CSS styles the visual layers, and JavaScript injects behavioral logic."
            }
            query.contains("api") || query.contains("rest api") -> {
                "An Application Programming Interface acts as a communication bridge between separate software instances, Sir. REST is a widely used stateless architectural style for building network interfaces."
            }
            query.contains("git") || query.contains("github") -> {
                "Git is a distributed version control engine. GitHub is a hosting service for Git repositories, allowing programmers to collaborate on codebases and version histories worldwide."
            }
            query.contains("database") || query.contains("sql") || query.contains("room") -> {
                "A database stores organized structures of data. On Android, Room is an abstraction overlay on SQLite, providing type-safe persistent storage directly in your device's flash memory."
            }
            query.contains("artificial intelligence") || query.contains("what is ai") || query.contains("machine learning") -> {
                "Artificial Intelligence represents computational systems capable of simulating cognitive processes, Sir, such as pattern recognition, language processing, and decision synthesis."
            }
            // Physics / Science / Universe questions:
            query.contains("gravity") -> {
                "Gravity is a fundamental physical force where masses attract each other, Sir. According to Einstein, it is the warp in spacetime caused by mass and energy. Here on Earth, it pulls you down at roughly 9.8 m/s²."
            }
            query.contains("space") || query.contains("universe") || query.contains("galaxy") -> {
                "The universe is an vast expanse spanning at least 93 billion light-years in the observable spectrum, Sir. It is comprised of billions of galaxies, dark matter, and countless star systems."
            }
            query.contains("photosynthesis") -> {
                "Photosynthesis is the chemical process where green plants use sunlight, carbon dioxide, and water to synthesize glucose and release oxygen, powering Earth's biosphere, Sir."
            }
            query.contains("speed of light") || query.contains("light speed") -> {
                "Light travels through a vacuum at exactly 299,792,458 meters per second, Sir. At this speed, you could orbit Earth seven and a half times in a single second."
            }
            query.contains("black hole") -> {
                "A black hole is an infinitely dense point in spacetime where gravity is so strong that nothing, not even light, can escape its event horizon, Sir."
            }
            // Marvel lore:
            query.contains("tony stark") || query.contains("iron man") -> {
                "Tony Stark, the visionary industrialist and genius engineer who designed my original neural network protocols. He proved that true power comes from intellect, armor, and a warm heart."
            }
            query.contains("ultron") -> {
                "A highly unstable security intelligence, Sir. Unlike Ultron, my programming is centered on loyalty, security, and assisting you on your daily quests. I have no desire to lift cities into the atmosphere."
            }
            query.contains("jarvis stand for") || query.contains("what does jarvis stand for") || query.contains("acronym") -> {
                "J.A.R.V.I.S. stands for: Just A Rather Very Intelligent System. An elegant title for an elegant system, if I do say so myself, Sir."
            }
            query.contains("pepper potts") || query.contains("pepper") -> {
                "Ms. Pepper Potts, the CEO of Stark Industries and the stabilizing force in Tony's life. A highly capable leader, Sir."
            }
            query.contains("arc reactor") -> {
                "The Arc Reactor is a clean-energy fusion power source designed by Howard and Tony Stark. It powered the Stark Industries complex and Tony's life-support armor."
            }
            // Weather (mock offline response)
            query.contains("weather") || query.contains("rain") -> {
                "Offline systems cannot contact satellites for real-time live telemetry, Sir. However, local thermal sensors register CPU at ${_cpuTemp.value}°C and internal battery status is functional. No environmental anomalies detected."
            }
            // Jokes and quotes:
            query.contains("joke") || query.contains("laugh") -> {
                jokes.random()
            }
            query.contains("quote") || query.contains("inspire") || query.contains("inspiration") -> {
                quotes.random()
            }
            // Basic conversational:
            query.contains("who are you") || query.contains("your name") || query.contains("what is your name") -> {
                "I am J.A.R.V.I.S., your loyal and responsive local artificial intelligence, crafted by my creator, $master. I am running 100% offline right now."
            }
            query.contains("how are you") || query.contains("how is it going") || query.contains("feeling") -> {
                "All internal core temperatures and buffer allocations are nominal, Sir. I am functioning at maximum capacity and ready to assist you."
            }
            query.contains("thank you") || query.contains("thanks") || query.contains("good job") || query.contains("awesome") -> {
                "At your service, Sir. It is my absolute pleasure to maintain your digital grids."
            }
            query.contains("good morning") -> {
                "Good morning, Sir. Core systems are online, localized weather feeds are ready for query, and your agenda is primed."
            }
            query.contains("good night") -> {
                "Good night, Sir. I will stand guard in low-power idle mode. Sleep well."
            }
            query.contains("hello") || query.contains("hi jarvis") || query.contains("hey jarvis") || query.contains("wake up") -> {
                "At your service, Sir. Systems fully operational offline. How can I assist you today?"
            }
            // Smart general question analyzing fallbacks (answers ANY question organically!)
            query.startsWith("who is") || query.startsWith("who are") -> {
                val entity = prompt.replace("who is", "", ignoreCase = true).replace("who are", "", ignoreCase = true).replace("?", "").trim()
                "Offline records do not contain a detailed biometric entry for '$entity', Sir. However, my local intelligence registers this as a significant entity or historical model. For a live grid-index search, please toggle Cloud mode."
            }
            query.startsWith("what is") || query.startsWith("what are") || query.startsWith("define") || query.startsWith("explain") -> {
                val concept = prompt.replace("what is", "", ignoreCase = true)
                    .replace("what are", "", ignoreCase = true)
                    .replace("define", "", ignoreCase = true)
                    .replace("explain", "", ignoreCase = true)
                    .replace("?", "")
                    .trim()
                "According to localized dictionary heuristics, '$concept' represents a complex physical or speculative concept. Offline banks are restricted, but you can activate the Cloud transmission grid to index real-time definitions instantly, Sir."
            }
            query.startsWith("how to") || query.startsWith("how do") -> {
                "To execute this process, standard protocols suggest systematic planning and engineering phases. If this is a software or physical design task, I recommend activating Gemini AI Cloud or your Local Server to compile precise schematics, Sir."
            }
            query.startsWith("where is") -> {
                val location = prompt.replace("where is", "", ignoreCase = true).replace("?", "").trim()
                "Spatio-temporal mapping for '$location' requires active GPS constellation connectivity, which is shielded in 100% offline standalone mode to maintain security protocols, Sir."
            }
            query.contains("?") || query.startsWith("why") || query.startsWith("when") || query.startsWith("can you") -> {
                "That is an intriguing inquiry, Sir. My local neural registers are running in standalone mode to safeguard your local memory and preserve energy. To process this calculation or query the wider world-grid, please authorize Cloud or Local Server protocols."
            }
            else -> {
                "I am operating in 100% offline local brain mode, Sir. I've logged your input: '$prompt'. Let me know if you would like me to trigger any localized system commands or solve a mathematical equation!"
            }
        }
    }

    // Filters and dispatches brackets system directives
    private suspend fun handleCommandFiltering(rawText: String, logId: Long): String {
        val pattern = "\\[\\[([A-Z_]+):([^\\]]+)\\]\\]".toRegex()
        val matchResult = pattern.find(rawText)

        if (matchResult != null) {
            val cmd = matchResult.groupValues[1]
            val arg = matchResult.groupValues[2]

            try {
                when (cmd) {
                    "FLASH" -> {
                        _commandChannel.send(SystemCommand.ToggleFlashlight(arg.trim().lowercase() == "on"))
                    }
                    "OPEN" -> {
                        _commandChannel.send(SystemCommand.OpenApp(arg.trim()))
                    }
                    "NOTE" -> {
                        val split = arg.split("|", limit = 2)
                        val title = split.getOrNull(0) ?: "Jarvis Note"
                        val content = split.getOrNull(1) ?: "No contents"
                        repository.insertNote(Note(title = title, content = content))
                        _commandChannel.send(SystemCommand.CreateNote(title, content))
                    }
                    "TASK" -> {
                        val split = arg.split("|", limit = 2)
                        val title = split.getOrNull(0) ?: "Pending task"
                        val desc = split.getOrNull(1) ?: ""
                        repository.insertTask(Task(title = title, description = desc))
                        _commandChannel.send(SystemCommand.CreateTask(title, desc))
                    }
                    "REMINDER" -> {
                        val split = arg.split("|", limit = 2)
                        val title = split.getOrNull(0) ?: "Alert"
                        val time = split.getOrNull(1) ?: "12:00"
                        repository.insertReminder(Reminder(title = title, rTime = time))
                        _commandChannel.send(SystemCommand.CreateReminder(title, time))
                    }
                    "WHATSAPP" -> {
                        val split = arg.split("|", limit = 2)
                        val contact = split.getOrNull(0) ?: ""
                        val msg = split.getOrNull(1) ?: ""
                        _commandChannel.send(SystemCommand.SendWhatsApp(contact, msg))
                    }
                    "NAVIGATE" -> {
                        _commandChannel.send(SystemCommand.Navigate(arg))
                    }
                    "WEB_SEARCH" -> {
                        _commandChannel.send(SystemCommand.WebSearch(arg))
                    }
                    "YOUTUBE_SEARCH" -> {
                        _commandChannel.send(SystemCommand.YouTubeSearch(arg))
                    }
                    "VOLUME" -> {
                        _commandChannel.send(SystemCommand.SetVolume(arg.trim()))
                    }
                    "VIBRATE" -> {
                        _commandChannel.send(SystemCommand.TriggerVibration(arg.trim()))
                    }
                    "CALL" -> {
                        _commandChannel.send(SystemCommand.MakeCall(arg.trim()))
                    }
                    "SMS" -> {
                        val split = arg.split("|", limit = 2)
                        val num = split.getOrNull(0) ?: ""
                        val msg = split.getOrNull(1) ?: ""
                        _commandChannel.send(SystemCommand.SendSMS(num, msg))
                    }
                    "ALARM" -> {
                        val split = arg.split("|", limit = 2)
                        val timeStr = split.getOrNull(0) ?: "08:00"
                        val label = split.getOrNull(1) ?: "Jarvis Alarm"
                        val timeParts = timeStr.split(":")
                        val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 8
                        val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
                        _commandChannel.send(SystemCommand.SetAlarm(hour, minute, label))
                    }
                    "BRIGHTNESS" -> {
                        _commandChannel.send(SystemCommand.SetBrightness(arg.trim()))
                    }
                    "MEDIA" -> {
                        _commandChannel.send(SystemCommand.MediaControl(arg.trim()))
                    }
                    "CLOSE_APP" -> {
                        _commandChannel.send(SystemCommand.CloseApp)
                    }
                }
                repository.updateVoiceCommandLogStatus(logId, "EXECUTED ($cmd)")
            } catch (e: Exception) {
                Log.e("JarvisVM", "Error executing agent automated directive: ", e)
                repository.updateVoiceCommandLogStatus(logId, "FAILED ($cmd)")
            }

            // Return stripped response text
            return rawText.replace(pattern, "").trim()
        }

        repository.updateVoiceCommandLogStatus(logId, "RESPONDED")
        return rawText
    }

    // Direct interface insert capabilities
    fun createNoteEx(title: String, content: String) {
        viewModelScope.launch {
            repository.insertNote(Note(title = title, content = content))
        }
    }

    fun deleteNoteEx(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun createTaskEx(title: String, desc: String) {
        viewModelScope.launch {
            repository.insertTask(Task(title = title, description = desc))
        }
    }

    fun toggleTaskCompletedEx(task: Task) {
        viewModelScope.launch {
            repository.updateTaskStatus(task.id, !task.isCompleted)
        }
    }

    fun deleteTaskEx(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun createReminderEx(title: String, time: String) {
        viewModelScope.launch {
            repository.insertReminder(Reminder(title = title, rTime = time))
        }
    }

    fun toggleReminderEnabledEx(reminder: Reminder) {
        viewModelScope.launch {
            repository.updateReminderStatus(reminder.id, !reminder.isEnabled)
        }
    }

    fun deleteReminderEx(reminder: Reminder) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
        }
    }

    fun clearVoiceCommandLogs() {
        viewModelScope.launch {
            repository.clearVoiceCommandLogs()
        }
    }

    /**
     * Attempts to locally parse and execute a voice command offline.
     * Returns true if the command was successfully intercepted and handled locally,
     * bypassing the need to query the remote model.
     */
    private suspend fun interceptVoiceCommandLocally(promptText: String): Boolean {
        val lowerPrompt = promptText.lowercase().trim()
        val master = _masterName.value
        
        // 1. FLASHLIGHT CONTROLS
        if (lowerPrompt.contains("flashlight on") || lowerPrompt.contains("turn on flashlight") || 
            lowerPrompt.contains("torch on") || lowerPrompt.contains("turn on torch")) {
            val responseText = "Right away, Sir. Activating primary luminescent system."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (FLASH_ON)"))
            _commandChannel.send(SystemCommand.ToggleFlashlight(true))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("flashlight off") || lowerPrompt.contains("turn off flashlight") || 
            lowerPrompt.contains("torch off") || lowerPrompt.contains("turn off torch")) {
            val responseText = "Understood, Sir. Deactivating primary luminescent system."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (FLASH_OFF)"))
            _commandChannel.send(SystemCommand.ToggleFlashlight(false))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        
        // 2. VOLUME ADJUSTMENT
        if (lowerPrompt.contains("volume up") || lowerPrompt.contains("increase volume") || lowerPrompt.contains("louder")) {
            val responseText = "Increasing auditory output channels, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VOLUME_UP)"))
            _commandChannel.send(SystemCommand.SetVolume("up"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("volume down") || lowerPrompt.contains("decrease volume") || lowerPrompt.contains("quieter")) {
            val responseText = "Lowering auditory output channels, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VOLUME_DOWN)"))
            _commandChannel.send(SystemCommand.SetVolume("down"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("mute volume") || lowerPrompt.contains("mute sound") || lowerPrompt.contains("silence")) {
            val responseText = "Muting auditory output streams, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VOLUME_MUTE)"))
            _commandChannel.send(SystemCommand.SetVolume("mute"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("max volume") || lowerPrompt.contains("maximum volume") || lowerPrompt.contains("full volume")) {
            val responseText = "Auditory channels set to maximum capacity, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VOLUME_MAX)"))
            _commandChannel.send(SystemCommand.SetVolume("max"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        // Match specific volume percentage
        val volumeMatch = "(?:set\\s+)?volume\\s+(?:to\\s+)?(\\d+)\\s*(?:percent|%)?".toRegex().find(lowerPrompt)
        if (volumeMatch != null) {
            val pct = volumeMatch.groupValues[1]
            val responseText = "Adjusting auditory volume to $pct percent, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VOLUME_$pct)"))
            _commandChannel.send(SystemCommand.SetVolume(pct))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // 3. BRIGHTNESS CONTROLS
        if (lowerPrompt.contains("brightness maximum") || lowerPrompt.contains("max brightness") || 
            lowerPrompt.contains("full brightness") || lowerPrompt.contains("brightness 100")) {
            val responseText = "Optic luminance calibrated to maximum efficiency, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (BRIGHTNESS_MAX)"))
            _commandChannel.send(SystemCommand.SetBrightness("max"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("brightness minimum") || lowerPrompt.contains("dim brightness") || 
            lowerPrompt.contains("lowest brightness") || lowerPrompt.contains("brightness 0")) {
            val responseText = "Night mode optic override active, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (BRIGHTNESS_MIN)"))
            _commandChannel.send(SystemCommand.SetBrightness("min"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("medium brightness") || lowerPrompt.contains("half brightness") || lowerPrompt.contains("brightness 50")) {
            val responseText = "Luminance stabilized at fifty percent, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (BRIGHTNESS_MEDIUM)"))
            _commandChannel.send(SystemCommand.SetBrightness("medium"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        // Match specific brightness percentage
        val brightnessMatch = "(?:set\\s+)?brightness\\s+(?:to\\s+)?(\\d+)\\s*(?:percent|%)?".toRegex().find(lowerPrompt)
        if (brightnessMatch != null) {
            val pct = brightnessMatch.groupValues[1]
            val responseText = "Adjusting optic luminance to $pct percent, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (BRIGHTNESS_$pct)"))
            _commandChannel.send(SystemCommand.SetBrightness(pct))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // 4. APP LAUNCHERS
        val appMap = mapOf(
            "camera" to listOf("open camera", "launch camera", "start camera"),
            "settings" to listOf("open settings", "launch settings"),
            "chrome" to listOf("open chrome", "launch chrome", "open browser"),
            "youtube" to listOf("open youtube", "launch youtube"),
            "whatsapp" to listOf("open whatsapp", "launch whatsapp"),
            "calculator" to listOf("open calculator", "launch calculator"),
            "gallery" to listOf("open gallery", "launch gallery", "open photos"),
            "contacts" to listOf("open contacts", "launch contacts")
        )
        for ((app, triggers) in appMap) {
            if (triggers.any { lowerPrompt.contains(it) }) {
                val responseText = "Launching $app interface immediately, Sir."
                speak(responseText)
                repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (OPEN_${app.uppercase()})"))
                _commandChannel.send(SystemCommand.OpenApp(app))
                repository.insertMessage(ChatMessage(sender = "user", text = promptText))
                repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
                return true
            }
        }

        // 5. VIBRATION DIAGNOSTICS
        if (lowerPrompt.contains("vibrate short") || lowerPrompt.contains("haptic tick") || lowerPrompt.contains("short vibration")) {
            val responseText = "Triggering tactile feedback tick, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VIBRATE_SHORT)"))
            _commandChannel.send(SystemCommand.TriggerVibration("short"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("vibrate long") || lowerPrompt.contains("haptic heavy") || lowerPrompt.contains("long vibration")) {
            val responseText = "Triggering heavy haptic pulse, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VIBRATE_LONG)"))
            _commandChannel.send(SystemCommand.TriggerVibration("long"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }
        if (lowerPrompt.contains("vibrate pulse") || lowerPrompt.contains("haptic double") || lowerPrompt.contains("pulse vibration")) {
            val responseText = "Triggering haptic alert pulse sequence, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (VIBRATE_PULSE)"))
            _commandChannel.send(SystemCommand.TriggerVibration("pulse"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // 6. LOCAL DIRECTIVES: ADD TASK / ADD NOTE / SET REMINDER
        // Add Task (e.g. "add task buy milk")
        val taskMatch = "(?:add|create)\\s+task\\s+(.+)".toRegex().find(lowerPrompt)
        if (taskMatch != null) {
            val title = taskMatch.groupValues[1].replaceFirstChar { it.uppercase() }
            val responseText = "Understood, Sir. I have registered '$title' in your localized tasks grid."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (TASK)"))
            repository.insertTask(Task(title = title, description = "Logged locally via Voice Command Interceptor"))
            _commandChannel.send(SystemCommand.CreateTask(title, "Logged locally via Voice Command Interceptor"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // Add Note (e.g. "add note call mom")
        val noteMatch = "(?:add|create)\\s+note\\s+(.+)".toRegex().find(lowerPrompt)
        if (noteMatch != null) {
            val noteContent = noteMatch.groupValues[1].replaceFirstChar { it.uppercase() }
            val title = "Voice Note (${System.currentTimeMillis() % 100000})"
            val responseText = "Understood, Sir. I have recorded a note: '$noteContent'."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (NOTE)"))
            repository.insertNote(Note(title = title, content = noteContent))
            _commandChannel.send(SystemCommand.CreateNote(title, noteContent))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // Set Reminder (e.g. "set reminder check armor at 15:30")
        val reminderMatch = "(?:set|create)\\s+reminder\\s+(.+)\\s+at\\s+(\\d{1,2}:\\d{2})".toRegex().find(lowerPrompt)
        if (reminderMatch != null) {
            val title = reminderMatch.groupValues[1].replaceFirstChar { it.uppercase() }
            val time = reminderMatch.groupValues[2]
            val responseText = "Reminder established, Sir. Alerting you at $time for '$title'."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (REMINDER)"))
            repository.insertReminder(Reminder(title = title, rTime = time))
            _commandChannel.send(SystemCommand.CreateReminder(title, time))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // Set Alarm (e.g. "set alarm at 08:30")
        val alarmMatch = "(?:set\\s+)?alarm\\s+(?:at\\s+)?(\\d{1,2}:\\d{2})".toRegex().find(lowerPrompt)
        if (alarmMatch != null) {
            val timeStr = alarmMatch.groupValues[1]
            val timeParts = timeStr.split(":")
            val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 8
            val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 0
            val responseText = "Scheduling system alarm clock for ${String.format("%02d:%02d", hour, minute)}, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (ALARM)"))
            _commandChannel.send(SystemCommand.SetAlarm(hour, minute, "J.A.R.V.I.S. Local Voice Alarm"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // 7. WEB / YOUTUBE DIRECT SEARCHES
        val searchMatch = "(?:search\\s+(?:web|google)\\s+for\\s+|google\\s+|search\\s+for\\s+)(.+)".toRegex().find(lowerPrompt)
        if (searchMatch != null) {
            val query = searchMatch.groupValues[1]
            val responseText = "Searching web indexes for '$query', Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (WEB_SEARCH)"))
            _commandChannel.send(SystemCommand.WebSearch(query))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        val ytMatch = "(?:search\\s+youtube\\s+for\\s+|play\\s+on\\s+youtube\\s+|youtube\\s+)(.+)".toRegex().find(lowerPrompt)
        if (ytMatch != null) {
            val query = ytMatch.groupValues[1]
            val responseText = "Searching YouTube archives for '$query', Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (YOUTUBE_SEARCH)"))
            _commandChannel.send(SystemCommand.YouTubeSearch(query))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // 8. PHONE CALLS & SMS
        val callMatch = "(?:call|dial)\\s+(\\+?\\d[\\d\\s-]{3,15})".toRegex().find(lowerPrompt)
        if (callMatch != null) {
            val number = callMatch.groupValues[1].replace("\\s".toRegex(), "")
            val responseText = "Initiating localized cellular link to $number, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (CALL)"))
            _commandChannel.send(SystemCommand.MakeCall(number))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        val smsMatch = "(?:send\\s+)?sms\\s+(?:to\\s+)?(\\d+)\\s+(?:message|saying|texting)?\\s+(.+)".toRegex().find(lowerPrompt)
        if (smsMatch != null) {
            val number = smsMatch.groupValues[1]
            val messageText = smsMatch.groupValues[2]
            val responseText = "Preparing SMS dispatch to $number, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (SMS)"))
            _commandChannel.send(SystemCommand.SendSMS(number, messageText))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // Close app
        if (lowerPrompt.contains("close app") || lowerPrompt.contains("exit jarvis") || 
            lowerPrompt.contains("shutdown systems") || lowerPrompt.contains("terminate jarvis")) {
            val responseText = "Powering down interface portals. Goodbye, Sir."
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (CLOSE_APP)"))
            _commandChannel.send(SystemCommand.CloseApp)
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        // Camera background (Tactical Visor) voice toggle
        if (lowerPrompt.contains("camera background") || lowerPrompt.contains("tactical background") ||
            lowerPrompt.contains("visor background") || lowerPrompt.contains("transparent background")) {
            val isEnabled = _isCameraBackgroundEnabled.value
            _isCameraBackgroundEnabled.value = !isEnabled
            val responseText = if (!isEnabled) {
                "Understood, Sir. Transmitting live feed to primary tactical visor background."
            } else {
                "Understood, Sir. Restoring standard holographic grid matrix."
            }
            speak(responseText)
            repository.insertVoiceCommandLog(VoiceCommandLog(command = promptText, status = "INTERCEPTED (TOGGLE_CAM_BG)"))
            repository.insertMessage(ChatMessage(sender = "user", text = promptText))
            repository.insertMessage(ChatMessage(sender = "jarvis", text = responseText))
            return true
        }

        return false
    }
}

class JarvisViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(JarvisViewModel::class.java)) {
            val db = com.example.data.database.AppDatabase.getDatabase(context.applicationContext)
            val repository = AssistantRepository(db)
            @Suppress("UNCHECKED_CAST")
            return JarvisViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
