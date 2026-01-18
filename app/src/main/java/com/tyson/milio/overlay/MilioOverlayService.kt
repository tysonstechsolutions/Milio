package com.tyson.milio.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.tyson.milio.MainActivity
import com.tyson.milio.R
import com.tyson.milio.ai.ClaudeClient
import com.tyson.milio.ai.SpeechManager
import com.tyson.milio.data.MilioDatabase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import java.io.ByteArrayOutputStream
import android.util.Base64
import javax.inject.Inject

private const val TAG = "MilioOverlayService"
private const val CHANNEL_ID = "milio_overlay_channel"
private const val NOTIFICATION_ID = 1001

/**
 * Foreground service that provides:
 * 1. Always-on voice trigger ("Hey Milio")
 * 2. Screen capture capability
 * 3. Floating overlay UI for responses
 */
@AndroidEntryPoint
class MilioOverlayService : Service() {

    @Inject
    lateinit var claudeClient: ClaudeClient

    @Inject
    lateinit var speechManager: SpeechManager

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val handler = Handler(Looper.getMainLooper())

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var bubbleView: View? = null
    private var isOverlayShowing = false
    private var isBubbleShowing = false

    // Screen capture
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var screenDensity = 0
    private var screenWidth = 0
    private var screenHeight = 0

    // Voice listening state
    private var isListeningForWakeWord = false
    private var isListeningForCommand = false

    companion object {
        var mediaProjectionIntent: Intent? = null
        var resultCode: Int = 0

        fun startService(context: Context) {
            val intent = Intent(context, MilioOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, MilioOverlayService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Milio Overlay Service starting...")

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        // Get screen metrics
        val metrics = DisplayMetrics()
        windowManager?.defaultDisplay?.getMetrics(metrics)
        screenDensity = metrics.densityDpi
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        // Show the floating bubble
        showBubble()

        // Start listening for voice commands
        startVoiceListening()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        intent?.let {
            when (it.action) {
                ACTION_CAPTURE_SCREEN -> captureScreen()
                ACTION_ANALYZE_SPARK -> analyzeSparkOffers()
                ACTION_HIDE_OVERLAY -> hideOverlay()
                ACTION_SHOW_BUBBLE -> showBubble()
                else -> { /* ignore other actions */ }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        hideOverlay()
        hideBubble()
        stopVoiceListening()
        releaseMediaProjection()
        Log.i(TAG, "Milio Overlay Service stopped")
    }

    // ==================== FLOATING BUBBLE ====================

    private fun showBubble() {
        if (isBubbleShowing) return

        try {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else
                    WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = 20
                y = 200
            }

            bubbleView = LayoutInflater.from(this).inflate(R.layout.overlay_bubble, null)

            // Make bubble draggable
            var initialX = 0
            var initialY = 0
            var initialTouchX = 0f
            var initialTouchY = 0f

            bubbleView?.setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX - (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager?.updateViewLayout(bubbleView, params)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        // If barely moved, treat as click
                        val moved = Math.abs(event.rawX - initialTouchX) < 10 &&
                                   Math.abs(event.rawY - initialTouchY) < 10
                        if (moved) {
                            onBubbleClicked()
                        }
                        true
                    }
                    else -> false
                }
            }

            windowManager?.addView(bubbleView, params)
            isBubbleShowing = true
            Log.i(TAG, "Floating bubble shown")

        } catch (e: Exception) {
            Log.e(TAG, "Failed to show bubble", e)
        }
    }

    private fun hideBubble() {
        try {
            bubbleView?.let {
                windowManager?.removeView(it)
                bubbleView = null
            }
            isBubbleShowing = false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to hide bubble", e)
        }
    }

    private fun onBubbleClicked() {
        // Start listening for command
        startCommandListening()
    }

    // ==================== OVERLAY RESPONSE ====================

    private fun showOverlay(message: String, isLoading: Boolean = false) {
        handler.post {
            try {
                hideOverlay() // Remove existing first

                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    else
                        WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.BOTTOM
                    y = 100
                }

                overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_response, null)

                overlayView?.findViewById<TextView>(R.id.responseText)?.text = message
                overlayView?.findViewById<View>(R.id.loadingIndicator)?.visibility =
                    if (isLoading) View.VISIBLE else View.GONE

                // Close button
                overlayView?.findViewById<View>(R.id.closeButton)?.setOnClickListener {
                    hideOverlay()
                }

                windowManager?.addView(overlayView, params)
                isOverlayShowing = true

                // Auto-hide after 15 seconds if not loading
                if (!isLoading) {
                    handler.postDelayed({ hideOverlay() }, 15000)
                }

            } catch (e: Exception) {
                Log.e(TAG, "Failed to show overlay", e)
            }
        }
    }

    private fun hideOverlay() {
        try {
            overlayView?.let {
                windowManager?.removeView(it)
                overlayView = null
            }
            isOverlayShowing = false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to hide overlay", e)
        }
    }

    // ==================== VOICE LISTENING ====================

    private fun startVoiceListening() {
        // Start continuous listening for wake word
        isListeningForWakeWord = true
        Log.i(TAG, "Voice listening started - say 'Hey Milio'")
    }

    private fun stopVoiceListening() {
        isListeningForWakeWord = false
        isListeningForCommand = false
        speechManager.stopListening()
    }

    private fun startCommandListening() {
        showOverlay("Listening...", isLoading = true)
        isListeningForCommand = true

        serviceScope.launch {
            speechManager.startListening()

            // Collect speech result
            speechManager.speechResult.collect { result ->
                if (result != null && isListeningForCommand) {
                    isListeningForCommand = false
                    speechManager.clearResult()
                    processVoiceCommand(result)
                }
            }
        }

        // Timeout after 10 seconds
        handler.postDelayed({
            if (isListeningForCommand) {
                isListeningForCommand = false
                speechManager.stopListening()
                showOverlay("Didn't hear anything. Tap bubble to try again.")
            }
        }, 10000)
    }

    private fun processVoiceCommand(command: String) {
        Log.i(TAG, "Voice command received: $command")

        val lowerCommand = command.lowercase()

        when {
            lowerCommand.contains("screen") ||
            lowerCommand.contains("look") ||
            lowerCommand.contains("offer") ||
            lowerCommand.contains("spark") -> {
                analyzeSparkOffers()
            }
            lowerCommand.contains("close") ||
            lowerCommand.contains("hide") ||
            lowerCommand.contains("dismiss") -> {
                hideOverlay()
            }
            else -> {
                // General question - pass to Claude
                answerQuestion(command)
            }
        }
    }

    // ==================== SCREEN CAPTURE ====================

    private fun setupMediaProjection() {
        if (mediaProjectionIntent == null) {
            Log.w(TAG, "No media projection permission - need to request first")
            return
        }

        val projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjection = projectionManager.getMediaProjection(resultCode, mediaProjectionIntent!!)

        imageReader = ImageReader.newInstance(
            screenWidth, screenHeight,
            PixelFormat.RGBA_8888, 2
        )

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "MilioScreenCapture",
            screenWidth, screenHeight, screenDensity,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, null
        )
    }

    private fun captureScreen(): Bitmap? {
        if (virtualDisplay == null) {
            setupMediaProjection()
        }

        return try {
            val image = imageReader?.acquireLatestImage()
            if (image != null) {
                val planes = image.planes
                val buffer = planes[0].buffer
                val pixelStride = planes[0].pixelStride
                val rowStride = planes[0].rowStride
                val rowPadding = rowStride - pixelStride * screenWidth

                val bitmap = Bitmap.createBitmap(
                    screenWidth + rowPadding / pixelStride,
                    screenHeight,
                    Bitmap.Config.ARGB_8888
                )
                bitmap.copyPixelsFromBuffer(buffer)
                image.close()

                // Crop to actual screen size
                Bitmap.createBitmap(bitmap, 0, 0, screenWidth, screenHeight)
            } else {
                Log.w(TAG, "No image available from screen capture")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Screen capture failed", e)
            null
        }
    }

    private fun releaseMediaProjection() {
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    // ==================== SPARK ANALYSIS ====================

    private fun analyzeSparkOffers() {
        showOverlay("Analyzing your screen...", isLoading = true)

        serviceScope.launch {
            try {
                // Capture screen
                val bitmap = captureScreen()
                if (bitmap == null) {
                    showOverlay("Couldn't capture screen. Make sure screen capture is enabled in Settings.")
                    return@launch
                }

                // Convert to base64
                val outputStream = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                val base64 = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

                // Get API key from stored settings
                val db = MilioDatabase.getDatabase(applicationContext)
                val storedKey = db.chatDao().getApiKey()
                if (storedKey.isNullOrBlank()) {
                    showOverlay("Please set your Claude API key in Settings")
                    return@launch
                }
                val apiKey = storedKey

                // Send to Claude for analysis
                val prompt = """
                    You are analyzing a screenshot of the Walmart Spark delivery driver app.

                    Look at the delivery offers shown and analyze them. For each offer visible:
                    1. Identify the pay amount
                    2. Identify the store location (if visible)
                    3. Identify the delivery distance/address
                    4. Estimate the number of items/orders

                    Then recommend the BEST offer based on:
                    - Pay per mile (higher is better)
                    - Total time estimate
                    - Whether it's a batch (multiple deliveries)

                    Give a SHORT, DIRECT recommendation like:
                    "Take the $18 order - it's $2.50/mile to a close neighborhood. Skip the $12 batch - too far for the pay."

                    Be concise - this will be shown as an overlay while driving.
                    If this isn't a Spark app screen, just say "I don't see Spark offers on this screen."
                """.trimIndent()

                val result = claudeClient.processImage(
                    apiKey = apiKey,
                    imageBase64 = base64,
                    mediaType = "image/jpeg",
                    prompt = prompt
                )

                result.onSuccess { response ->
                    showOverlay(response)
                    // Also speak the response
                    speechManager.speak(response)
                }.onFailure { error ->
                    showOverlay("Analysis failed: ${error.message}")
                }

            } catch (e: Exception) {
                Log.e(TAG, "Spark analysis failed", e)
                showOverlay("Error: ${e.message}")
            }
        }
    }

    private fun answerQuestion(question: String) {
        showOverlay("Thinking...", isLoading = true)

        serviceScope.launch {
            try {
                val db = MilioDatabase.getDatabase(applicationContext)
                val storedKey = db.chatDao().getApiKey()
                if (storedKey.isNullOrBlank()) {
                    showOverlay("Please set your Claude API key in Settings")
                    return@launch
                }
                val apiKey = storedKey

                val result = claudeClient.sendMessage(
                    apiKey = apiKey,
                    messages = listOf(com.tyson.milio.ai.ChatMessageDto("user", question)),
                    systemPrompt = "You are Milio, a helpful assistant. Give brief, direct answers suitable for showing as a small overlay on a phone screen. Keep responses under 3 sentences.",
                    useFastModel = true
                )

                result.onSuccess { response ->
                    showOverlay(response)
                    speechManager.speak(response)
                }.onFailure { error ->
                    showOverlay("Error: ${error.message}")
                }

            } catch (e: Exception) {
                showOverlay("Error: ${e.message}")
            }
        }
    }

    // ==================== NOTIFICATION ====================

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Milio Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Milio overlay assistant running"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Milio is ready")
            .setContentText("Tap the bubble or say 'Hey Milio'")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}

// Action constants
const val ACTION_CAPTURE_SCREEN = "com.tyson.milio.CAPTURE_SCREEN"
const val ACTION_ANALYZE_SPARK = "com.tyson.milio.ANALYZE_SPARK"
const val ACTION_HIDE_OVERLAY = "com.tyson.milio.HIDE_OVERLAY"
const val ACTION_SHOW_BUBBLE = "com.tyson.milio.SHOW_BUBBLE"
