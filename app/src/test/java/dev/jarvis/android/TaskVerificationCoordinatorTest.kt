package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Test

class TaskVerificationCoordinatorTest {
    private val coordinator = TaskVerificationCoordinator()
    private fun invocation(capabilityId: String, taskId: String = "task-1", attempt: String = "attempt-1") =
        AuthorizedExecutionHandle.issue(
            TaskExecutionIdentity(taskId, "step-1", capabilityId, attempt),
            CapabilityRegistry.find(capabilityId)!!.route
        )

    @Test fun completeRootDiagnosticCanBeVerified() {
        val handle = invocation("device.report")
        val evidence = handle.completeRootDiagnostic(RootCommandResult.Completed(0, "report", false))
        assertNotNull(evidence)
        assertEquals(TaskVerificationResult.VERIFIED, coordinator.verify(evidence!!))
    }

    @Test fun nonzeroRootExitIsFailure() {
        val evidence = invocation("root.status").completeRootDiagnostic(
            RootCommandResult.Completed(1, "permission denied", false)
        )!!
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(evidence))
    }

    @Test fun truncatedRootOutputNeedsAttention() {
        val evidence = invocation("device.report").completeRootDiagnostic(
            RootCommandResult.Completed(0, "partial", true)
        )!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(evidence))
    }

    @Test fun rootTimeoutInterruptionAndCancellationKeepTheirSemantics() {
        val timeout = invocation("root.status").completeRootDiagnostic(RootCommandResult.TimedOut(1000L, "partial"))!!
        val interrupted = invocation("root.status", attempt = "attempt-2").completeRootDiagnostic(RootCommandResult.Interrupted())!!
        val cancelled = invocation("root.status", attempt = "attempt-3").completeRootDiagnostic(RootCommandResult.Cancelled())!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(timeout))
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(interrupted))
        assertEquals(TaskVerificationResult.CANCELLED, coordinator.verify(cancelled))
    }

    @Test fun androidIntentAcceptanceIsNeverReportedAsVerified() {
        val settings = invocation("android.settings.open").completeAndroidIntent(AndroidCapabilityResult.SettingsDispatched)!!
        val app = invocation("app.launch").completeAndroidIntent(AndroidCapabilityResult.AppLaunchDispatched("WeChat", "com.tencent.mm", 1_000L))!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(settings))
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(app))
    }

    @Test fun appForegroundEvidenceCanVerifyOnlyTheRequestedAppLaunch() {
        val observed = invocation("app.launch").completeAndroidIntent(
            AndroidCapabilityResult.AppLaunchDispatched(
                "Target", "com.target.app", 1_000L, foregroundObservedAtMillis = 1_250L
            )
        )!!
        assertEquals(TaskVerificationResult.VERIFIED, coordinator.verify(observed))

        val stale = invocation("app.launch", attempt = "attempt-stale").completeAndroidIntent(
            AndroidCapabilityResult.AppLaunchDispatched(
                "Target", "com.target.app", 1_000L, foregroundObservedAtMillis = 999L
            )
        )!!
        assertEquals(TaskVerificationResult.NEEDS_ATTENTION, coordinator.verify(stale))
    }

    @Test fun appForegroundEvidenceCannotVerifySettingsCapability() {
        val evidence = invocation("android.settings.open").completeAndroidIntent(
            AndroidCapabilityResult.AppLaunchDispatched(
                "Other app", "com.example.other", 1_000L, foregroundObservedAtMillis = 1_250L
            )
        )!!
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(evidence))
    }

    @Test fun evidenceWithWrongInvocationRouteCannotVerify() {
        val handle = AuthorizedExecutionHandle.issue(
            TaskExecutionIdentity("task-route", "step-1", "android.settings.open", "attempt-1"),
            CapabilityRoute.INSTALLED_APP_LAUNCHER
        )
        val evidence = handle.completeAndroidIntent(
            AndroidCapabilityResult.AppLaunchDispatched(
                "Other app", "com.example.other", 1_000L, foregroundObservedAtMillis = 1_250L
            )
        )!!
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(evidence))
    }

    @Test fun malformedAppLaunchEvidenceCannotVerify() {
        val evidence = invocation("app.launch").completeAndroidIntent(
            AndroidCapabilityResult.AppLaunchDispatched(
                "", "", -1L, foregroundObservedAtMillis = 1_000L
            )
        )!!
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(evidence))
    }

    @Test fun androidDispatchErrorsAreFailures() {
        val evidence = invocation("app.launch").completeAndroidIntent(AndroidCapabilityResult.AppNotFound("unknown"))!!
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(evidence))
    }

    @Test fun wrongAdapterCannotCompleteInvocation() {
        val android = invocation("app.launch")
        val root = invocation("root.status")
        assertNull(android.completeRootDiagnostic(RootCommandResult.Completed(0, "looks successful", false)))
        assertNull(root.completeAndroidIntent(AndroidCapabilityResult.SettingsDispatched))
    }

    @Test fun invocationCanProduceOnlyOneEvidenceAndEvidenceCannotBeReplayedWithForgedToken() {
        val handle = invocation("root.status")
        val first = handle.completeRootDiagnostic(RootCommandResult.Completed(0, "first", false))!!
        assertNull(handle.completeRootDiagnostic(RootCommandResult.Completed(0, "second", false)))
        val forged = CapabilityExecutionEvidence.RootDiagnostic(handle, RootCommandResult.Completed(0, "forged", false), Any())
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(forged))
        assertEquals(TaskVerificationResult.VERIFIED, coordinator.verify(first))
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(first))
    }

    @Test fun evidenceCannotBeReplayedAcrossTaskOrAttempt() {
        val original = invocation("root.status", taskId = "task-a", attempt = "attempt-a")
        val evidence = original.completeRootDiagnostic(RootCommandResult.Completed(0, "valid", false))!!
        val other = invocation("root.status", taskId = "task-b", attempt = "attempt-b")
        val forged = CapabilityExecutionEvidence.RootDiagnostic(other, RootCommandResult.Completed(0, "stale", false), Any())
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(forged))
        assertEquals("task-a", evidence.identity.taskId)
        assertEquals("attempt-a", evidence.identity.attemptId)
    }

    @Test fun evidenceWithUnknownCapabilityCannotBeVerified() {
        val id = TaskExecutionIdentity("task-x", "step-1", "unknown.capability", "attempt-1")
        val handle = AuthorizedExecutionHandle.issue(id, CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC)
        val evidence = handle.completeRootDiagnostic(RootCommandResult.Completed(0, "output", false))!!
        assertFalse(handle.identity.capabilityId.isBlank())
        assertEquals(TaskVerificationResult.FAILED, coordinator.verify(evidence))
    }
}
