package com.remotedrive.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var voiceManager: VoiceManager
    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
            setBackgroundColor(0xFF0F172A.toInt())
        }

        val title = TextView(this).apply {
            text = "RemoteDrive Voice"
            textSize = 24f
            setTextColor(0xFFF8FAFC.toInt())
        }
        root.addView(title)

        val keyInput = EditText(this).apply {
            hint = "Gemini API Key (ينحفظ محلياً)"
            setText(CloudAiClient.loadApiKey(this@MainActivity))
            setTextColor(0xFFE2E8F0.toInt())
            setHintTextColor(0xFF94A3B8.toInt())
        }
        root.addView(keyInput)

        val saveBtn = Button(this).apply {
            text = "حفظ المفتاح"
            setOnClickListener {
                CloudAiClient.saveApiKey(this@MainActivity, keyInput.text.toString())
                appendLog("تم حفظ المفتاح محلياً.")
            }
        }
        root.addView(saveBtn)

        val talkBtn = Button(this).apply {
            text = "احكي مع Gemini (صوت)"
            setOnClickListener {
                ensureMicPermission {
                    appendLog("جاري الاستماع...")
                    voiceManager.startListening("ar-JO")
                }
            }
        }
        root.addView(talkBtn)

        val overlayBtn = Button(this).apply {
            text = "تفعيل صلاحية الكبسولة العائمة"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(i)
                } else {
                    appendLog("صلاحية الكبسولة مفعّلة.")
                }
            }
        }
        root.addView(overlayBtn)

        logView = TextView(this).apply {
            text = "جاهز للمحادثة الصوتية.\n"
            setTextColor(0xFFCBD5E1.toInt())
            textSize = 15f
        }
        val scroll = ScrollView(this).apply { addView(logView) }
        root.addView(scroll)

        setContentView(root)

        voiceManager = VoiceManager(
            context = this,
            onTranscript = { spoken ->
                appendLog("أنت: $spoken")
                CloudAiClient.askGeminiWithContext(this, spoken) { reply ->
                    runOnUiThread {
                        appendLog("Gemini: $reply")
                        voiceManager.speak(reply)
                    }
                }
            },
            onError = { err -> runOnUiThread { appendLog("تنبيه: $err") } }
        )
    }

    private fun ensureMicPermission(onGranted: () -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            onGranted()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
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
