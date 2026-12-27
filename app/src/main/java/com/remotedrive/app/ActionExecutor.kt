package com.remotedrive.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object ActionExecutor {
    @Volatile var service: AccessibilityService? = null

    fun openAppByKeyword(context: Context, raw: String): String? {
        val q = raw.lowercase()
        val pkg = when {
            "camera" in q || "كاميرا" in q -> "com.sec.android.app.camera"
            "youtube" in q || "يوتيوب" in q -> "com.google.android.youtube"
            "whatsapp" in q || "واتساب" in q -> "com.whatsapp"
            "maps" in q || "خرائط" in q -> "com.google.android.apps.maps"
            "settings" in q || "اعدادات" in q -> Settings.ACTION_SETTINGS
            else -> null
        } ?: return null

        return try {
            if (pkg == Settings.ACTION_SETTINGS) {
                context.startActivity(Intent(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } else {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            "Opened."
        } catch (e: Exception) {
            "Failed: ${e.message}"
        }
    }

    fun globalAction(action: Int, label: String): String {
        val svc = service ?: return "Accessibility off."
        return if (svc.performGlobalAction(action)) label else "Action failed."
    }
}
