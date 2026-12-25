package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskLifecyclePersistenceTest {
    private class MemoryStore : TaskSnapshotStore {
        var records = emptyList<TaskRecoverySnapshot>()
        var failWrites = false
        var writes = 0
        var failOnWrite: Int? = null
        override fun load() = records.toList()
        override fun save(snapshots: List<TaskRecoverySnapshot>) {
            writes += 1
            if (failWrites || writes == failOnWrite) error("simulated durable write failure")
            records = snapshots.toList()
        }
    }

    @Test fun runningBoundaryIsDurableBeforeAuthorizedExecutionIsPublished() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)

        val pending = lifecycle.createForAuthorization("android.settings.open")
        assertEquals(TaskState.VALIDATING, pending.state)
        assertEquals(TaskState.VALIDATING, repository.get(pending.taskId)?.state)

        val running = lifecycle.beginAuthorizedExecution(pending.taskId)
        val snapshot = repository.get(pending.taskId)!!
        assertEquals(TaskState.RUNNING, running.state)
        assertEquals(TaskState.RUNNING, snapshot.state)
        assertNotNull(snapshot.dispatchStartedAtMillis)
        assertEquals(running.taskId, running.executionIdentity?.taskId)
    }

    @Test fun failedRunningWritePreventsTaskFromEnteringRunning() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization("android.settings.open")
        store.failWrites = true

        assertThrows(IllegalStateException::class.java) {
            lifecycle.beginAuthorizedExecution(pending.taskId)
        }
        assertEquals(TaskState.VALIDATING, lifecycle.get(pending.taskId)?.state)
        assertEquals(TaskState.VALIDATING, repository.get(pending.taskId)?.state)
    }

    @Test fun dispatchAndVerificationTransitionsAreDurablyRecorded() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization("android.settings.open")
        val running = lifecycle.beginAuthorizedExecution(pending.taskId)

        val verifying = lifecycle.recordDispatched(pending.taskId)
        assertEquals(TaskState.VERIFYING, verifying.state)
        assertEquals(TaskExecutionOutcome.DISPATCHED, repository.get(pending.taskId)?.outcome)

        val succeeded = lifecycle.recordVerification(
            pending.taskId,
            running.executionIdentity!!,
            TaskVerificationResult.VERIFIED
        )
        assertEquals(TaskState.SUCCEEDED, succeeded.state)
        assertEquals(TaskExecutionOutcome.VERIFIED, repository.get(pending.taskId)?.outcome)
    }

    @Test fun processRestartMarksPossiblyDispatchedTaskForAttentionWithoutReplay() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization("android.settings.open")
        lifecycle.beginAuthorizedExecution(pending.taskId)

        val restartedRepository = TaskSnapshotRepository(store, nowMillis = { 200L })
        val recovered = restartedRepository.initialize().single()
        assertEquals(TaskRecoveryDisposition.REQUIRES_ATTENTION, recovered.disposition)
        assertEquals(TaskState.NEEDS_ATTENTION, recovered.snapshot.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, recovered.snapshot.outcome)
    }

    @Test fun processRestartAfterDispatchMarksVerifyingTaskNeedsAttentionWithoutReplay() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization("app.launch")
        lifecycle.beginAuthorizedExecution(pending.taskId)
        lifecycle.recordDispatched(pending.taskId)

        val dispatched = repository.get(pending.taskId)!!
        assertEquals(TaskState.VERIFYING, dispatched.state)
        assertEquals(TaskExecutionOutcome.DISPATCHED, dispatched.outcome)
        assertNotNull(dispatched.dispatchStartedAtMillis)

        // A new repository instance models a fresh process reading the same durable store.
        val restartedRepository = TaskSnapshotRepository(store, nowMillis = { 200L })
        val recovered = restartedRepository.initialize().single()

        assertEquals(TaskRecoveryDisposition.REQUIRES_ATTENTION, recovered.disposition)
        assertEquals(TaskState.NEEDS_ATTENTION, recovered.snapshot.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, recovered.snapshot.outcome)
        assertEquals(dispatched.dispatchStartedAtMillis, recovered.snapshot.dispatchStartedAtMillis)
        assertEquals(dispatched.revision + 1L, recovered.snapshot.revision)
        assertEquals(TaskState.NEEDS_ATTENTION, store.records.single().state)
        assertTrue(restartedRepository.all().none {
            it.state == TaskState.RUNNING || it.state == TaskState.VERIFYING
        })

        // Re-initializing the same repository cannot classify or execute this task again.
        val recoveredRevision = restartedRepository.get(pending.taskId)!!.revision
        restartedRepository.initialize()
        assertEquals(recoveredRevision, restartedRepository.get(pending.taskId)!!.revision)
    }

    @Test fun processFailureAfterDispatchIsPersistedAsFailed() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization("root.status")
        lifecycle.beginAuthorizedExecution(pending.taskId)
        lifecycle.recordDispatched(pending.taskId)

        val failed = lifecycle.recordExecutionFailure(pending.taskId)
        assertEquals(TaskState.FAILED, failed.state)
        assertEquals(TaskState.FAILED, repository.get(pending.taskId)?.state)
        assertEquals(TaskExecutionOutcome.FAILED, repository.get(pending.taskId)?.outcome)
    }

    @Test fun failedDispatchAndClosureWritesExposeRuntimeFaultWithoutChangingDurableState() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, nowMillis = { 100L })
        repository.initialize()
        val lifecycle = TaskLifecycleCoordinator(nowMillis = { 100L }, repository = repository)
        val pending = lifecycle.createForAuthorization("root.status")
        val running = lifecycle.beginAuthorizedExecution(pending.taskId)
        assertEquals(TaskState.RUNNING, running.state)

        store.failWrites = true
        assertThrows(IllegalStateException::class.java) {
            lifecycle.recordDispatched(pending.taskId)
        }
        assertThrows(IllegalStateException::class.java) {
            lifecycle.recordExecutionFailure(pending.taskId)
        }

        val fault = lifecycle.recordRuntimeClosureFailure(
            pending.taskId,
            IllegalStateException("simulated durable closure failure")
        )!!

        assertEquals(TaskState.RUNNING, fault.lastDurableState)
        assertEquals(TaskState.RUNNING, lifecycle.get(pending.taskId)?.state)
        assertEquals(TaskState.RUNNING, repository.get(pending.taskId)?.state)
        assertEquals(TaskState.RUNNING, store.records.single().state)
        assertEquals(fault, lifecycle.runtimeFault(pending.taskId))
    }

    @Test fun failedValidatingTransitionRemovesOrphanFromMemoryAndAllowsSafeEviction() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, maxSnapshots = 1, nowMillis = { 100L })
        repository.initialize()
        val orchestrator = TaskOrchestrator(maxRetainedTasks = 1)
        val lifecycle = TaskLifecycleCoordinator(
            orchestrator = orchestrator,
            nowMillis = { 100L },
            repository = repository
        )
        store.failOnWrite = 2 // PROPOSED succeeds; VALIDATING fails.

        assertThrows(IllegalStateException::class.java) {
            lifecycle.createForAuthorization("root.status")
        }

        val orphan = store.records.single()
        assertEquals(TaskState.PROPOSED, orphan.state)
        assertNull(orchestrator.get(orphan.taskId))
        assertEquals(TaskState.PROPOSED, repository.get(orphan.taskId)?.state)

        store.failOnWrite = null
        val next = lifecycle.createForAuthorization("root.status")
        assertEquals(TaskState.VALIDATING, next.state)
        assertNull(repository.get(orphan.taskId))
        assertEquals(TaskState.VALIDATING, repository.get(next.taskId)?.state)
    }

    @Test fun failedInitialSnapshotWriteDoesNotCreateAnInMemoryTask() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store)
        repository.initialize()
        store.failWrites = true
        val lifecycle = TaskLifecycleCoordinator(repository = repository)

        assertThrows(IllegalStateException::class.java) {
            lifecycle.createForAuthorization("android.settings.open")
        }
        assertEquals(0, store.records.size)
    }
}
