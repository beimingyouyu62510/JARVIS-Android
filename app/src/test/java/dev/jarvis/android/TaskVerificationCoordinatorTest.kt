package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Test

class TaskVerificationCoordinatorTest {
    private val coordinator = TaskVerificationCoordinator()
    private fun identity(capabilityId: String, taskId: String = "task-1", attempt: String = "attempt-1") =
        TaskExecutionIdentity(taskId, "step-1", capabilityId, attempt)
    @Test fun completeRootDiagnosticCanBeVerified() {
        val id = identity("device.report")
        assertEquals(TaskVerificationResult.VERIFIED, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.Completed(0, "report", false))))
    }
    @Test fun nonzeroRootExitIsFailure() {
        val id = identity("root.status")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.Completed(1, "permission denied", false))))
    }
    @Test fun truncatedRootOutputNeedsAttention() {
        val id = identity("device.report")
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.Completed(0, "partial", true))))
    }
    @Test fun rootTimeoutAndInterruptionNeedAttention() {
        val id = identity("root.status")
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.TimedOut(1000L, "partial"))))
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.Interrupted())))
    }
    @Test fun rootCancellationRemainsCancellation() {
        val id = identity("root.status")
        assertEquals(TaskVerificationResult.CANCELLED, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.Cancelled())))
    }
    @Test fun androidIntentAcceptanceIsNeverReportedAsVerified() {
        val id = identity("android.settings.open")
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(id, CapabilityExecutionEvidence.AndroidIntent(id, AndroidCapabilityResult.SettingsDispatched)))
        val appId = identity("app.launch")
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(appId, CapabilityExecutionEvidence.AndroidIntent(appId, AndroidCapabilityResult.AppLaunched("WeChat", "com.tencent.mm"))))
    }
    @Test fun androidDispatchErrorsAreFailures() {
        val id = identity("app.launch")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(id, CapabilityExecutionEvidence.AndroidIntent(id, AndroidCapabilityResult.AppNotFound("unknown"))))
    }
    @Test fun evidenceFromWrongAdapterCannotVerifyCapability() {
        val appId = identity("app.launch")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(appId, CapabilityExecutionEvidence.RootDiagnostic(appId, RootCommandResult.Completed(0, "looks successful", false))))
        val rootId = identity("root.status")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(rootId, CapabilityExecutionEvidence.AndroidIntent(rootId, AndroidCapabilityResult.SettingsDispatched)))
    }
    @Test fun evidenceFromAnotherTaskCannotBeReused() {
        val expected = identity("root.status", taskId = "task-current")
        val stale = identity("root.status", taskId = "task-previous")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(expected, CapabilityExecutionEvidence.RootDiagnostic(stale, RootCommandResult.Completed(0, "stale", false))))
    }
    @Test fun evidenceFromAnotherStepCannotBeReused() {
        val expected = identity("root.status")
        val stale = expected.copy(stepId = "step-2")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(expected, CapabilityExecutionEvidence.RootDiagnostic(stale, RootCommandResult.Completed(0, "stale", false))))
    }
    @Test fun evidenceFromAnotherAttemptCannotBeReused() {
        val expected = identity("root.status")
        val stale = expected.copy(attemptId = "attempt-previous")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(expected, CapabilityExecutionEvidence.RootDiagnostic(stale, RootCommandResult.Completed(0, "stale", false))))
    }
    @Test fun evidenceWithAnotherCapabilityCannotBeReused() {
        val expected = identity("root.status")
        val stale = expected.copy(capabilityId = "device.report")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(expected, CapabilityExecutionEvidence.RootDiagnostic(stale, RootCommandResult.Completed(0, "stale", false))))
    }
    @Test fun unknownCapabilityCannotBeVerified() {
        val id = identity("unknown.capability")
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(id, CapabilityExecutionEvidence.RootDiagnostic(id, RootCommandResult.Completed(0, "output", false))))
    }
}
