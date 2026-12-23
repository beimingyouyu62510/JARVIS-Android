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
        revision: Long = 0L,
        updated: Long = 100L
    ) = TaskRecoverySnapshot(
        taskId = id,
        capabilityId = "device.report",
        state = state,
        outcome = TaskExecutionOutcome.NONE,
        revision = revision,
        createdAtMillis = 100L,
        updatedAtMillis = updated
    )

    @Test fun requiresInitializationBeforeReadsOrWrites() {
        val repository = TaskSnapshotRepository(MemoryStore())
        assertThrows(IllegalStateException::class.java) { repository.all() }
        assertThrows(IllegalStateException::class.java) { repository.put(snapshot("task-1")) }
    }

    @Test fun startupRecoveryIsPersistedBeforeItBecomesVisible() {
        val store = MemoryStore(listOf(snapshot("running", TaskState.RUNNING)))
        val repository = TaskSnapshotRepository(store, nowMillis = { 300L })

        val recovered = repository.initialize()

        assertEquals(TaskState.NEEDS_ATTENTION, recovered.single().snapshot.state)
        assertEquals(TaskState.NEEDS_ATTENTION, store.records.single().state)
        assertEquals(store.records, repository.all())
        assertEquals(1L, store.records.single().revision)
    }

    @Test fun failedRecoveryWriteLeavesRepositoryUninitialized() {
        val store = MemoryStore(listOf(snapshot("running", TaskState.RUNNING)))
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

        assertThrows(IllegalStateException::class.java) {
            repository.put(snapshot("task-1"))
        }
        assertTrue(repository.all().isEmpty())
        assertTrue(store.records.isEmpty())
    }

    @Test fun taskUpdatesRequireStableIdentityAndMonotonicRevision() {
        val repository = TaskSnapshotRepository(MemoryStore())
        repository.initialize()
        repository.put(snapshot("task-1"))
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("task-1", TaskState.VALIDATING, revision = 2L, updated = 200L))
        }
        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("task-1", TaskState.VALIDATING, revision = 1L, updated = 90L))
        }
        assertEquals(TaskState.PROPOSED, repository.get("task-1")?.state)
    }

    @Test fun capacityEvictsOnlyOldestTerminalTask() {
        val store = MemoryStore()
        val repository = TaskSnapshotRepository(store, maxSnapshots = 2)
        repository.initialize()
        repository.put(snapshot("done-1", TaskState.SUCCEEDED))
        repository.put(snapshot("active", TaskState.RUNNING))
        repository.put(snapshot("done-2", TaskState.CANCELLED, updated = 200L))

        assertNull(repository.get("done-1"))
        assertTrue(repository.get("active") != null)
        assertTrue(repository.get("done-2") != null)
    }

    @Test fun capacityRejectsNewWorkWhenAllSnapshotsAreActive() {
        val repository = TaskSnapshotRepository(MemoryStore(), maxSnapshots = 1)
        repository.initialize()
        repository.put(snapshot("active", TaskState.RUNNING))

        assertThrows(IllegalArgumentException::class.java) {
            repository.put(snapshot("new"))
        }
        assertFalse(repository.get("active") == null)
        assertNull(repository.get("new"))
    }

    @Test fun repeatedInitializeDoesNotRecoverTheSameTaskTwice() {
        val store = MemoryStore(listOf(snapshot("running", TaskState.RUNNING)))
        val repository = TaskSnapshotRepository(store, nowMillis = { 300L })
        repository.initialize()
        val revision = repository.get("running")!!.revision

        repository.initialize()

        assertEquals(revision, repository.get("running")!!.revision)
    }
}
