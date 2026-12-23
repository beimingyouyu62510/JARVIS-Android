package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Test

class RootAccessProbeTest {
    @Test fun acceptsOnlySuccessfulUidZeroAsRoot() {
        assertEquals(
            RootProbeStatus.AVAILABLE,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Completed(0, "0\n", false), 123L
            ).status
        )
        assertEquals(
            RootProbeStatus.UNAVAILABLE,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Completed(0, "0\n", true), 123L
            ).status
        )
        assertEquals(
            RootProbeStatus.NOT_ROOT,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Completed(0, "2000\n", false), 123L
            ).status
        )
    }

    @Test fun doesNotTreatFailuresOrPartialResultsAsRoot() {
        assertEquals(
            RootProbeStatus.UNAVAILABLE,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Completed(1, "", false), 123L
            ).status
        )
        assertEquals(
            RootProbeStatus.TIMED_OUT,
            RootAccessProbeClassifier.classify(
                RootCommandResult.TimedOut(3_000L, "partial"), 123L
            ).status
        )
        assertEquals(
            RootProbeStatus.INTERRUPTED,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Interrupted(), 123L
            ).status
        )
        assertEquals(
            RootProbeStatus.UNAVAILABLE,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Failed("IOException", "permission denied"), 123L
            ).status
        )
        assertEquals(
            RootProbeStatus.CANCELLED,
            RootAccessProbeClassifier.classify(
                RootCommandResult.Cancelled("partial"), 123L
            ).status
        )
    }
}
