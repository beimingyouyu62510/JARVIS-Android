package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskSnapshotRepositoryTest {
    private class MemoryStore(initial: List<TaskRecoverySnapshot> = emptyList()) : TaskSnapshotStore {
        var records = initial
        var failWrites = false
        override fun load(): List<TaskRecoverySnapshot> = records.toList()
        override fun save(snapshots: List<TaskRecoverySnapshot>) {
            if (failWrites) throw IllegalStateException("simulated storage failure")
            records = snapshots.toList()
        }
    }

    private fun snapshot(
        id: String,
        state: TaskState = TaskState.PROPOSED,
        outcome: TaskExecutionOutcome = TaskExecutionOutcome.NONE,
        revision: Long = 0L,
        created: Long = 100L,
        updated: Long = created,
        dispatchAt: Long? = null
    ) = TaskRecoverySnapshot(
        taskId = id, capabilityId = "device.report", state = state, outcome = outcome,
        revision = revision, createdAtMillis = created, updatedAtMillis = updated,
        dispatchStartedAtMillis = dispatchAt
    )

    private fun advance(
        repository: TaskSnapshotRepository,
        current: TaskRecoverySnapshot,
        state: TaskState,
        outcome: TaskExecutionOutcome,
        updated: Long,
        dispatchAt: Long? = current.dispatchStartedAtMillis
    ): TaskRecoverySnapshot {
        val next = current.copy(
            state = state, outcome = outcome, revision = current.revision + 1,
            updatedAtMillis = updated, dispatchStartedAtMillis = dispatchAt
        )
        repository.put(next)
        return next
    }

    private fun insertSucceeded(repository: TaskSnapshotRepository, id: String, created: Long) {
        var current = snapshot(id, created = created)
        repository.put(current)
        current = advance(repository, current, TaskState.VALIDATING, TaskExecutionOutcome.NONE, created + 1)
        current = advance(repository, current, TaskState.RUNNING, TaskExecutionOutcome.NONE, created + 2, created + 2)
        current = advance(repository, current, TaskState.VERIFYING, TaskExecutionOutcome.DISPATCHED, created + 3)
        advance(repository, current, TaskState.SUCCEEDED, TaskExecutionOutcome.VERIFIED, created + 4)
    }

    private fun insertCancelled(repository: TaskSnapshotRepository, id: String, created: Long) {
        val initial = snapshot(id, created = created)
        repository.put(initial)
        advance(repository, initial, TaskState.CANCELLED, TaskExecutionOutcome.CANCELLED, created + 1)
    }

    @Test fun requiresInitializationBeforeReadsOrWrites() {
        val repository = TaskSnapshotRepository(MemoryStore())
        assertThrows(IllegalStateException::class.java) { repository.all() }
        assertThrows(IllegalStateException::class.java) { repository.put(snapshot("task-1")) }
    }

    @Test fun startupRecoveryIsPersistedBeforeItBecomesVisible() {
        val store = MemoryStore(listOf(snapshot("running", TaskState.RUNNING, dispatchAt = 100L)))
        val repository = TaskSnapshotRepository(store, nowMillis = { 300L })
        val recovered = repository.initialize()
        assertEquals(TaskState.NEEDS_ATTENTION, recovered.single().snapshot.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, store.records.single().outcome)
        assertEquals(store.records, repository.all())
        assertEquals(1L, store.records.single().revision)
    }

    @Test fun failedRecoveryWriteLeavesRepositoryUninitialized() {
        val store = MemoryStore(listOf(snapshot("running", TaskState.RUNNING, dispatchAt = 100L)))
        store.failWrites = true
        val repository = TaskSnapshotRepository(store, nowMillis = { 300L })
        assertThrows(IllegalStateException::class.java) { repository.initialize() }
        assertThrows(IllegalStateException::class.java) { repository.all() }
        assertEquals(TaskState.RUNNING, store.records.single().state)
    }

    @Test fun failedPutDoesNotPublishUncommittedMemoryState() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store)
        repository.initialize()
        store.failWrites = true
        assertThrows(IllegalStateException::class.java) { repository.put(snapshot("task-1")) }
        assertTrue(repository.all().isEmpty())
        assertTrue(store.records.isEmpty())
    }

    @Test fun newTasksMustStartProposedWithoutOutcomeOrDispatchEvidence() {
        val repository = TaskSnapshotRepository(MemoryStore())
        repository.initialize()
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("running", TaskState.RUNNING, dispatchAt = 100L))
        }
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("done", TaskState.SUCCEEDED, TaskExecutionOutcome.VERIFIED))
        }
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("dispatch", dispatchAt = 100L))
        }
        assertTrue(repository.all().isEmpty())
    }

    @Test fun stateOutcomePairsMustBeConsistent() {
        val repository = TaskSnapshotRepository(MemoryStore())
        repository.initialize()
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("bad", outcome = TaskExecutionOutcome.VERIFIED))
        }
        repository.put(snapshot("good"))
        val current = repository.get("good")!!
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(current.copy(
                state = TaskState.VALIDATING, outcome = TaskExecutionOutcome.FAILED,
                revision = 1L, updatedAtMillis = 101L
            ))
        }
    }

    @Test fun taskUpdatesRequireLegalTransitionsAndMonotonicRevision() {
        val repository = TaskSnapshotRepository(MemoryStore())
        repository.initialize()
        val initial = snapshot("task-1")
        repository.put(initial)
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(initial.copy(
                state = TaskState.SUCCEEDED, outcome = TaskExecutionOutcome.VERIFIED,
                revision = 1L, updatedAtMillis = 101L, dispatchStartedAtMillis = 100L
            ))
        }
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(initial.copy(revision = 1L, updatedAtMillis = 101L))
        }
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(initial.copy(state = TaskState.VALIDATING, revision = 2L, updatedAtMillis = 200L))
        }
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(initial.copy(state = TaskState.VALIDATING, revision = 1L, updatedAtMillis = 90L))
        }
        assertEquals(TaskState.PROPOSED, repository.get("task-1")?.state)
    }

    @Test fun dispatchBoundaryMustBePersistedBeforeVerificationAndCannotBeRewritten() {
        val repository = TaskSnapshotRepository(MemoryStore())
        repository.initialize()
        var current = snapshot("task-1")
        repository.put(current)
        current = advance(repository, current, TaskState.VALIDATING, TaskExecutionOutcome.NONE, 101L)
        current = advance(repository, current, TaskState.RUNNING, TaskExecutionOutcome.NONE, 102L, 102L)
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(current.copy(
                state = TaskState.VERIFYING, outcome = TaskExecutionOutcome.DISPATCHED,
                revision = current.revision + 1, updatedAtMillis = 103L, dispatchStartedAtMillis = null
            ))
        }
        current = advance(repository, current, TaskState.VERIFYING, TaskExecutionOutcome.DISPATCHED, 103L)
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(current.copy(
                state = TaskState.NEEDS_ATTENTION, outcome = TaskExecutionOutcome.NEEDS_ATTENTION,
                revision = current.revision + 1, updatedAtMillis = 104L, dispatchStartedAtMillis = 104L
            ))
        }
    }

    @Test fun failedPutDoesNotPublishTransition() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store)
        repository.initialize()
        val initial = snapshot("task-1")
        repository.put(initial)
        store.failWrites = true
        assertThrows(IllegalStateException::class.java) {
            repository.put(initial.copy(
                state = TaskState.VALIDATING, revision = 1L, updatedAtMillis = 101L
            ))
        }
        assertEquals(TaskState.PROPOSED, repository.get("task-1")?.state)
        assertEquals(TaskState.PROPOSED, store.records.single().state)
    }

    @Test fun capacityEvictsOnlyOldestTerminalTask() {
        val repository = TaskSnapshotRepository(MemoryStore(), maxSnapshots = 2)
        repository.initialize()
        insertSucceeded(repository, "done-1", 100L)
        var active = snapshot("active", created = 200L)
        repository.put(active)
        active = advance(repository, active, TaskState.VALIDATING, TaskExecutionOutcome.NONE, 201L)
        advance(repository, active, TaskState.RUNNING, TaskExecutionOutcome.NONE, 202L, 202L)
        insertCancelled(repository, "done-2", 300L)
        assertNull(repository.get("done-1"))
        assertTrue(repository.get("active") != null)
        assertTrue(repository.get("done-2") != null)
    }

    @Test fun capacityNeverEvictsTerminalSnapshotReferencedByReviewMetadata() {
        val protectedIds = setOf("reviewed-terminal")
        val repository = TaskSnapshotRepository(
            store = MemoryStore(),
            maxSnapshots = 3,
            protectedSnapshotTaskIds = { protectedIds }
        )
        repository.initialize()
        insertSucceeded(repository, "reviewed-terminal", 100L)
        insertSucceeded(repository, "unreviewed-terminal", 200L)
        repository.put(snapshot("active-proposed", created = 300L))

        repository.put(snapshot("new-proposed", created = 400L))

        assertTrue(repository.get("reviewed-terminal") != null)
        assertNull(repository.get("unreviewed-terminal"))
        assertTrue(repository.get("new-proposed") != null)
    }

    @Test fun unavailableReviewHistoryPreventsTerminalSnapshotEviction() {
        val repository = TaskSnapshotRepository(
            store = MemoryStore(),
            maxSnapshots = 2,
            protectedSnapshotTaskIds = { null }
        )
        repository.initialize()
        insertCancelled(repository, "possibly-reviewed-terminal", 100L)
        var active = snapshot("active", created = 200L)
        repository.put(active)
        active = advance(repository, active, TaskState.VALIDATING, TaskExecutionOutcome.NONE, 201L)
        advance(repository, active, TaskState.RUNNING, TaskExecutionOutcome.NONE, 202L, 202L)

        assertThrows(IllegalStateException::class.java) {
            repository.put(snapshot("new-task", created = 300L))
        }
        assertTrue(repository.get("possibly-reviewed-terminal") != null)
        assertTrue(repository.get("active") != null)
    }

    @Test fun capacityRejectsNewWorkWhenAllSnapshotsAreActive() {
        val repository = TaskSnapshotRepository(MemoryStore(), maxSnapshots = 1)
        repository.initialize()
        var active = snapshot("active")
        repository.put(active)
        active = advance(repository, active, TaskState.VALIDATING, TaskExecutionOutcome.NONE, 101L)
        advance(repository, active, TaskState.RUNNING, TaskExecutionOutcome.NONE, 102L, 102L)
        assertThrows(IllegalStateException::class.java) { repository.put(snapshot("new")) }
        assertFalse(repository.get("active") == null)
        assertNull(repository.get("new"))
    }

    @Test fun capacityMayEvictOnlyUnstartedProposedSnapshotsAsWellAsTerminalHistory() {
        val repository = TaskSnapshotRepository(MemoryStore(), maxSnapshots = 1)
        repository.initialize()
        repository.put(snapshot("orphan-proposed"))
        repository.put(snapshot("new-proposed"))
        assertNull(repository.get("orphan-proposed"))
        assertEquals(TaskState.PROPOSED, repository.get("new-proposed")?.state)
    }

    @Test fun capacityEvictionUsesInsertionOrderToMatchTaskOrchestrator() {
        val repository = TaskSnapshotRepository(MemoryStore(), maxSnapshots = 2)
        repository.initialize()
        // Deliberately make the later-inserted task look older by timestamp.
        insertCancelled(repository, "first-inserted", 300L)
        insertCancelled(repository, "second-inserted", 100L)

        repository.put(snapshot("new-proposed", created = 400L))

        assertNull(repository.get("first-inserted"))
        assertTrue(repository.get("second-inserted") != null)
        assertEquals(TaskState.PROPOSED, repository.get("new-proposed")?.state)
    }

    @Test fun repeatedInitializeDoesNotRecoverTheSameTaskTwice() {
        val store = MemoryStore(listOf(snapshot("running", TaskState.RUNNING, dispatchAt = 100L)))
        val repository = TaskSnapshotRepository(store, nowMillis = { 300L })
        repository.initialize()
        val revision = repository.get("running")!!.revision
        repository.initialize()
        assertEquals(revision, repository.get("running")!!.revision)
    }

    @Test fun invalidPersistedSnapshotFailsClosedDuringInitialization() {
        val invalid = snapshot("bad", TaskState.SUCCEEDED, TaskExecutionOutcome.NONE)
        val repository = TaskSnapshotRepository(MemoryStore(listOf(invalid)))
        assertThrows(IllegalArgumentException::class.java) { repository.initialize() }
        assertThrows(IllegalStateException::class.java) { repository.all() }
    }    
    @Test fun loadFailureKeepsRepositoryUnavailableAndNeverTreatsHistoryAsEmpty() {
        val original = snapshot("preserved", TaskState.RUNNING, dispatchAt = 100L)
        val store = object : TaskSnapshotStore {
            override fun load(): List<TaskRecoverySnapshot> {
                throw IllegalArgumentException("corrupt snapshot payload")
            }
            override fun save(snapshots: List<TaskRecoverySnapshot>) {
                throw AssertionError("must not overwrite data after a failed load")
            }
        }
        val repository = TaskSnapshotRepository(store, nowMillis = { 300L })
        assertThrows(IllegalArgumentException::class.java) { repository.initialize() }
        assertThrows(IllegalStateException::class.java) { repository.all() }
        assertThrows(IllegalStateException::class.java) { repository.put(original.copy(
            state = TaskState.PROPOSED, outcome = TaskExecutionOutcome.NONE,
            revision = 0L, updatedAtMillis = original.createdAtMillis,
            dispatchStartedAtMillis = null
        )) }
    }

}
