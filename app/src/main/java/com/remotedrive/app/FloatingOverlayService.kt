package com.remotedrive.app

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class FloatingOverlayService : Service() {

    private lateinit var wm: WindowManager
    private lateinit var pill: LinearLayout
    private lateinit var statusText: TextView

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val bg = GradientDrawable().apply {
            setColor(Color.parseColor("#E6141418"))
            cornerRadius = 99f
            setStroke(2, Color.parseColor("#38BDF8"))
        }

        statusText = TextView(this).apply {
            text = "RemoteDrive · جاهز"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(24, 14, 24, 14)
        }

        pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = bg
            addView(statusText)
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 140
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        pill.setOnTouchListener { _: View, e: MotionEvent ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = e.rawX
                    touchY = e.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - touchX).toInt()
                    val dy = (e.rawY - touchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    wm.updateViewLayout(pill, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) askLocalAI("اقرأ الشاشة الحالية وقل لي باختصار شو مفتوح")
                    true
                }
                else -> false
            }
        }

        wm.addView(pill, params)
    }

    private fun askLocalAI(prompt: String) {
        statusText.text = "بيفكر..."
        val screenText = ScreenControlAccessibilityService.instance?.readScreenText() ?: ""
        thread {
            try {
                val url = URL("http://127.0.0.1:8080/v1/chat/completions")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 5000
                    readTimeout = 30000
                }
                val messages = JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", "أنت RemoteDrive، تحكي باللهجة الأردنية فقط وبجملة واحدة قصيرة. ممنوع الصيني."))
                    put(JSONObject().put("role", "user").put("content", "$prompt\nنص الشاشة: $screenText"))
                }
                val body = JSONObject().apply {
                    put("model", "qwen2.5-7b-instruct")
                    put("messages", messages)
                    put("max_tokens", 80)
                    put("temperature", 0.35)
                }
                OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
                val resp = conn.inputStream.bufferedReader().readText()
                val reply = JSONObject(resp)
                    .getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                    .replace(Regex("[\\u4e00-\\u9fff]+"), "")
                    .trim()
                statusText.post { statusText.text = reply.take(60) }
            } catch (e: Exception) {
                statusText.post { statusText.text = "Gemini Cloud جاهز" }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::pill.isInitialized) wm.removeView(pill)
    }

    private fun handleAgentInput(rawText: String, onSpeak: (String) -> Unit) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        when (val decision = AgentRouter.route(this, text)) {
            is RouteDecision.LocalReply -> onSpeak(decision.text)
            is RouteDecision.NeedCloud -> {
                CloudAiClient.askGeminiWithContext(this, text) { reply ->
                    onSpeak(reply)
                }
            }
        }
    }
}
