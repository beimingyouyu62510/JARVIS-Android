package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic integration coverage for the app-launch execution boundary.
 *
 * Android framework dispatch and Usage Access are represented by their typed adapter
 * result. Platform-specific behavior remains covered by instrumentation tests.
 */
class AppLaunchExecutionPipelineTest {
    private fun fixture(now: Long = 1_000L): Triple<LocalTaskCommand.InvokeCapability, AuthorizedTaskCoordinator, AndroidCapabilityTaskCompletionHandler> {
        val command = LocalTaskDispatcher.dispatch(
            LocalTaskPlanner.plan("打开微信")
        ) as LocalTaskCommand.InvokeCapability
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { now })
        val gate = AuthorizedCapabilityGate(
            ExecutionAuthorizationBroker(nowMillis = { now })
        )
        val authorization = AuthorizedTaskCoordinator(lifecycle, gate)
        val completion = AndroidCapabilityTaskCompletionHandler(
            lifecycle,
            TaskVerificationCoordinator()
        )
        return Triple(command, authorization, completion)
    }

    @Test
    fun foregroundEvidenceClosesAuthorizedLaunchAsVerifiedSuccess() {
        val (command, authorization, completion) = fixture()
        val start = authorization.createAndAuthorize(command, command.definition.id)
            as AuthorizedTaskStartResult.Authorized

        assertEquals(TaskState.RUNNING, start.task.state)
        assertEquals(CapabilityExecutionTarget.LaunchInstalledApp("微信"), start.target)

        val result = completion.complete(
            start.task.taskId,
            start.invocation,
            AndroidCapabilityResult.AppLaunchDispatched(
                label = "微信",
                packageName = "com.example.wechat",
                dispatchStartedAtMillis = 1_000L,
                foregroundObservedAtMillis = 1_250L
            )
        )

        assertNull(result.failureType)
        assertNull(result.runtimeFault)
        assertEquals(TaskState.SUCCEEDED, result.task?.state)
        assertEquals(TaskExecutionOutcome.VERIFIED, result.task?.outcome)
    }

    @Test
    fun acceptedLaunchWithoutForegroundEvidenceNeverClaimsSuccess() {
        val (command, authorization, completion) = fixture()
        val start = authorization.createAndAuthorize(command, command.definition.id)
            as AuthorizedTaskStartResult.Authorized

        val result = completion.complete(
            start.task.taskId,
            start.invocation,
            AndroidCapabilityResult.AppLaunchDispatched(
                label = "微信",
                packageName = "com.example.wechat",
                dispatchStartedAtMillis = 1_000L
            )
        )

        assertNull(result.failureType)
        assertEquals(TaskState.NEEDS_ATTENTION, result.task?.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, result.task?.outcome)
    }

    @Test
    fun ambiguousTargetFailsBeforeAnyPositiveCompletionCanBeRecorded() {
        val (command, authorization, completion) = fixture()
        val start = authorization.createAndAuthorize(command, command.definition.id)
            as AuthorizedTaskStartResult.Authorized

        val result = completion.complete(
            start.task.taskId,
            start.invocation,
            AndroidCapabilityResult.AmbiguousAppName
        )

        assertNull(result.failureType)
        assertEquals(TaskState.FAILED, result.task?.state)
        assertEquals(TaskExecutionOutcome.FAILED, result.task?.outcome)
        assertTrue(result.task?.state != TaskState.SUCCEEDED)
    }
}
