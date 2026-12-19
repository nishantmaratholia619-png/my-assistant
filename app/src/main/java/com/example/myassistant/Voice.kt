package com.example.myassistant

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Speaks text out loud and tells you when it has finished. */
class Voice(context: Context) {

    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var pending: (() -> Unit)? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        ready = status == TextToSpeech.SUCCESS
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                finish()
            }

            @Suppress("OVERRIDE_DEPRECATION")
            override fun onError(utteranceId: String?) {
                finish()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                finish()
            }
        })
    }

    private fun finish() {
        main.post {
            val callback = pending
            pending = null
            callback?.invoke()
        }
    }

    /**
     * Speaks [text] in the voice for [tag] (for example "ta-IN").
     * [onDone] is called when speaking ends, or straight away if the voice is not available.
     * Returns false when nothing could be spoken.
     */
    fun speak(text: String, tag: String, onDone: (() -> Unit)? = null): Boolean {
        if (!ready) {
            onDone?.invoke()
            return false
        }
        val result = tts.setLanguage(Locale.forLanguageTag(tag))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            onDone?.invoke()
            return false
        }
        pending = onDone
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "assistant")
        return true
    }

    fun stop() {
        pending = null
        tts.stop()
    }

    fun shutdown() {
        pending = null
        tts.stop()
        tts.shutdown()
    }
}
