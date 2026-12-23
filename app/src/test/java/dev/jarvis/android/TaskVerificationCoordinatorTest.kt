package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskVerificationCoordinatorTest {
    private val coordinator = TaskVerificationCoordinator()

    @Test fun completeRootDiagnosticCanBeVerified() {
        val result = coordinator.verify(
            "device.report",
            CapabilityExecutionEvidence.RootDiagnostic(
                RootCommandResult.Completed(0, "report", false)
            )
        )
        assertEquals(TaskVerificationResult.VERIFIED, result)
    }

    @Test fun nonzeroRootExitIsFailure() {
        val result = coordinator.verify(
            "root.status",
            CapabilityExecutionEvidence.RootDiagnostic(
                RootCommandResult.Completed(1, "permission denied", false)
            )
        )
        assertEquals(TaskVerificationResult.FAILED, result)
    }

    @Test fun truncatedRootOutputNeedsAttention() {
        val result = coordinator.verify(
            "device.report",
            CapabilityExecutionEvidence.RootDiagnostic(
                RootCommandResult.Completed(0, "partial", true)
            )
        )
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, result)
    }

    @Test fun rootTimeoutAndInterruptionNeedAttention() {
        assertEquals(
            TaskVerificationResult.NEEDS_ATTENTION,
            coordinator.verify(
                "root.status",
                CapabilityExecutionEvidence.RootDiagnostic(
                    RootCommandResult.TimedOut(1000L, "partial")
                )
            )
        )
        assertEquals(
            TaskVerificationResult.NEEDS_ATTENTION,
            coordinator.verify(
                "root.status",
                CapabilityExecutionEvidence.RootDiagnostic(RootCommandResult.Interrupted())
            )
        )
    }

    @Test fun rootCancellationRemainsCancellation() {
        assertEquals(
            TaskVerificationResult.CANCELLED,
            coordinator.verify(
                "root.status",
                CapabilityExecutionEvidence.RootDiagnostic(RootCommandResult.Cancelled())
            )
        )
    }

    @Test fun androidIntentAcceptanceIsNeverReportedAsVerified() {
        assertEquals(
            TaskVerificationResult.NEEDS_ATTENTION,
            coordinator.verify(
                "android.settings.open",
                CapabilityExecutionEvidence.AndroidIntent(
                    AndroidCapabilityResult.SettingsDispatched
                )
            )
        )
        assertEquals(
            TaskVerificationResult.NEEDS_ATTENTION,
            coordinator.verify(
                "app.launch",
                CapabilityExecutionEvidence.AndroidIntent(
                    AndroidCapabilityResult.AppLaunched("WeChat", "com.tencent.mm")
                )
            )
        )
    }

    @Test fun androidDispatchErrorsAreFailures() {
        assertEquals(
            TaskVerificationResult.FAILED,
            coordinator.verify(
                "app.launch",
                CapabilityExecutionEvidence.AndroidIntent(
                    AndroidCapabilityResult.AppNotFound("unknown")
                )
            )
        )
    }

    @Test fun evidenceFromWrongAdapterCannotVerifyCapability() {
        assertEquals(
            TaskVerificationResult.FAILED,
            coordinator.verify(
                "app.launch",
                CapabilityExecutionEvidence.RootDiagnostic(
                    RootCommandResult.Completed(0, "looks successful", false)
                )
            )
        )
        assertEquals(
            TaskVerificationResult.FAILED,
            coordinator.verify(
                "root.status",
                CapabilityExecutionEvidence.AndroidIntent(
                    AndroidCapabilityResult.SettingsDispatched
                )
            )
        )
    }

    @Test fun unknownCapabilityCannotBeVerified() {
        assertEquals(
            TaskVerificationResult.FAILED,
            coordinator.verify(
                "unknown.capability",
                CapabilityExecutionEvidence.RootDiagnostic(
                    RootCommandResult.Completed(0, "output", false)
                )
            )
        )
    }
}
