package com.example.myassistant

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat

/**
 * Hands-free mode. Listens all the time, waits for the assistant's name,
 * then takes the command, answers by voice and goes back to listening.
 */
class ListenService : Service() {

    private lateinit var prefs: Prefs
    private lateinit var voice: Voice
    private lateinit var assistant: Assistant

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var running = false
    private var busy = false            // true while the assistant is speaking
    private var awaitingCommand = false // true after the name was heard on its own

    private val startRunnable = Runnable { startListening() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        voice = Voice(this)
        assistant = Assistant(this, prefs, speak = { text, tag -> speakThenResume(text, tag) })
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!running) {
            try {
                startAsForeground()
            } catch (e: Exception) {
                stopSelf()
                return START_NOT_STICKY
            }
            running = true
            prefs.handsFree = true
            acquireWakeLock()
            scheduleListen(300)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacks(startRunnable)
        destroyRecognizer()
        voice.shutdown()
        wakeLock?.let { if (it.isHeld) it.release() }
        prefs.handsFree = false
        super.onDestroy()
    }

    // --------------------------------------------------------- notification

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.channel_name),
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, ListenService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text, prefs.nameList.first()))
            .setContentIntent(openApp)
            .addAction(0, getString(R.string.notif_stop), stop)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "myassistant:listen").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    // ------------------------------------------------------------ listening

    private fun scheduleListen(delayMs: Long) {
        main.removeCallbacks(startRunnable)
        if (running) main.postDelayed(startRunnable, delayMs)
    }

    private fun destroyRecognizer() {
        recognizer?.let {
            try {
                it.cancel()
                it.destroy()
            } catch (e: Exception) {
                // already gone
            }
        }
        recognizer = null
    }

    private fun startListening() {
        if (!running || busy) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf()
            return
        }
        destroyRecognizer()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        r.setRecognitionListener(listener)
        recognizer = r
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.lang.tag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }
        try {
            r.startListening(intent)
        } catch (e: Exception) {
            scheduleListen(2000)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
            if (!running || busy) return
            awaitingCommand = false
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> stopSelf()
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> scheduleListen(150)
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> scheduleListen(1500)
                else -> scheduleListen(2000)
            }
        }

        override fun onResults(results: Bundle?) {
            if (!running || busy) return
            val alternatives = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
            val names = prefs.nameList

            if (awaitingCommand) {
                awaitingCommand = false
                val first = alternatives.firstOrNull()
                if (first.isNullOrBlank()) {
                    scheduleListen(150)
                    return
                }
                // The name may be repeated before the command; remove it if so.
                val command = alternatives.firstNotNullOfOrNull {
                    Wake.afterWake(it, names)?.takeIf { rest -> rest.isNotBlank() }
                } ?: first
                process(command)
            } else {
                val command = alternatives.firstNotNullOfOrNull { Wake.afterWake(it, names) }
                when {
                    command == null -> scheduleListen(100)
                    command.isBlank() -> {
                        awaitingCommand = true
                        process("")
                    }
                    else -> process(command)
                }
            }
        }
    }

    private fun process(command: String) {
        busy = false
        assistant.handle(command)
        if (!busy) scheduleListen(200)
    }

    /** Stops listening while speaking (so it doesn't hear itself), then listens again. */
    private fun speakThenResume(text: String, tag: String) {
        busy = true
        main.removeCallbacks(startRunnable)
        destroyRecognizer()
        voice.speak(text, tag) {
            busy = false
            scheduleListen(400)
        }
    }

    companion object {
        const val ACTION_STOP = "com.example.myassistant.STOP"
        private const val CHANNEL_ID = "listening"
        private const val NOTIF_ID = 1
    }
}
