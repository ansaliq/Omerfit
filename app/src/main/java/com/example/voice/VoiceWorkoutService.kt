package com.example.voice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

/**
 * Shared runtime state bridge between [VoiceWorkoutService] and Compose/ViewModel.
 */
object VoiceWorkoutBridge {
    private val _status = MutableStateFlow(VoiceRuntimeStatus())
    val status: StateFlow<VoiceRuntimeStatus> = _status.asStateFlow()

    internal fun updateStatus(transform: (VoiceRuntimeStatus) -> VoiceRuntimeStatus) {
        _status.update(transform)
    }

    internal fun resetToStopped() {
        _status.update {
            it.copy(
                runState = VoiceRunState.STOPPED,
                statusDetail = "",
                audioInterrupted = false
            )
        }
    }
}

/**
 * Foreground Android service powering lock-screen native Text-to-Speech workout guidance
 * with proper AudioFocus handling and persistent notification controls.
 */
class VoiceWorkoutService : Service(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private var pausedByAudioFocus = false
    private var currentRunState = VoiceRunState.STOPPED
    private var activeExerciseName = ""
    private var statusDetail = ""
    private var lastLocaleTag = VoiceLanguage.TR.localeTag
    private var currentSpeechRate = 1.0f
    private var currentVolume = 1.0f
    private var pendingQueue = ArrayDeque<QueuedSpeech>()
    private var activeUtteranceCount = 0

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                tts?.stop()
                hasAudioFocus = false
                activeUtteranceCount = 0
                if (currentRunState == VoiceRunState.ACTIVE) {
                    pausedByAudioFocus = true
                    VoiceWorkoutBridge.updateStatus { it.copy(audioInterrupted = true) }
                    refreshNotification()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Keep speaking gently without blocking system interruptions
                VoiceWorkoutBridge.updateStatus { it.copy(audioInterrupted = false) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                if (pausedByAudioFocus) {
                    pausedByAudioFocus = false
                    VoiceWorkoutBridge.updateStatus { it.copy(audioInterrupted = false) }
                    refreshNotification()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        createNotificationChannel()
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val langCode = intent.getStringExtra(EXTRA_LANGUAGE) ?: VoiceLanguage.TR.code
                val rate = intent.getFloatExtra(EXTRA_RATE, 1.0f).coerceIn(0.6f, 1.5f)
                val vol = intent.getFloatExtra(EXTRA_VOLUME, 1.0f).coerceIn(0f, 1f)
                val exName = intent.getStringExtra(EXTRA_EXERCISE).orEmpty()
                val welcome = intent.getStringExtra(EXTRA_TEXT).orEmpty()

                lastLocaleTag = VoiceLanguage.fromCode(langCode).localeTag
                currentSpeechRate = rate
                currentVolume = vol
                if (exName.isNotBlank()) activeExerciseName = exName
                currentRunState = VoiceRunState.ACTIVE
                pausedByAudioFocus = false
                statusDetail = "Sesli rehber aktif"

                promoteToForeground()
                VoiceWorkoutBridge.updateStatus {
                    it.copy(
                        runState = VoiceRunState.ACTIVE,
                        activeExerciseName = activeExerciseName,
                        statusDetail = statusDetail,
                        audioInterrupted = false
                    )
                }
                if (welcome.isNotBlank()) {
                    enqueueOrSpeak(welcome, lastLocaleTag, rate, vol, flush = true)
                }
            }

            ACTION_PAUSE -> {
                if (currentRunState == VoiceRunState.ACTIVE) {
                    currentRunState = VoiceRunState.PAUSED
                    tts?.stop()
                    activeUtteranceCount = 0
                    abandonAudioFocus()
                    pendingQueue.clear()
                    statusDetail = "Duraklatıldı"
                    VoiceWorkoutBridge.updateStatus {
                        it.copy(runState = VoiceRunState.PAUSED, statusDetail = statusDetail)
                    }
                    refreshNotification()
                }
            }

            ACTION_RESUME -> {
                if (currentRunState == VoiceRunState.PAUSED || currentRunState == VoiceRunState.STOPPED) {
                    currentRunState = VoiceRunState.ACTIVE
                    pausedByAudioFocus = false
                    statusDetail = "Sesli rehber aktif"
                    promoteToForeground()
                    VoiceWorkoutBridge.updateStatus {
                        it.copy(
                            runState = VoiceRunState.ACTIVE,
                            statusDetail = statusDetail,
                            audioInterrupted = false
                        )
                    }
                    refreshNotification()
                }
            }

            ACTION_SPEAK -> {
                val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
                val langCode = intent.getStringExtra(EXTRA_LANGUAGE) ?: VoiceLanguage.TR.code
                val rate = intent.getFloatExtra(EXTRA_RATE, currentSpeechRate).coerceIn(0.6f, 1.5f)
                val vol = intent.getFloatExtra(EXTRA_VOLUME, currentVolume).coerceIn(0f, 1f)
                val flush = intent.getBooleanExtra(EXTRA_FLUSH, false)
                val isPreview = intent.getBooleanExtra(EXTRA_PREVIEW, false)
                val exName = intent.getStringExtra(EXTRA_EXERCISE).orEmpty()
                val detail = intent.getStringExtra(EXTRA_DETAIL).orEmpty()

                if (exName.isNotBlank()) activeExerciseName = exName
                if (detail.isNotBlank()) statusDetail = detail

                lastLocaleTag = VoiceLanguage.fromCode(langCode).localeTag
                currentSpeechRate = rate
                currentVolume = vol

                if (isPreview) {
                    promoteToForeground()
                    enqueueOrSpeak(text, lastLocaleTag, rate, vol, flush = true)
                    // Keep service alive only if actively guiding a workout
                    if (currentRunState == VoiceRunState.STOPPED) {
                        VoiceWorkoutBridge.updateStatus { it.copy(lastAnnouncement = text) }
                    }
                } else if (currentRunState == VoiceRunState.ACTIVE && !pausedByAudioFocus) {
                    promoteToForeground()
                    enqueueOrSpeak(text, lastLocaleTag, rate, vol, flush = flush)
                }
            }

            ACTION_UPDATE_META -> {
                val exName = intent.getStringExtra(EXTRA_EXERCISE).orEmpty()
                val detail = intent.getStringExtra(EXTRA_DETAIL).orEmpty()
                if (exName.isNotBlank()) activeExerciseName = exName
                if (detail.isNotBlank()) statusDetail = detail
                if (currentRunState != VoiceRunState.STOPPED) {
                    VoiceWorkoutBridge.updateStatus {
                        it.copy(activeExerciseName = activeExerciseName, statusDetail = statusDetail)
                    }
                    refreshNotification()
                }
            }

            ACTION_STOP -> {
                stopGuidanceAndSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    activeUtteranceCount = (activeUtteranceCount - 1).coerceAtLeast(0)
                    if (activeUtteranceCount == 0 && pendingQueue.isEmpty()) {
                        abandonAudioFocus()
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    activeUtteranceCount = (activeUtteranceCount - 1).coerceAtLeast(0)
                    if (activeUtteranceCount == 0 && pendingQueue.isEmpty()) {
                        abandonAudioFocus()
                    }
                }
            })
            applyLanguageAndRate(lastLocaleTag, currentSpeechRate)
            VoiceWorkoutBridge.updateStatus { it.copy(ttsReady = true) }

            // Flush any announcements queued before TTS finished initializing
            val toSpeak = pendingQueue.toList()
            pendingQueue.clear()
            toSpeak.forEach { q ->
                speakNow(q.text, q.localeTag, q.rate, q.volume, q.flush)
            }
        } else {
            isTtsReady = false
            val msg = "Cihazın Text-to-Speech (TTS) motoru başlatılamadı."
            Log.w(TAG, msg)
            VoiceWorkoutBridge.updateStatus { it.copy(ttsReady = false, warningMessage = msg) }
        }
    }

    private fun enqueueOrSpeak(text: String, localeTag: String, rate: Float, volume: Float, flush: Boolean) {
        if (text.isBlank()) return
        if (!isTtsReady) {
            if (flush) pendingQueue.clear()
            pendingQueue.addLast(QueuedSpeech(text, localeTag, rate, volume, flush))
            return
        }
        speakNow(text, localeTag, rate, volume, flush)
    }

    private fun speakNow(text: String, localeTag: String, rate: Float, volume: Float, flush: Boolean) {
        val engine = tts ?: return
        applyLanguageAndRate(localeTag, rate)
        if (!requestAudioFocus()) {
            Log.w(TAG, "Audio focus not granted; skipping spoken cue.")
            VoiceWorkoutBridge.updateStatus { it.copy(audioInterrupted = true) }
            return
        }
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        val utteranceId = UUID.randomUUID().toString()
        val mode = if (flush) {
            activeUtteranceCount = 1
            TextToSpeech.QUEUE_FLUSH
        } else {
            activeUtteranceCount += 1
            TextToSpeech.QUEUE_ADD
        }
        engine.speak(text, mode, params, utteranceId)
        VoiceWorkoutBridge.updateStatus {
            it.copy(lastAnnouncement = text, audioInterrupted = false)
        }
        refreshNotification()
    }

    private fun applyLanguageAndRate(localeTag: String, rate: Float) {
        val engine = tts ?: return
        val desiredLocale = Locale.forLanguageTag(localeTag)
        val result = engine.setLanguage(desiredLocale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val warning = if (localeTag.startsWith("tr", ignoreCase = true)) {
                "Türkçe TTS ses paketi cihazda eksik. Varsayılan ses kullanılıyor."
            } else {
                "English TTS voice pack is missing. Using device default."
            }
            VoiceWorkoutBridge.updateStatus { it.copy(warningMessage = warning) }
        } else {
            VoiceWorkoutBridge.updateStatus { it.copy(warningMessage = null) }
        }
        engine.setSpeechRate(rate.coerceIn(0.6f, 1.5f))
        engine.setPitch(1.0f)
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return false
        if (hasAudioFocus) return true
        val res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
            )
        }
        hasAudioFocus = (res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        return hasAudioFocus
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (!hasAudioFocus) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(audioFocusChangeListener)
        }
        hasAudioFocus = false
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to enter foreground cleanly: ${e.message}")
        }
    }

    private fun refreshNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseOrResumeAction = if (currentRunState == VoiceRunState.PAUSED) {
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_play,
                "Devam Et",
                servicePendingIntent(ACTION_RESUME, 101)
            ).build()
        } else {
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_pause,
                "Duraklat",
                servicePendingIntent(ACTION_PAUSE, 102)
            ).build()
        }

        val stopAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Durdur",
            servicePendingIntent(ACTION_STOP, 103)
        ).build()

        val titleText = if (activeExerciseName.isNotBlank()) {
            "Sesli Asistan • $activeExerciseName"
        } else {
            getString(R.string.voice_assistant_title)
        }
        val bodyText = when {
            pausedByAudioFocus -> "Ses kesintisi nedeniyle duraklatıldı"
            currentRunState == VoiceRunState.PAUSED -> "Sesli bildirimler duraklatıldı"
            statusDetail.isNotBlank() -> statusDetail
            else -> "Kilitli ekranda antrenman ve dinlenme rehberi aktif"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setOngoing(currentRunState != VoiceRunState.STOPPED)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPi)
            .addAction(pauseOrResumeAction)
            .addAction(stopAction)
            .build()
    }

    private fun servicePendingIntent(action: String, reqCode: Int): PendingIntent {
        val intent = Intent(this, VoiceWorkoutService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.voice_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.voice_notification_channel_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun stopGuidanceAndSelf() {
        currentRunState = VoiceRunState.STOPPED
        pausedByAudioFocus = false
        pendingQueue.clear()
        activeUtteranceCount = 0
        tts?.stop()
        abandonAudioFocus()
        VoiceWorkoutBridge.resetToStopped()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        pendingQueue.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
        abandonAudioFocus()
        VoiceWorkoutBridge.resetToStopped()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private data class QueuedSpeech(
        val text: String,
        val localeTag: String,
        val rate: Float,
        val volume: Float,
        val flush: Boolean
    )

    companion object {
        private const val TAG = "VoiceWorkoutService"
        private const val CHANNEL_ID = "voice_workout_assistant_channel"
        private const val NOTIFICATION_ID = 4108

        const val ACTION_START = "com.example.voice.ACTION_START"
        const val ACTION_PAUSE = "com.example.voice.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.voice.ACTION_RESUME"
        const val ACTION_STOP = "com.example.voice.ACTION_STOP"
        const val ACTION_SPEAK = "com.example.voice.ACTION_SPEAK"
        const val ACTION_UPDATE_META = "com.example.voice.ACTION_UPDATE_META"

        const val EXTRA_TEXT = "extra_text"
        const val EXTRA_LANGUAGE = "extra_language"
        const val EXTRA_RATE = "extra_rate"
        const val EXTRA_VOLUME = "extra_volume"
        const val EXTRA_FLUSH = "extra_flush"
        const val EXTRA_PREVIEW = "extra_preview"
        const val EXTRA_EXERCISE = "extra_exercise"
        const val EXTRA_DETAIL = "extra_detail"

        fun startSession(
            context: Context,
            settings: VoiceAssistantSettings,
            exerciseName: String,
            welcomeText: String
        ) {
            val intent = Intent(context, VoiceWorkoutService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LANGUAGE, settings.language.code)
                putExtra(EXTRA_RATE, settings.speechRate)
                putExtra(EXTRA_VOLUME, settings.volume)
                putExtra(EXTRA_EXERCISE, exerciseName)
                putExtra(EXTRA_TEXT, welcomeText)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendSimpleAction(context: Context, action: String) {
            val intent = Intent(context, VoiceWorkoutService::class.java).apply { this.action = action }
            context.startService(intent)
        }

        fun speakCue(
            context: Context,
            text: String,
            settings: VoiceAssistantSettings,
            flush: Boolean = false,
            isPreview: Boolean = false,
            exerciseName: String = "",
            detail: String = ""
        ) {
            if (text.isBlank()) return
            val intent = Intent(context, VoiceWorkoutService::class.java).apply {
                action = ACTION_SPEAK
                putExtra(EXTRA_TEXT, text)
                putExtra(EXTRA_LANGUAGE, settings.language.code)
                putExtra(EXTRA_RATE, settings.speechRate)
                putExtra(EXTRA_VOLUME, settings.volume)
                putExtra(EXTRA_FLUSH, flush)
                putExtra(EXTRA_PREVIEW, isPreview)
                putExtra(EXTRA_EXERCISE, exerciseName)
                putExtra(EXTRA_DETAIL, detail)
            }
            try {
                if (isPreview) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to dispatch voice cue: ${e.message}")
            }
        }

        fun updateMetadata(context: Context, exerciseName: String, detail: String) {
            val intent = Intent(context, VoiceWorkoutService::class.java).apply {
                action = ACTION_UPDATE_META
                putExtra(EXTRA_EXERCISE, exerciseName)
                putExtra(EXTRA_DETAIL, detail)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                // Service may not be running
            }
        }
    }
}
