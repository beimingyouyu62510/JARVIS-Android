package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidCapabilityTaskCompletionHandlerTest {
    private class MemoryStore : TaskSnapshotStore {
        var records = emptyList<TaskRecoverySnapshot>()
        var writes = 0
        var failOnWrite: Int? = null
        override fun load() = records.toList()
        override fun save(snapshots: List<TaskRecoverySnapshot>) {
            writes += 1
            if (writes == failOnWrite) error("simulated durable write failure")
            records = snapshots.toList()
        }
    }

    private data class Fixture(
        val store: MemoryStore,
        val repository: TaskSnapshotRepository,
        val lifecycle: TaskLifecycleCoordinator,
        val task: ManagedTask,
        val invocation: AuthorizedExecutionHandle
    )

    private fun fixture(capabilityId: String = "android.settings.open"): Fixture {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization(capabilityId)
        val running = lifecycle.beginAuthorizedExecution(pending.taskId)
        val invocation = AuthorizedExecutionHandle.issue(
            running.executionIdentity!!,
            CapabilityRegistry.find(capabilityId)!!.route
        )
        return Fixture(store, repository, lifecycle, running, invocation)
    }

    @Test fun dispatchPersistenceFailureReturnsWarningMetadataInsteadOfThrowing() {
        val f = fixture()
        f.store.failOnWrite = f.store.writes + 1

        val completion = AndroidCapabilityTaskCompletionHandler(
            f.lifecycle, TaskVerificationCoordinator()
        ).complete(f.task.taskId, f.invocation, AndroidCapabilityResult.SettingsDispatched)

        assertNull(completion.task)
        assertEquals("IllegalStateException", completion.failureType)
        assertNotNull(completion.runtimeFault)
        assertEquals(TaskState.RUNNING, completion.runtimeFault?.lastDurableState)
        assertEquals(TaskState.RUNNING, f.repository.get(f.task.taskId)?.state)
        assertEquals(TaskState.RUNNING, f.lifecycle.get(f.task.taskId)?.state)
    }

    @Test fun verificationPersistenceFailureRetainsVerifyingAsLastDurableState() {
        val f = fixture()
        // Writes: PROPOSED, VALIDATING, RUNNING, VERIFYING, then terminal verification.
        f.store.failOnWrite = f.store.writes + 2

        val completion = AndroidCapabilityTaskCompletionHandler(
            f.lifecycle, TaskVerificationCoordinator()
        ).complete(f.task.taskId, f.invocation, AndroidCapabilityResult.SettingsDispatched)

        assertNull(completion.task)
        assertEquals("IllegalStateException", completion.failureType)
        assertEquals(TaskState.VERIFYING, completion.runtimeFault?.lastDurableState)
        assertEquals(TaskState.VERIFYING, f.repository.get(f.task.taskId)?.state)
        assertEquals(TaskState.VERIFYING, f.lifecycle.get(f.task.taskId)?.state)
    }


    @Test fun preRecordedDispatchCanBeVerifiedWithoutRecordingDispatchTwice() {
        val f = fixture("app.launch")
        f.lifecycle.recordDispatched(f.task.taskId)
        val writesAfterDispatch = f.store.writes

        val completion = AndroidCapabilityTaskCompletionHandler(
            f.lifecycle, TaskVerificationCoordinator()
        ).complete(
            f.task.taskId,
            f.invocation,
            AndroidCapabilityResult.AppLaunchDispatched(
                label = "Example",
                packageName = "com.example.app",
                dispatchStartedAtMillis = 100L
            ),
            dispatchAlreadyRecorded = true
        )

        assertNull(completion.failureType)
        assertEquals(TaskState.NEEDS_ATTENTION, completion.task?.state)
        assertEquals(writesAfterDispatch + 1, f.store.writes)
        assertEquals(TaskState.NEEDS_ATTENTION, f.repository.get(f.task.taskId)?.state)
    }

    @Test fun acceptedIntentRemainsNeedsAttentionWhenVerificationIsNotObservable() {
        val f = fixture()
        val completion = AndroidCapabilityTaskCompletionHandler(
            f.lifecycle, TaskVerificationCoordinator()
        ).complete(f.task.taskId, f.invocation, AndroidCapabilityResult.SettingsDispatched)

        assertNull(completion.failureType)
        assertEquals(TaskState.NEEDS_ATTENTION, completion.task?.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, completion.task?.outcome)
        assertNull(completion.runtimeFault)
    }
}
