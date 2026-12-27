package com.remotedrive.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvState: TextView
    private lateinit var tvLog: TextView
    private lateinit var etApiKey: EditText
    private var tts: TextToSpeech? = null

    private val audioPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startListening() else tvLog.text = "RECORD_AUDIO denied"
        }

    private val speechLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            if (res.resultCode == RESULT_OK) {
                val spoken = res.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                    ?.firstOrNull()
                    .orEmpty()
                tvLog.text = "Heard: $spoken"
                val cmdBack = "\u0627\u0631\u062c\u0639"
                val cmdHome = "\u0627\u0644\u0631\u0626\u064a\u0633\u064a\u0629"
                when {
                    spoken.contains(cmdBack) -> onBackPressedDispatcher.onBackPressed()
                    spoken.contains(cmdHome) -> startActivity(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                    )
                    else -> {
                        tvState.text = "State: Speaking"
                        tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "rd_utt")
                    }
                }
            }
            tvState.text = "State: Idle"
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvState = findViewById(R.id.tvState)
        tvLog = findViewById(R.id.tvLog)
        etApiKey = findViewById(R.id.etApiKey)

        val prefs = getSharedPreferences("remotedrive_prefs", MODE_PRIVATE)
        etApiKey.setText(prefs.getString("gemini_api_key", "") ?: "")

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.forLanguageTag("ar-JO")
            }
        }

        findViewById<Button>(R.id.btnSaveKey).setOnClickListener {
            prefs.edit().putString("gemini_api_key", etApiKey.text.toString().trim()).apply()
            tvLog.text = "Key saved."
        }

        findViewById<Button>(R.id.btnTalk).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED
            ) {
                startListening()
            } else {
                audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        findViewById<Button>(R.id.btnStopTts).setOnClickListener {
            tts?.stop()
            tvState.text = "State: Idle"
        }

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        }

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        tvState.text = "State: Idle"
    }

    private fun startListening() {
        tts?.stop()
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            tvLog.text = "SpeechRecognizer unavailable."
            tvState.text = "State: Idle"
            return
        }
        tvState.text = "State: Listening"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-JO")
        }
        speechLauncher.launch(intent)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
