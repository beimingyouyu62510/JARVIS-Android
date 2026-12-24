package dev.jarvis.android

import android.app.Activity
import android.content.Intent
import android.provider.Settings

/** Results describe dispatch only; they do not claim that the destination task completed. */
internal sealed class AndroidCapabilityResult {
    object SettingsDispatched : AndroidCapabilityResult()
    data class AppLaunchDispatched(val label: String, val packageName: String, val dispatchStartedAtMillis: Long, val foregroundObservedAtMillis: Long? = null) : AndroidCapabilityResult()
    data class AppNotFound(val requestedLabel: String) : AndroidCapabilityResult()
    object AmbiguousAppName : AndroidCapabilityResult()
    object MissingLaunchIntent : AndroidCapabilityResult()
    data class Failed(val message: String, val exceptionType: String) : AndroidCapabilityResult()
}

/** Android framework adapter. UI presentation and conversation state stay in MainActivity. */
internal class AndroidCapabilityAdapter(
    private val activity: Activity,
    private val dispatchIntent: (Intent) -> Unit = { intent -> activity.startActivity(intent) }
) {
    fun openSettings(): AndroidCapabilityResult = try {
        dispatchIntent(Intent(Settings.ACTION_SETTINGS))
        AndroidCapabilityResult.SettingsDispatched
    } catch (e: Exception) {
        AndroidCapabilityResult.Failed(
            message = e.message ?: e.javaClass.simpleName,
            exceptionType = e.javaClass.simpleName
        )
    }

    fun launchInstalledApp(requestedLabel: String): AndroidCapabilityResult = try {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = activity.packageManager.queryIntentActivities(query, 0).mapNotNull { item ->
            val label = item.loadLabel(activity.packageManager)?.toString()?.trim().orEmpty()
            if (label.equals(requestedLabel, ignoreCase = true)) {
                label to item.activityInfo.packageName
            } else {
                null
            }
        }.distinctBy { it.second }

        when (matches.size) {
            0 -> AndroidCapabilityResult.AppNotFound(requestedLabel)
            1 -> {
                val (label, packageName) = matches.single()
                val launchIntent = activity.packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent == null) {
                    AndroidCapabilityResult.MissingLaunchIntent
                } else {
                    val dispatchStartedAtMillis = System.currentTimeMillis()
                    dispatchIntent(launchIntent)
                    AndroidCapabilityResult.AppLaunchDispatched(label, packageName, dispatchStartedAtMillis)
                }
            }
            else -> AndroidCapabilityResult.AmbiguousAppName
        }
    } catch (e: Exception) {
        AndroidCapabilityResult.Failed(
            message = e.message ?: e.javaClass.simpleName,
            exceptionType = e.javaClass.simpleName
        )
    }
}
