package dev.jarvis.android

/** Structured outcome from the Root process boundary; callers must not parse display text. */
internal sealed class RootCommandResult {
    data class Completed(val exitCode: Int, val output: String, val outputTruncated: Boolean) : RootCommandResult()
    data class TimedOut(val timeoutMillis: Long, val partialOutput: String) : RootCommandResult()
    data class Interrupted(val partialOutput: String = "") : RootCommandResult()
    data class Cancelled(val partialOutput: String = "") : RootCommandResult()
    data class Failed(val exceptionType: String, val message: String, val partialOutput: String = "") : RootCommandResult()

    fun verificationResult(): TaskVerificationResult = when (this) {
        is Completed -> when {
            exitCode != 0 -> TaskVerificationResult.FAILED
            outputTruncated -> TaskVerificationResult.NEEDS_ATTENTION
            else -> TaskVerificationResult.VERIFIED
        }
        is Cancelled -> TaskVerificationResult.CANCELLED
        is TimedOut, is Interrupted -> TaskVerificationResult.NEEDS_ATTENTION
        is Failed -> TaskVerificationResult.FAILED
    }
}

internal object RootCommandResultFormatter {
    fun format(result: RootCommandResult): String = when (result) {
        is RootCommandResult.Completed ->
            "exit=${result.exitCode}\n\n${result.output}" +
                if (result.outputTruncated) "\n[Output truncated]" else ""
        is RootCommandResult.TimedOut ->
            "Root command timed out after ${result.timeoutMillis / 1000} seconds. Check KernelSU authorization or command availability." +
                result.partialOutput.takeIf { it.isNotBlank() }?.let { "\n\nPartial output:\n$it" }.orEmpty()
        is RootCommandResult.Interrupted ->
            "Diagnostic interrupted." +
                result.partialOutput.takeIf { it.isNotBlank() }?.let { "\n\nPartial output:\n$it" }.orEmpty()
        is RootCommandResult.Cancelled ->
            "Diagnostic cancelled." +
                result.partialOutput.takeIf { it.isNotBlank() }?.let { "\n\nPartial output:\n$it" }.orEmpty()
        is RootCommandResult.Failed -> when (result.exceptionType) {
            "OutputReaderFailure" ->
                "Root output capture failed (${result.message}). The command result is incomplete and cannot be verified." +
                    result.partialOutput.takeIf { it.isNotBlank() }?.let { "\n\nPartial output:\n$it" }.orEmpty()
            else ->
                "Root command failed: ${result.exceptionType}: ${result.message}\n\nCheck KernelSU Next authorization."
        }
    }
}
