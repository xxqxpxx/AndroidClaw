package com.androidclaw.app.analytics

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.analytics.FirebaseAnalytics

/** Firebase Analytics boundary. Parameters are deliberately allow-listed enums/statuses only. */
class FirebaseAnalyticsTracker(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val analytics: FirebaseAnalytics? = try {
        FirebaseAnalytics.getInstance(context)
    } catch (_: Exception) {
        null
    }

    fun appOpened() = log("app_opened")
    fun pageViewed(screen: String) = log("page_viewed", "screen" to screen)
    fun onboardingStepViewed(step: Int) = log("onboarding_step_viewed", "step" to step.toString())
    fun onboardingCompleted() = log("onboarding_completed")
    fun modelSelected(provider: String) = log("model_selected", "provider" to provider.analyticsProvider())
    fun featureUsed(feature: String) = log("feature_used", "feature" to feature)

    fun permissionChanged(permissionType: String, granted: Boolean) {
        log(if (granted) "permission_granted" else "permission_denied", "permission_type" to permissionType)
    }

    fun trackSpecialPermissionStates(context: Context) {
        val states = mapOf(
            "accessibility" to isAccessibilityEnabled(context),
            "overlay" to Settings.canDrawOverlays(context),
            "notification_listener" to NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        )
        states.forEach { (type, granted) ->
            val key = "permission_state_$type"
            val previous = if (preferences.contains(key)) preferences.getBoolean(key, false) else null
            if (previous == null || previous != granted) permissionChanged(type, granted)
            preferences.edit().putBoolean(key, granted).apply()
        }
    }

    fun coreActionStarted() = log("core_action_started", "action_id" to ACTION_ASSISTANT_COMMAND)
    fun coreActionCompleted() = log("core_action_completed", "action_id" to ACTION_ASSISTANT_COMMAND)
    fun coreActionFailed(errorCode: String) = log("core_action_failed", "action_id" to ACTION_ASSISTANT_COMMAND, "error_code" to errorCode)
    fun errorShown(errorCode: String) = log("error_shown", "screen" to "chat", "error_code" to errorCode)
    fun apiError(endpoint: String, status: String) = log("api_error", "endpoint" to endpoint, "status" to status)

    /** Reserved for a future authenticated flow; callers must pass an internal user ID, never email. */
    fun identify(userId: String) {
        if (userId.isNotBlank()) analytics?.setUserId(userId)
    }

    fun reset() = analytics?.resetAnalyticsData()

    private fun log(name: String, vararg parameters: Pair<String, Any>) {
        val bundle = Bundle()
        parameters.forEach { (key, value) -> bundle.putString(key, value.toString()) }
        analytics?.logEvent(name, bundle)
    }

    private fun isAccessibilityEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { it.startsWith(context.packageName + "/") }
    }

    private fun String.analyticsProvider(): String = if (this == "on_device") "on_device" else "cloud"

    companion object {
        private const val PREFERENCES = "analytics_state"
        private const val ACTION_ASSISTANT_COMMAND = "assistant_command"
    }
}
