package dev.jarvis.android

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock

internal sealed class AppForegroundObservation {
    data class Observed(val timestampMillis: Long) : AppForegroundObservation()
    data class Unavailable(val reason: Reason) : AppForegroundObservation()

    enum class Reason {
        ACCESS_NOT_GRANTED,
        SERVICE_UNAVAILABLE,
        EVENTS_UNAVAILABLE,
        TIMEOUT,
        UNSUPPORTED_API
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
    private val queryEvents: (String, Long, Long) -> UsageEvents? = { expectedPackage, begin, end ->
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        if (manager == null || Build.VERSION.SDK_INT < 35) {
            null
        } else {
            val query = android.app.usage.UsageEventsQuery.Builder(begin, end)
                .setPackageNames(expectedPackage)
                .setEventTypes(UsageEvents.Event.ACTIVITY_RESUMED)
                .build()
            manager.queryEvents(query)
        }
    },
    private val accessGranted: () -> Boolean = { hasUsageAccess(context) }
) {
    fun awaitForeground(
        expectedPackage: String,
        dispatchStartedAtMillis: Long,
        timeoutMillis: Long = 4_000L,
        pollIntervalMillis: Long = 300L
    ): AppForegroundObservation {
        if (Build.VERSION.SDK_INT < 35) {
            return AppForegroundObservation.Unavailable(AppForegroundObservation.Reason.UNSUPPORTED_API)
        }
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
                queryEvents(expectedPackage, dispatchStartedAtMillis, end)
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
                    if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED &&
                        event.packageName == expectedPackage
                    ) {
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
        fun isSupported(): Boolean = Build.VERSION.SDK_INT >= 35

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
