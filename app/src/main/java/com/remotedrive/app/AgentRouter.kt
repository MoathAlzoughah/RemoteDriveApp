package com.remotedrive.app

import android.accessibilityservice.AccessibilityService
import android.content.Context

sealed class RouteDecision {
    data class LocalReply(val text: String) : RouteDecision()
    data object NeedCloud : RouteDecision()
}

object AgentRouter {
    fun route(context: Context, transcript: String): RouteDecision {
        val t = transcript.trim()
        val low = t.lowercase()
        if (low.contains("stop") || low.contains("اسكت") || low.contains("وقف")) {
            return RouteDecision.LocalReply("Stopped.")
        }
        if (low.contains("back") || low.contains("ارجع")) {
            return RouteDecision.LocalReply(ActionExecutor.globalAction(AccessibilityService.GLOBAL_ACTION_BACK, "Back."))
        }
        if (low.contains("home") || low.contains("الرئيسية")) {
            return RouteDecision.LocalReply(ActionExecutor.globalAction(AccessibilityService.GLOBAL_ACTION_HOME, "Home."))
        }
        if (low.contains("open") || low.contains("افتح")) {
            ActionExecutor.openAppByKeyword(context, t)?.let { return RouteDecision.LocalReply(it) }
        }
        return RouteDecision.NeedCloud
    }
}
