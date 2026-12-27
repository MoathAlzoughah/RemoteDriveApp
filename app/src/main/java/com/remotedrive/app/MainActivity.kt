package com.remotedrive.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var voiceManager: VoiceManager
    private lateinit var stateView: TextView
    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("remotedrive_prefs", Context.MODE_PRIVATE)
        val savedKey = prefs.getString("gemini_api_key", "").orEmpty()
        if (savedKey.isNotBlank()) CloudAiClient.apiKey = savedKey

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.TOP
            setBackgroundColor(Color.parseColor("#09090B"))
            setPadding(36, 48, 36, 36)
        }

        val title = TextView(this).apply {
            text = "RemoteDrive Voice"
            textSize = 24f
            setTextColor(Color.WHITE)
        }
        root.addView(title)

        stateView = TextView(this).apply {
            text = "State: Idle"
            textSize = 14f
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 8, 0, 16)
        }
        root.addView(stateView)

        val keyInput = EditText(this).apply {
            hint = "Gemini API Key"
            setText(CloudAiClient.apiKey)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        root.addView(keyInput)

        val saveBtn = Button(this).apply {
            text = "Save API Key"
            setOnClickListener {
                val k = keyInput.text.toString().trim()
                prefs.edit().putString("gemini_api_key", k).apply()
                CloudAiClient.apiKey = k
                appendLog("Key saved.")
            }
        }
        root.addView(saveBtn)

        val talkBtn = Button(this).apply {
            text = "Talk (STT -> Gemini -> TTS)"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
                } else {
                    voiceManager.startListening("ar-JO")
                }
            }
        }
        root.addView(talkBtn)

        val stopBtn = Button(this).apply {
            text = "Stop TTS (Barge-in)"
            setOnClickListener { voiceManager.stopSpeaking() }
        }
        root.addView(stopBtn)

        val overlayBtn = Button(this).apply {
            text = "Overlay Permission"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        root.addView(overlayBtn)

        val a11yBtn = Button(this).apply {
            text = "Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        root.addView(a11yBtn)

        logView = TextView(this).apply {
            text = "Ready.\n"
            setTextColor(Color.parseColor("#E4E4E7"))
            textSize = 14f
            setPadding(0, 16, 0, 0)
        }
        root.addView(ScrollView(this).apply { addView(logView) })
        setContentView(root)

        voiceManager = VoiceManager(
            context = this,
            onState = { st -> runOnUiThread { stateView.text = "State: $st" } },
            onTranscript = { spoken ->
                appendLog("You: $spoken")
                when (val d = AgentRouter.route(this, spoken)) {
                    is RouteDecision.LocalReply -> {
                        appendLog("Local: ${d.text}")
                        voiceManager.speak(d.text)
                    }
                    is RouteDecision.NeedCloud -> {
                        CloudAiClient.askGemini(spoken) { reply ->
                            runOnUiThread {
                                appendLog("Gemini: $reply")
                                voiceManager.speak(reply)
                            }
                        }
                    }
                }
            },
            onError = { err -> runOnUiThread { appendLog("Err: $err") } }
        )
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            voiceManager.startListening("ar-JO")
        }
    }

    private fun appendLog(line: String) {
        logView.append("$line\n")
    }

    override fun onDestroy() {
        voiceManager.release()
        super.onDestroy()
    }
}
