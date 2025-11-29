package com.abishee.frauddetection.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import com.abishee.frauddetection.R
import com.abishee.frauddetection.analyzer.CallScamAnalyzer
import com.abishee.frauddetection.data.*
import kotlinx.coroutines.*
import java.util.UUID

/**
 * Foreground service for real-time call screening
 * Listens to calls and detects scam patterns using AI
 */
class CallScreeningService : Service() {

    private var speechRecognizer: SpeechRecognizer? = null
    private val scamAnalyzer = CallScamAnalyzer()

    private var currentCallSession: CallSession? = null
    private val transcriptBuffer = StringBuilder()
    private var serviceJob: Job? = null
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private val activeAlerts = mutableListOf<ScamAlert>()
    private var isListening = false

    // Handler for main thread operations (required for SpeechRecognizer)
    private val mainHandler = Handler(Looper.getMainLooper())

    companion object {
        private const val TAG = "CallScreeningService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "call_screening_channel"
        const val ACTION_START_SCREENING = "START_SCREENING"
        const val ACTION_STOP_SCREENING = "STOP_SCREENING"
        const val EXTRA_PHONE_NUMBER = "phone_number"
        const val EXTRA_CALL_ID = "call_id"
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "CallScreeningService created")
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SCREENING -> {
                val phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: "Unknown"
                val callId = intent.getStringExtra(EXTRA_CALL_ID) ?: UUID.randomUUID().toString()

                try {
                    startForeground(NOTIFICATION_ID, createNotification("Monitoring call..."))
                    Log.d(TAG, "Started as foreground service")
                    startCallScreening(callId, phoneNumber)
                } catch (e: SecurityException) {
                    Log.e(TAG, "Cannot start foreground service - permissions not granted", e)
                    // Stop service if can't start foreground
                    stopSelf()
                } catch (e: Exception) {
                    Log.e(TAG, "Error starting call screening", e)
                    stopSelf()
                }
            }
            ACTION_STOP_SCREENING -> {
                stopCallScreening()
                stopSelf()
            }
        }

        return START_STICKY
    }

    /**
     * Start monitoring call for scam patterns
     */
    private fun startCallScreening(callId: String, phoneNumber: String) {
        Log.d(TAG, "Starting call screening for $phoneNumber")

        try {
            currentCallSession = CallSession(
                callId = callId,
                phoneNumber = phoneNumber,
                startTime = System.currentTimeMillis()
            )

            transcriptBuffer.clear()
            activeAlerts.clear()

            // Check if speech recognition is available
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                Log.e(TAG, "Speech recognition not available on this device")
                updateNotification("Speech recognition not available")
                return
            }

            // Show notification about speakerphone requirement
            updateNotification("⚠️ TAP TO ENABLE SPEAKERPHONE - Required for monitoring")

            // Show prominent speakerphone alert
            showSpeakerphoneReminder()

            // Delay speech recognizer initialization to give user time to enable speaker
            mainHandler.postDelayed({
                if (currentCallSession != null) {
                    // Initialize speech recognizer
                    initializeSpeechRecognizer()

                    // Start listening
                    startListening()

                    Log.d(TAG, "Call screening started - listening for speech")
                }
            }, 3000) // 3 second delay for user to enable speakerphone

            Log.d(TAG, "Call screening initialized - waiting for speakerphone activation")

        } catch (e: Exception) {
            Log.e(TAG, "Error starting call screening", e)
            updateNotification("Call screening error")
        }
    }

    /**
     * Initialize speech recognizer
     */
    private fun initializeSpeechRecognizer() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                Log.e(TAG, "Speech recognition not available")
                return
            }

            Log.d(TAG, "Creating speech recognizer...")
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: android.os.Bundle?) {
                    Log.d(TAG, "Ready for speech")
                    isListening = true
                }

                override fun onBeginningOfSpeech() {
                    Log.d(TAG, "Speech started")
                }

                override fun onRmsChanged(rmsdB: Float) {
                    // Audio level monitoring (optional)
                }

                override fun onBufferReceived(buffer: ByteArray?) {
                    // Raw audio buffer (optional)
                }

                override fun onEndOfSpeech() {
                    Log.d(TAG, "Speech ended")
                    isListening = false

                    // Restart listening for continuous monitoring
                    if (currentCallSession != null) {
                        startListening()
                    }
                }

                override fun onError(error: Int) {
                    val errorMessage = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected (speakerphone off?)"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error (mic busy?)"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_CLIENT -> "Client error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Missing permissions"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
                        SpeechRecognizer.ERROR_SERVER -> "Server error"
                        else -> "Unknown error ($error)"
                    }

                    Log.w(TAG, "Speech recognition error: $errorMessage (code: $error)")
                    isListening = false

                    // Handle critical errors differently
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> {
                            // Most common - speakerphone is likely off
                            // Retry with longer delay to avoid battery drain
                            if (currentCallSession != null) {
                                mainHandler.postDelayed({
                                    if (currentCallSession != null) {
                                        startListening()
                                    }
                                }, 2500) // 2.5 second delay
                            }
                        }
                        SpeechRecognizer.ERROR_AUDIO,
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                            // Microphone conflict - wait longer
                            updateNotification("⚠️ Mic busy - Enable speakerphone and try again")
                            if (currentCallSession != null) {
                                mainHandler.postDelayed({
                                    if (currentCallSession != null) {
                                        startListening()
                                    }
                                }, 3000) // 3 second delay for mic conflicts
                            }
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            // Critical - stop trying
                            Log.e(TAG, "Missing RECORD_AUDIO permission!")
                            updateNotification("❌ Missing microphone permission")
                            // Don't retry
                        }
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                            // Network issue - wait and retry
                            updateNotification("⚠️ Network error - retrying...")
                            if (currentCallSession != null) {
                                mainHandler.postDelayed({
                                    if (currentCallSession != null) {
                                        startListening()
                                    }
                                }, 2000)
                            }
                        }
                        else -> {
                            // Other errors - standard retry
                            if (currentCallSession != null) {
                                mainHandler.postDelayed({
                                    if (currentCallSession != null) {
                                        startListening()
                                    }
                                }, 1500)
                            }
                        }
                    }
                }

                override fun onResults(results: android.os.Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val recognizedText = matches[0]
                        Log.d(TAG, "Recognized: $recognizedText")

                        // Process recognized text
                        processRecognizedText(recognizedText)
                    }
                }

                override fun onPartialResults(partialResults: android.os.Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val partialText = matches[0]
                        Log.d(TAG, "Partial: $partialText")

                        // Can process partial results for faster detection
                        processRecognizedText(partialText, isPartial = true)
                    }
                }

                override fun onEvent(eventType: Int, params: android.os.Bundle?) {
                    // Speech events
                }
            })
            }

            Log.d(TAG, "Speech recognizer initialized successfully")

        } catch (e: Exception) {
            Log.e(TAG, "Error initializing speech recognizer", e)
        }
    }

    /**
     * Start listening to audio
     * MUST be called from main thread (SpeechRecognizer requirement)
     */
    private fun startListening() {
        // Ensure we're on the main thread
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { startListening() }
            return
        }

        if (isListening) {
            Log.d(TAG, "Already listening")
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN") // Indian English
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        try {
            speechRecognizer?.startListening(intent)
            Log.d(TAG, "Started listening")
        } catch (e: Exception) {
            Log.e(TAG, "Error starting speech recognition", e)
        }
    }

    /**
     * Process recognized text for scam patterns
     */
    private fun processRecognizedText(text: String, isPartial: Boolean = false) {
        // Add to transcript
        if (!isPartial) {
            transcriptBuffer.append(" ").append(text)
        }

        // Update current call session
        currentCallSession = currentCallSession?.copy(
            transcription = transcriptBuffer.toString()
        )

        // Analyze for scam patterns in background
        serviceScope.launch {
            try {
                // Quick pattern check (fast, local)
                val quickPatterns = scamAnalyzer.getScamPatterns().filter { pattern ->
                    pattern.keywords.any { keyword ->
                        text.contains(keyword, ignoreCase = true)
                    }
                }

                if (quickPatterns.isNotEmpty()) {
                    Log.w(TAG, "⚠️ Scam pattern detected: ${quickPatterns.map { it.type }}")

                    // Create and show alerts
                    for (pattern in quickPatterns) {
                        val alert = scamAnalyzer.createScamAlert(pattern, text)

                        // Avoid duplicate alerts
                        if (!activeAlerts.any { it.alertType == alert.alertType }) {
                            activeAlerts.add(alert)
                            showScamAlert(alert)
                        }
                    }

                    // Update notification
                    updateNotification("⚠️ SCAM ALERT: ${quickPatterns.first().type.displayName}")
                }

                // For critical patterns, do full AI analysis
                if (quickPatterns.any { it.severity == AlertSeverity.CRITICAL } && transcriptBuffer.length > 50) {
                    performFullAnalysis()
                }

            } catch (e: Exception) {
                Log.e(TAG, "Error processing text", e)
            }
        }
    }

    /**
     * Perform full AI analysis of conversation
     */
    private suspend fun performFullAnalysis() {
        try {
            val transcript = transcriptBuffer.toString()
            if (transcript.length < 30) return // Need minimum text

            Log.d(TAG, "Performing full AI analysis...")

            val analysisResult = scamAnalyzer.analyzeConversation(
                transcript = transcript,
                phoneNumber = currentCallSession?.phoneNumber
            )

            Log.d(TAG, "AI Analysis: Scam=${analysisResult.isScamCall}, Risk=${analysisResult.overallRiskScore}")

            // Update call session
            currentCallSession = currentCallSession?.copy(
                isScamCall = analysisResult.isScamCall,
                overallRiskScore = analysisResult.overallRiskScore
            )

            // Show critical alert if high risk
            if (analysisResult.overallRiskScore >= 70) {
                withContext(Dispatchers.Main) {
                    showCriticalScamAlert(analysisResult)
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error in full analysis", e)
        }
    }

    /**
     * Show scam alert to user
     */
    private fun showScamAlert(alert: ScamAlert) {
        Log.w(TAG, "SCAM ALERT: ${alert.alertType.displayName}")

        // Create alert notification
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle("⚠️ SCAM ALERT: ${alert.alertType.displayName}")
            .setContentText(alert.explanation)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("${alert.explanation}\n\n${alert.recommendation}")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false)
            .setOngoing(true)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()

        // Use different notification ID for alerts
        notificationManager.notify(NOTIFICATION_ID + 1, notification)

        // Broadcast alert to app
        val intent = Intent("com.abishee.frauddetection.SCAM_ALERT").apply {
            putExtra("alert_type", alert.alertType.name)
            putExtra("alert_severity", alert.severity.name)
            putExtra("explanation", alert.explanation)
            putExtra("recommendation", alert.recommendation)
        }
        sendBroadcast(intent)
    }

    /**
     * Show speakerphone reminder notification
     */
    private fun showSpeakerphoneReminder() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_info)
            .setContentTitle("📢 Enable Speakerphone")
            .setContentText("Call screening requires speakerphone to hear the caller")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("⚠️ IMPORTANT: Enable Speakerphone\n\nDue to Android security restrictions, call screening can only work when the phone is on SPEAKERPHONE mode.\n\nTap the speaker icon during your call to enable monitoring.\n\nThe app cannot access call audio directly for your privacy and security.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 300, 200, 300))
            .build()

        notificationManager.notify(NOTIFICATION_ID + 3, notification)
    }

    /**
     * Show critical scam alert with full analysis
     */
    private fun showCriticalScamAlert(analysisResult: CallAnalysisResult) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_warning)
            .setContentTitle("🚨 CRITICAL: Likely Scam Call Detected!")
            .setContentText("Risk Score: ${analysisResult.overallRiskScore}% - ${analysisResult.explanation}")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("RISK: ${analysisResult.overallRiskScore}%\n\n${analysisResult.explanation}\n\nRECOMMENDATIONS:\n${analysisResult.recommendations.joinToString("\n")}")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false)
            .setOngoing(true)
            .setVibrate(longArrayOf(0, 1000, 500, 1000, 500, 1000))
            .build()

        notificationManager.notify(NOTIFICATION_ID + 2, notification)
    }

    /**
     * Stop call screening
     */
    private fun stopCallScreening() {
        Log.d(TAG, "Stopping call screening")

        isListening = false

        // Stop speech recognizer on main thread
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.destroy()
                speechRecognizer = null
                Log.d(TAG, "Speech recognizer stopped and destroyed")
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping speech recognizer", e)
            }
        }

        // Save call session
        currentCallSession?.let { session ->
            val finalSession = session.copy(
                endTime = System.currentTimeMillis(),
                callDuration = System.currentTimeMillis() - session.startTime,
                scamAlerts = activeAlerts.toList()
            )

            // Broadcast call ended
            val intent = Intent("com.abishee.frauddetection.CALL_ENDED").apply {
                putExtra("call_id", finalSession.callId)
                putExtra("is_scam", finalSession.isScamCall)
                putExtra("risk_score", finalSession.overallRiskScore)
            }
            sendBroadcast(intent)

            Log.d(TAG, "Call session saved: ${finalSession.callId}, Scam: ${finalSession.isScamCall}, Alerts: ${activeAlerts.size}")
        }

        currentCallSession = null
        transcriptBuffer.clear()
        activeAlerts.clear()
    }

    /**
     * Create notification channel
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Call Screening",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Real-time scam call detection alerts"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Create foreground notification
     */
    private fun createNotification(contentText: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_call_screening)
            .setContentTitle("Call Screening Active")
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    /**
     * Update notification text
     */
    private fun updateNotification(contentText: String) {
        val notification = createNotification(contentText)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "CallScreeningService destroyed")

        stopCallScreening()
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
