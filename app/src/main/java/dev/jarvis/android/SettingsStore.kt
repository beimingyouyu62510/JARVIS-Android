package dev.jarvis.android

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import java.util.Locale

/**
 * Persistent user preferences. Defaults intentionally match the agreed JARVIS profile.
 * Memory mode is a policy preference only until the memory engine is implemented.
 */
object SettingsStore {
    private const val FILE = "jarvis_settings"
    private lateinit var prefs: SharedPreferences

    fun initialize(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    }

    private fun ready(): Boolean = ::prefs.isInitialized

    var language: String
        get() = if (ready()) prefs.getString("language", "system") ?: "system" else "system"
        set(value) { if (ready()) prefs.edit().putString("language", value).apply() }

    var theme: String
        get() = if (ready()) prefs.getString("theme", "dark") ?: "dark" else "dark"
        set(value) { if (ready()) prefs.edit().putString("theme", value).apply() }

    var accent: String
        get() = if (ready()) prefs.getString("accent", "cyan") ?: "cyan" else "cyan"
        set(value) { if (ready()) prefs.edit().putString("accent", value).apply() }

    var fontScale: Int
        get() = if (ready()) prefs.getInt("font_scale", 115).coerceIn(90, 140) else 115
        set(value) { if (ready()) prefs.edit().putInt("font_scale", value.coerceIn(90, 140)).apply() }

    var confirmRootActions: Boolean
        get() = !ready() || prefs.getBoolean("confirm_root_actions", true)
        set(value) { if (ready()) prefs.edit().putBoolean("confirm_root_actions", value).apply() }

    var memoryMode: String
        get() = if (ready()) prefs.getString("memory_mode", "local_first") ?: "local_first" else "local_first"
        set(value) { if (ready()) prefs.edit().putString("memory_mode", value).apply() }

    var appForegroundVerificationEnabled: Boolean
        get() = ready() && prefs.getBoolean("app_foreground_verification_enabled", false)
        set(value) { if (ready()) prefs.edit().putBoolean("app_foreground_verification_enabled", value).apply() }

    /**
     * Durable handoff marker: persist before leaving the app for system settings so
     * process death cannot silently lose the pending permission handoff.
     */
    var appForegroundVerificationSetupPending: Boolean
        get() = ready() && prefs.getBoolean("app_foreground_verification_setup_pending", false)
        set(value) { if (ready()) prefs.edit().putBoolean("app_foreground_verification_setup_pending", value).commit() }

    /**
     * Durable interruption marker only; the pending command and app target are never stored.
     * Commit synchronously so Activity/process recreation can report the abandoned prompt.
     */
    var appForegroundVerificationPromptPending: Boolean
        get() = ready() && prefs.getBoolean("app_foreground_verification_prompt_pending", false)
        set(value) { if (ready()) prefs.edit().putBoolean("app_foreground_verification_prompt_pending", value).commit() }

    /** Durable interruption marker for an app-launch request waiting across system settings. */
    var appForegroundVerificationLaunchPending: Boolean
        get() = ready() && prefs.getBoolean("app_foreground_verification_launch_pending", false)
        set(value) { if (ready()) prefs.edit().putBoolean("app_foreground_verification_launch_pending", value).commit() }

    /** True after the user has made an explicit first-use choice about foreground verification. */
    var appForegroundVerificationConsentChoiceRecorded: Boolean
        get() = ready() && prefs.getBoolean("app_foreground_verification_consent_choice_recorded", false)
        set(value) { if (ready()) prefs.edit().putBoolean("app_foreground_verification_consent_choice_recorded", value).apply() }

    var logLevel: String
        get() = if (ready()) prefs.getString("log_level", "ALL") ?: "ALL" else "ALL"
        set(value) { if (ready()) prefs.edit().putString("log_level", value).apply() }

    fun isChinese(): Boolean {
        if (language == "zh") return true
        if (language == "en") return false
        val systemLocale = if (android.os.Build.VERSION.SDK_INT >= 24) {
            android.os.LocaleList.getDefault().get(0)
        } else {
            Locale.getDefault()
        }
        return systemLocale?.language == "zh"
    }

    fun text(chinese: String, english: String): String =
        if (isChinese()) chinese else english
}
