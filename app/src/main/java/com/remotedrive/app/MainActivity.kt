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
        if (savedKey.isNotBlank()) {
            CloudAiClient.apiKey = savedKey
        }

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
            setPadding(0, 0, 0, 16)
        }

        stateView = TextView(this).apply {
            text = "State: Idle"
            textSize = 15f
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 0, 0, 16)
        }

        val keyInput = EditText(this).apply {
            hint = "Gemini API Key"
            setText(CloudAiClient.apiKey)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val saveBtn = Button(this).apply {
            text = "Save API Key"
            setOnClickListener {
                val k = keyInput.text.toString().trim()
                prefs.edit().putString("gemini_api_key", k).apply()
                CloudAiClient.apiKey = k
                appendLog("Key saved.")
            }
        }

        val talkBtn = Button(this).apply {
            text = "Talk (Voice)"
            setOnClickListener {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
                } else {
                    voiceManager.startListening("ar-JO")
                }
            }
        }

        val stopTtsBtn = Button(this).apply {
            text = "Stop TTS (Barge-in)"
            setOnClickListener {
                voiceManager.stopSpeaking()
                stateView.text = "State: Idle"
            }
        }

        val startOverlayBtn = Button(this).apply {
            text = "3. تشغيل RemoteDrive فوق التطبيقات"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(Intent(this@MainActivity, FloatingOverlayService::class.java))
                } else {
                    startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    )
                }
            }
        }

        val stopOverlayBtn = Button(this).apply {
            text = "إيقاف الكبسولة"
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingOverlayService::class.java))
            }
        }

        val a11yBtn = Button(this).apply {
            text = "2. تفعيل التحكم بالشاشة (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        logView = TextView(this).apply {
            text = "Ready.\n"
            setTextColor(Color.parseColor("#E4E4E7"))
            textSize = 14f
            setPadding(0, 16, 0, 0)
        }

        root.addView(title)
        root.addView(stateView)
        root.addView(keyInput)
        root.addView(saveBtn)
        root.addView(talkBtn)
        root.addView(stopTtsBtn)
        root.addView(startOverlayBtn)
        root.addView(stopOverlayBtn)
        root.addView(a11yBtn)
        root.addView(ScrollView(this).apply { addView(logView) })
        setContentView(root)

        voiceManager = VoiceManager(
            context = this,
            onState = { st -> runOnUiThread { stateView.text = "State: $st" } },
            onTranscript = { spoken ->
                runOnUiThread { appendLog("You: $spoken") }
                when (val d = AgentRouter.route(this, spoken)) {
                    is RouteDecision.LocalReply -> runOnUiThread {
                        appendLog("Local: ${d.text}")
                        voiceManager.speak(d.text)
                    }
                    is RouteDecision.NeedCloud -> CloudAiClient.askGemini(
                        prompt = spoken,
                        onResult = { reply ->
                            runOnUiThread {
                                appendLog("Gemini: $reply")
                                voiceManager.speak(reply)
                            }
                        },
                        onError = { err ->
                            runOnUiThread { appendLog("Err: $err") }
                        }
                    )
                }
            },
            onError = { err -> runOnUiThread { appendLog("VoiceErr: $err") } }
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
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
