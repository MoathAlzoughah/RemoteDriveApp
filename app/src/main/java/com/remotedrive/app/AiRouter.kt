package com.remotedrive.app

import android.accessibilityservice.AccessibilityService

enum class AiProvider {
    LOCAL_INSTANT,
    GEMINI,
    GROQ,
    OPENROUTER,
    GITHUB_MODELS
}

object AiRouter {
    fun tryInstantCommand(text: String, service: AccessibilityService): Boolean {
        val cmd = text.trim().lowercase()
        return when {
            cmd.contains("ارجع") || cmd == "back" ->
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            cmd.contains("الرئيسية") || cmd.contains("هوم") || cmd == "home" ->
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            cmd.contains("التطبيقات") || cmd == "recents" ->
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            cmd.contains("اشعارات") || cmd.contains("إشعارات") || cmd == "notifications" ->
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            cmd.contains("قفل") || cmd == "lock" ->
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            else -> false
        }
    }
}
