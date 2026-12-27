package com.remotedrive.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#09090B"))
            setPadding(48, 48, 48, 48)
        }

        val title = TextView(this).apply {
            text = "RemoteDrive"
            textSize = 26f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 24)
        }

        val btnOverlay = Button(this).apply {
            text = "1. تفعيل الكبسولة العائمة (Overlay)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }

        val btnAccess = Button(this).apply {
            text = "2. تفعيل التحكم بالشاشة (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. تشغيل RemoteDrive فوق التطبيقات"
            setOnClickListener {
                if (Settings.canDrawOverlays(this@MainActivity)) {
                    startService(Intent(this@MainActivity, FloatingOverlayService::class.java))
                } else {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                }
            }
        }

        val btnStop = Button(this).apply {
            text = "إيقاف الكبسولة"
            setOnClickListener {
                stopService(Intent(this@MainActivity, FloatingOverlayService::class.java))
            }
        }

        root.addView(title)
        root.addView(btnOverlay)
        root.addView(btnAccess)
        root.addView(btnStart)
        root.addView(btnStop)
        setContentView(root)
    }
}
