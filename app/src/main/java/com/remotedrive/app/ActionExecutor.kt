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
            "كاميرا" in q || "camera" in q -> "com.sec.android.app.camera"
            "يوتيوب" in q || "youtube" in q -> "com.google.android.youtube"
            "واتساب" in q || "whatsapp" in q -> "com.whatsapp"
            "خرائط" in q || "maps" in q -> "com.google.android.apps.maps"
            "إعدادات" in q || "settings" in q -> Settings.ACTION_SETTINGS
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
            "تم فتح التطبيق."
        } catch (e: Exception) {
            "تعذر الفتح: ${e.message}"
        }
    }

    fun globalAction(action: Int, label: String): String {
        val svc = service ?: return "خدمة الوصول غير مفعّلة."
        return if (svc.performGlobalAction(action)) label else "تعذر تنفيذ الأمر."
    }
}
