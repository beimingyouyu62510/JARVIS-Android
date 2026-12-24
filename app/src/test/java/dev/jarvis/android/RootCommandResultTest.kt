package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RootCommandResultTest {
    @Test fun completedZeroExitIsVerifiedWhenOutputIsComplete() {
        val result = RootCommandResult.Completed(0, "device info\n", false)
        assertEquals(TaskVerificationResult.VERIFIED, result.verificationResult())
        assertTrue(RootCommandResultFormatter.format(result).startsWith("exit=0\n\n"))
    }

    @Test fun truncatedSuccessfulOutputRequiresAttention() {
        val result = RootCommandResult.Completed(0, "partial", true)
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, result.verificationResult())
        assertTrue(RootCommandResultFormatter.format(result).contains("[Output truncated]"))
    }

    @Test fun nonZeroExitIsFailure() {
        val result = RootCommandResult.Completed(7, "permission denied", false)
        assertEquals(TaskVerificationResult.FAILED, result.verificationResult())
        assertTrue(RootCommandResultFormatter.format(result).startsWith("exit=7"))
    }

    @Test fun timeoutAndInterruptionRequireAttention() {
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION,
            RootCommandResult.TimedOut(10_000, "partial").verificationResult())
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION,
            RootCommandResult.Interrupted().verificationResult())
    }

    @Test fun explicitCancellationIsNotTreatedAsFailureOrGenericInterruption() {
        val result = RootCommandResult.Cancelled("partial output")
        assertEquals(TaskVerificationResult.CANCELLED, result.verificationResult())
        assertTrue(RootCommandResultFormatter.format(result).contains("cancelled"))
        assertTrue(RootCommandResultFormatter.format(result).contains("partial output"))
    }

    @Test fun processFailureIsNotConfusedWithCommandExitCode() {
        val result = RootCommandResult.Failed("IOException", "permission denied")
        assertEquals(TaskVerificationResult.FAILED, result.verificationResult())
        assertTrue(RootCommandResultFormatter.format(result).contains("IOException"))
    }
    @Test fun outputReaderFailurePreservesPartialOutputForDiagnosis() {
        val result = RootCommandResult.Failed("OutputReaderFailure", "IOException", "captured before failure")

        assertEquals(TaskVerificationResult.FAILED, result.verificationResult())
        val formatted = RootCommandResultFormatter.format(result)
        assertTrue(formatted.contains("output capture failed"))
        assertTrue(formatted.contains("incomplete"))
        assertTrue(formatted.contains("captured before failure"))
        assertTrue(!formatted.contains("Check KernelSU Next authorization"))
    }
}
