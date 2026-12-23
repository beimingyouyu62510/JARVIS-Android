package dev.jarvis.android

/**
 * Root availability evidence produced by a real `su` preflight.
 * This is not a durable permission grant: KernelSU remains authoritative at execution time.
 */
enum class RootProbeStatus {
    AVAILABLE,
    NOT_ROOT,
    UNAVAILABLE,
    TIMED_OUT,
    INTERRUPTED
}

data class RootAccessProbeResult(
    val status: RootProbeStatus,
    val checkedAtMillis: Long,
    val detail: String
)

/**
 * Implementations may trigger the KernelSU authorization prompt. Call only from a worker thread,
 * never from the Android main/UI thread.
 */
internal interface RootAccessProbe {
    fun probe(timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS): RootAccessProbeResult

    companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 3_000L
    }
}

/** Uses the same isolated process boundary as the fixed diagnostic executor. */
internal class SuRootAccessProbe(
    private val nowMillis: () -> Long = System::currentTimeMillis
) : RootAccessProbe {
    override fun probe(timeoutMillis: Long): RootAccessProbeResult {
        require(timeoutMillis > 0L)
        val result = RootCommandExecutor.execute(
            script = "id -u",
            timeoutMillis = timeoutMillis,
            maxOutputChars = 128
        )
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
            is RootCommandResult.Failed ->
                RootAccessProbeResult(
                    RootProbeStatus.UNAVAILABLE,
                    checkedAtMillis,
                    "su unavailable: ${result.exceptionType}"
                )
        }
}
