package com.remotedrive.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object CloudAiClient {
    private const val PREFS = "remotedrive_prefs"
    private const val KEY_API = "gemini_api_key"

    fun saveApiKey(context: android.content.Context, key: String) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(KEY_API, key.trim()).apply()
        apiKey = key.trim()
    }

    fun loadApiKey(context: android.content.Context): String {
        val saved = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getString(KEY_API, "").orEmpty().trim()
        return if (saved.isNotEmpty()) saved else apiKey
    }

    fun askGeminiWithContext(context: android.content.Context, prompt: String, onResult: (String) -> Unit) {
        val prev = apiKey
        apiKey = loadApiKey(context)
        askGemini(prompt) { res ->
            apiKey = prev
            onResult(res)
        }
    }
    var apiKey: String = "AIzaSyBv8DdMBfL4mxS2EoypElBd0doDyBLSYns"

    fun askGemini(prompt: String, onResult: (String) -> Unit) {
        Thread {
            val result = try {
                val endpoint =
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
                val url = URL(endpoint)
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.doOutput = true

                val body = JSONObject().put(
                    "contents", JSONArray().put(
                        JSONObject().put(
                            "parts", JSONArray().put(
                                JSONObject().put("text", prompt)
                            )
                        )
                    )
                )

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body.toString())
                    writer.flush()
                }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use {
                    it.readText()
                }

                if (code !in 200..299) {
                    "خطأ API ($code)"
                } else {
                    val json = JSONObject(responseText)
                    json.getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")
                        .trim()
                }
            } catch (e: Exception) {
                "فشل الاتصال: ${e.message}"
            }
            onResult(result)
        }.start()
    }
}
