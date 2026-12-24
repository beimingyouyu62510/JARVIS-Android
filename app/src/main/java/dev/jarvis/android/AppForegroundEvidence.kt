package dev.jarvis.android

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
