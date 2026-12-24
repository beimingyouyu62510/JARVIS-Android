package dev.jarvis.android

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock

internal data class AppForegroundEvent(
    val packageName: String,
    val timestampMillis: Long,
    val isForeground: Boolean
)

internal object AppForegroundEvidenceMatcher {
    fun matchingTimestamp(
        events: Iterable<AppForegroundEvent>,
        expectedPackage: String,
        dispatchStartedAtMillis: Long
    ): Long? {
        if (expectedPackage.isBlank() || dispatchStartedAtMillis < 0L) return null
        return events.asSequence()
            .filter { it.isForeground && it.packageName == expectedPackage }
            .map { it.timestampMillis }
            .filter { it >= dispatchStartedAtMillis }
            .minOrNull()
    }
}

internal sealed class AppForegroundObservation {
    data class Observed(val timestampMillis: Long) : AppForegroundObservation()
    data class Unavailable(val reason: Reason) : AppForegroundObservation()

    enum class Reason {
        ACCESS_NOT_GRANTED,
        SERVICE_UNAVAILABLE,
        EVENTS_UNAVAILABLE,
        TIMEOUT
    }
}

/**
 * Reads only a bounded event window around one explicit app-launch attempt.
 * No event history is persisted, logged, uploaded, or retained after this call.
 */
internal class AppForegroundObserver(
    context: Context,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val sleep: (Long) -> Unit = SystemClock::sleep,
    private val queryEvents: (Long, Long) -> UsageEvents? = { begin, end ->
        (context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager)
            ?.queryEvents(begin, end)
    },
    private val accessGranted: () -> Boolean = { hasUsageAccess(context) }
) {
    fun awaitForeground(
        expectedPackage: String,
        dispatchStartedAtMillis: Long,
        timeoutMillis: Long = 4_000L,
        pollIntervalMillis: Long = 300L
    ): AppForegroundObservation {
        if (expectedPackage.isBlank() || dispatchStartedAtMillis < 0L ||
            timeoutMillis !in 1L..10_000L || pollIntervalMillis !in 50L..1_000L
        ) return AppForegroundObservation.Unavailable(AppForegroundObservation.Reason.EVENTS_UNAVAILABLE)

        val deadline = nowMillis() + timeoutMillis
        var sawUnavailableEvents = false
        while (nowMillis() <= deadline) {
            if (!accessGranted()) {
                return AppForegroundObservation.Unavailable(AppForegroundObservation.Reason.ACCESS_NOT_GRANTED)
            }
            val end = nowMillis().coerceAtLeast(dispatchStartedAtMillis + 1L)
            val usageEvents = try {
                queryEvents(dispatchStartedAtMillis, end)
            } catch (_: SecurityException) {
                return AppForegroundObservation.Unavailable(AppForegroundObservation.Reason.ACCESS_NOT_GRANTED)
            } catch (_: RuntimeException) {
                return AppForegroundObservation.Unavailable(AppForegroundObservation.Reason.SERVICE_UNAVAILABLE)
            }
            if (usageEvents == null) {
                sawUnavailableEvents = true
            } else {
                val matches = mutableListOf<AppForegroundEvent>()
                val event = UsageEvents.Event()
                while (usageEvents.hasNextEvent()) {
                    if (!usageEvents.getNextEvent(event)) break
                    val isForegroundEvent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                    } else {
                        @Suppress("DEPRECATION")
                        event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                    }
                    if (isForegroundEvent && event.packageName == expectedPackage) {
                        matches += AppForegroundEvent(event.packageName, event.timeStamp, true)
                    }
                }
                val matched = AppForegroundEvidenceMatcher.matchingTimestamp(
                    matches, expectedPackage, dispatchStartedAtMillis
                )
                if (matched != null) return AppForegroundObservation.Observed(matched)
            }
            if (nowMillis() >= deadline) break
            sleep(pollIntervalMillis)
        }
        return AppForegroundObservation.Unavailable(
            if (sawUnavailableEvents) AppForegroundObservation.Reason.EVENTS_UNAVAILABLE
            else AppForegroundObservation.Reason.TIMEOUT
        )
    }

    companion object {
        fun hasUsageAccess(context: Context): Boolean {
            return try {
                val appOps = context.applicationContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                    ?: return false
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                ) == AppOpsManager.MODE_ALLOWED
            } catch (_: RuntimeException) {
                false
            }
        }
    }
}
