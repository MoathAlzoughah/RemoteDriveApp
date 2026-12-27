package com.remotedrive.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var tvState: TextView
    private lateinit var tvLog: TextView
    private lateinit var etApiKey: EditText
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvState = findViewById(R.id.tvState)
        tvLog = findViewById(R.id.tvLog)
        etApiKey = findViewById(R.id.etApiKey)

        val prefs = getSharedPreferences("remotedrive_prefs", MODE_PRIVATE)
        etApiKey.setText(prefs.getString("gemini_api_key", "") ?: "")
        tts = TextToSpeech(this) { if (it == TextToSpeech.SUCCESS) tts?.language = Locale("ar") }

        findViewById<Button>(R.id.btnSaveKey).setOnClickListener {
            prefs.edit().putString("gemini_api_key", etApiKey.text.toString().trim()).apply()
            tvLog.text = "Key saved."
        }
        findViewById<Button>(R.id.btnTalk).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
                return@setOnClickListener
            }
            if (SpeechRecognizer.isRecognitionAvailable(this)) {
                tvState.text = "State: Listening"
                val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-JO")
                startActivityForResult(i, 202)
            }
        }
        findViewById<Button>(R.id.btnStopTts).setOnClickListener {
            tts?.stop()
            tvState.text = "State: Idle"
        }
        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        tvState.text = "State: Idle"
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 202 && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            tvLog.text = "Heard: $spoken"
            when {
                spoken.contains("ارجع") -> onBackPressedDispatcher.onBackPressed()
                spoken.contains("الرئيسية") -> startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
                else -> {
                    tvState.text = "State: Speaking"
                    tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "rd")
                }
            }
        }
        tvState.text = "State: Idle"
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
