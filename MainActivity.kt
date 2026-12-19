package com.example.myassistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var voice: Voice
    private lateinit var assistant: Assistant

    private lateinit var tvTitle: TextView
    private lateinit var etName: EditText
    private lateinit var spLang: Spinner
    private lateinit var tvHeard: TextView
    private lateinit var tvReply: TextView
    private lateinit var btnMic: Button
    private lateinit var btnHandsFree: Button

    private var recognizer: SpeechRecognizer? = null
    private var awaitingOverlay = false

    // ---------------------------------------------------------------- setup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = Prefs(this)
        voice = Voice(this)
        assistant = Assistant(
            this, prefs,
            speak = { text, tag -> show(text, tag) },
            onNeedContacts = {
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.READ_CONTACTS), REQ_CONTACTS
                )
            }
        )

        tvTitle = findViewById(R.id.tvTitle)
        etName = findViewById(R.id.etName)
        spLang = findViewById(R.id.spLang)
        tvHeard = findViewById(R.id.tvHeard)
        tvReply = findViewById(R.id.tvReply)
        btnMic = findViewById(R.id.btnMic)
        btnHandsFree = findViewById(R.id.btnHandsFree)

        etName.setText(prefs.names)
        updateTitle()

        spLang.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            LANGUAGES.map { it.label }
        )
        spLang.setSelection(prefs.langIndex)
        spLang.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.langIndex = position
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btnSave).setOnClickListener { saveName() }
        btnMic.setOnClickListener { onMicClicked() }
        btnHandsFree.setOnClickListener { toggleHandsFree() }
    }

    override fun onResume() {
        super.onResume()
        if (awaitingOverlay) {
            awaitingOverlay = false
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, R.string.overlay_missing, Toast.LENGTH_LONG).show()
            }
            startHandsFree()
        }
        refreshHandsFreeUi()
    }

    override fun onDestroy() {
        recognizer?.destroy()
        voice.shutdown()
        super.onDestroy()
    }

    private fun updateTitle() {
        tvTitle.text = getString(R.string.hello_fmt, prefs.nameList.first())
    }

    private fun saveName() {
        val name = etName.text.toString().trim()
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.name_empty, Toast.LENGTH_SHORT).show()
            return
        }
        prefs.names = name
        updateTitle()
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
    }

    /** Shows a reply on screen and speaks it. */
    private fun show(text: String, tag: String) {
        tvReply.text = text
        if (!voice.speak(text, tag)) {
            Toast.makeText(this, R.string.tts_missing, Toast.LENGTH_LONG).show()
        }
    }

    private fun say(msg: Msg) {
        val lang = prefs.lang
        show(Lexicon.reply(lang.code, msg), lang.tag)
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    // ---------------------------------------------------- mic button (manual)

    private fun onMicClicked() {
        if (hasPermission(Manifest.permission.RECORD_AUDIO)) {
            startListening()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), REQ_AUDIO)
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
            say(Msg.DIDNT_CATCH)
        }

        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
            if (text.isNullOrBlank()) {
                say(Msg.DIDNT_CATCH)
                return
            }
            tvHeard.text = getString(R.string.heard_fmt, text)
            // If the name was said first, handle only what came after it.
            assistant.handle(Wake.afterWake(text, prefs.nameList) ?: text)
        }
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, R.string.no_recognition, Toast.LENGTH_LONG).show()
            return
        }
        voice.stop()
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also {
            it.setRecognitionListener(listener)
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.lang.tag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        tvHeard.text = getString(R.string.listening)
        tvReply.text = ""
        recognizer?.startListening(intent)
    }

    // ----------------------------------------------------------- hands-free

    private fun handsFreePermissions(): List<String> {
        val list = mutableListOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS)
        if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.POST_NOTIFICATIONS)
        return list
    }

    private fun toggleHandsFree() {
        if (prefs.handsFree) {
            stopHandsFree()
            return
        }
        val missing = handsFreePermissions().filter { !hasPermission(it) }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQ_HANDSFREE)
        } else {
            askOverlayThenStart()
        }
    }

    /**
     * "Display over other apps" lets the service open apps, the dialer and alarms
     * while the screen is off or another app is in front. Android blocks that otherwise.
     */
    private fun askOverlayThenStart() {
        if (Settings.canDrawOverlays(this)) {
            startHandsFree()
            return
        }
        awaitingOverlay = true
        Toast.makeText(this, R.string.overlay_hint, Toast.LENGTH_LONG).show()
        try {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        } catch (e: Exception) {
            awaitingOverlay = false
            startHandsFree()
        }
    }

    private fun startHandsFree() {
        recognizer?.destroy()
        recognizer = null
        voice.stop()
        try {
            ContextCompat.startForegroundService(this, Intent(this, ListenService::class.java))
            prefs.handsFree = true
            Toast.makeText(
                this, getString(R.string.hands_started, prefs.nameList.first()), Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            prefs.handsFree = false
        }
        refreshHandsFreeUi()
    }

    private fun stopHandsFree() {
        stopService(Intent(this, ListenService::class.java))
        prefs.handsFree = false
        refreshHandsFreeUi()
    }

    private fun refreshHandsFreeUi() {
        val on = prefs.handsFree
        btnHandsFree.setText(if (on) R.string.hands_on else R.string.hands_off)
        btnMic.isEnabled = !on
        btnMic.alpha = if (on) 0.4f else 1f
    }

    // ---------------------------------------------------------- permissions

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQ_AUDIO -> {
                if (hasPermission(Manifest.permission.RECORD_AUDIO)) startListening() else say(Msg.NEED_MIC)
            }
            REQ_CONTACTS -> {
                if (hasPermission(Manifest.permission.READ_CONTACTS)) say(Msg.YES) else say(Msg.NEED_CONTACTS)
            }
            REQ_HANDSFREE -> {
                if (hasPermission(Manifest.permission.RECORD_AUDIO)) askOverlayThenStart() else say(Msg.NEED_MIC)
            }
        }
    }

    companion object {
        private const val REQ_AUDIO = 1
        private const val REQ_CONTACTS = 2
        private const val REQ_HANDSFREE = 3
    }
}
