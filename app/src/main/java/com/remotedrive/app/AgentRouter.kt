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

        if (low.contains("اسكت") || low.contains("وقف") || low.contains("stop")) {
            return RouteDecision.LocalReply("تمام، سكت.")
        }
        if (low.contains("ارجع") || low.contains("back")) {
            return RouteDecision.LocalReply(ActionExecutor.globalAction(AccessibilityService.GLOBAL_ACTION_BACK, "رجعت للخلف."))
        }
        if (low.contains("الرئيسية") || low.contains("home")) {
            return RouteDecision.LocalReply(ActionExecutor.globalAction(AccessibilityService.GLOBAL_ACTION_HOME, "رجعت للشاشة الرئيسية."))
        }
        if (low.contains("افتح") || low.contains("open")) {
            ActionExecutor.openAppByKeyword(context, t)?.let { return RouteDecision.LocalReply(it) }
        }
        return RouteDecision.NeedCloud
    }
}
