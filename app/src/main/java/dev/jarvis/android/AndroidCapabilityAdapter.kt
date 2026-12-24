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
    object ResolvedTargetChanged : AndroidCapabilityResult()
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

    fun resolveInstalledApp(requestedLabel: String): InstalledAppResolution = try {
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = activity.packageManager.queryIntentActivities(query, 0).mapNotNull { item ->
            val label = item.loadLabel(activity.packageManager)?.toString()?.trim().orEmpty()
            if (label.equals(requestedLabel.trim(), ignoreCase = true)) {
                InstalledAppTarget(label, item.activityInfo.packageName)
            } else null
        }.distinctBy { it.packageName }

        when (matches.size) {
            0 -> InstalledAppResolution.NotFound
            1 -> {
                val target = matches.single()
                if (activity.packageManager.getLaunchIntentForPackage(target.packageName) == null)
                    InstalledAppResolution.MissingLaunchIntent
                else InstalledAppResolution.Resolved(target)
            }
            else -> InstalledAppResolution.Ambiguous
        }
    } catch (e: Exception) {
        InstalledAppResolution.Failed(e.message ?: e.javaClass.simpleName, e.javaClass.simpleName)
    }

    /** Re-resolves immediately before dispatch and refuses to substitute a different package. */
    fun launchResolvedApp(expected: InstalledAppTarget): AndroidCapabilityResult {
        return when (val current = resolveInstalledApp(expected.label)) {
            is InstalledAppResolution.Resolved -> {
                if (current.target.packageName != expected.packageName) {
                    AndroidCapabilityResult.ResolvedTargetChanged
                } else try {
                    val launchIntent = activity.packageManager.getLaunchIntentForPackage(expected.packageName)
                        ?: return AndroidCapabilityResult.MissingLaunchIntent
                    val startedAt = System.currentTimeMillis()
                    dispatchIntent(launchIntent)
                    AndroidCapabilityResult.AppLaunchDispatched(current.target.label, expected.packageName, startedAt)
                } catch (e: Exception) {
                    AndroidCapabilityResult.Failed(e.message ?: e.javaClass.simpleName, e.javaClass.simpleName)
                }
            }
            InstalledAppResolution.NotFound -> AndroidCapabilityResult.AppNotFound(expected.label)
            InstalledAppResolution.Ambiguous -> AndroidCapabilityResult.AmbiguousAppName
            InstalledAppResolution.MissingLaunchIntent -> AndroidCapabilityResult.MissingLaunchIntent
            is InstalledAppResolution.Failed -> AndroidCapabilityResult.Failed(current.message, current.exceptionType)
        }
    }

    fun launchInstalledApp(requestedLabel: String): AndroidCapabilityResult =
        when (val resolution = resolveInstalledApp(requestedLabel)) {
            is InstalledAppResolution.Resolved -> launchResolvedApp(resolution.target)
            InstalledAppResolution.NotFound -> AndroidCapabilityResult.AppNotFound(requestedLabel)
            InstalledAppResolution.Ambiguous -> AndroidCapabilityResult.AmbiguousAppName
            InstalledAppResolution.MissingLaunchIntent -> AndroidCapabilityResult.MissingLaunchIntent
            is InstalledAppResolution.Failed -> AndroidCapabilityResult.Failed(resolution.message, resolution.exceptionType)
        }
}

internal data class InstalledAppTarget(val label: String, val packageName: String)

internal sealed class InstalledAppResolution {
    data class Resolved(val target: InstalledAppTarget) : InstalledAppResolution()
    object NotFound : InstalledAppResolution()
    object Ambiguous : InstalledAppResolution()
    object MissingLaunchIntent : InstalledAppResolution()
    data class Failed(val message: String, val exceptionType: String) : InstalledAppResolution()
}
