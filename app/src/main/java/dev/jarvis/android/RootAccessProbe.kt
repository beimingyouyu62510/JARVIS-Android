package dev.jarvis.android

import android.os.SystemClock

/**
 * Root availability evidence produced by a real `su` preflight.
 * This is not a durable permission grant: KernelSU remains authoritative at execution time.
 */
enum class RootProbeStatus {
    AVAILABLE,
    NOT_ROOT,
    UNAVAILABLE,
    TIMED_OUT,
    INTERRUPTED,
    CANCELLED
}

internal data class RootAccessProbeResult(
    val status: RootProbeStatus,
    val checkedAtMillis: Long,
    val detail: String
)

/**
 * Implementations may trigger the KernelSU authorization prompt. Call only from a worker thread,
 * never from the Android main/UI thread.
 */
internal interface RootAccessProbe {
    fun probe(
        timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
        isCancellationRequested: () -> Boolean = { false }
    ): RootAccessProbeResult

    companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 3_000L
    }
}

/** Uses the same isolated process boundary as the fixed diagnostic executor. */
internal class SuRootAccessProbe(
    private val nowMillis: () -> Long = SystemClock::elapsedRealtime
) : RootAccessProbe {
    override fun probe(
        timeoutMillis: Long,
        isCancellationRequested: () -> Boolean
    ): RootAccessProbeResult {
        require(timeoutMillis > 0L)
        val result = RootCommandExecutor.executeRootPreflight(timeoutMillis, isCancellationRequested)
        return RootAccessProbeClassifier.classify(result, nowMillis())
    }
}

/** Pure classification, kept separate so every outcome can be unit-tested without starting su. */
internal object RootAccessProbeClassifier {
    fun classify(result: RootCommandResult, checkedAtMillis: Long): RootAccessProbeResult =
        when (result) {
            is RootCommandResult.Completed -> {
                val uid = result.output.trim()
                when {
                    result.outputTruncated ->
                        RootAccessProbeResult(RootProbeStatus.UNAVAILABLE, checkedAtMillis, "su preflight output truncated")
                    result.exitCode == 0 && uid == "0" ->
                        RootAccessProbeResult(RootProbeStatus.AVAILABLE, checkedAtMillis, "uid=0")
                    result.exitCode == 0 ->
                        RootAccessProbeResult(RootProbeStatus.NOT_ROOT, checkedAtMillis, "uid=$uid")
                    else ->
                        RootAccessProbeResult(RootProbeStatus.UNAVAILABLE, checkedAtMillis, "su exit=${result.exitCode}")
                }
            }
            is RootCommandResult.TimedOut ->
                RootAccessProbeResult(RootProbeStatus.TIMED_OUT, checkedAtMillis, "su preflight timed out")
            is RootCommandResult.Interrupted ->
                RootAccessProbeResult(RootProbeStatus.INTERRUPTED, checkedAtMillis, "su preflight interrupted")
            is RootCommandResult.Cancelled ->
                RootAccessProbeResult(RootProbeStatus.CANCELLED, checkedAtMillis, "su preflight cancelled")
            is RootCommandResult.Failed ->
                RootAccessProbeResult(
                    RootProbeStatus.UNAVAILABLE,
                    checkedAtMillis,
                    "su unavailable: ${result.exceptionType}"
                )
        }
}
