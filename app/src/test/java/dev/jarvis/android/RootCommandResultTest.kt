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

    @Test fun processFailureIsNotConfusedWithCommandExitCode() {
        val result = RootCommandResult.Failed("IOException", "permission denied")
        assertEquals(TaskVerificationResult.FAILED, result.verificationResult())
        assertTrue(RootCommandResultFormatter.format(result).contains("IOException"))
    }
}
