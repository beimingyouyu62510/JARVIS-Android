package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class RecoveryReviewRepositoryTest {
    private class MemoryStore(initial: List<RecoveryReviewRecord> = emptyList()) : RecoveryReviewStore {
        var records = initial
        var failWrites = false
        override fun load(): List<RecoveryReviewRecord> = records.toList()
        override fun save(records: List<RecoveryReviewRecord>) {
            if (failWrites) throw IllegalStateException("simulated review storage failure")
            this.records = records.toList()
        }
    }

    @Test
    fun emptyReviewHistoryAndDefaultState() {
        val repository = RecoveryReviewRepository(MemoryStore())
        repository.initialize(setOf("task-1"))
        assertTrue(repository.all().isEmpty())
        assertEquals(RecoveryReviewState.NOT_REVIEWED, repository.get("task-1"))
    }

    @Test
    fun newlyUnresolvedTaskCanBeRegisteredAfterRepositoryInitialization() {
        val repository = RecoveryReviewRepository(MemoryStore())
        repository.initialize(setOf("recovered-task"))
        repository.registerKnownTask("current-session-task")
        assertEquals(RecoveryReviewState.NOT_REVIEWED, repository.get("current-session-task"))
        repository.put("current-session-task", RecoveryReviewState.USER_REPORTED_COMPLETED, 50L)
        assertEquals(RecoveryReviewState.USER_REPORTED_COMPLETED, repository.get("current-session-task"))
    }

    @Test
    fun codecRoundTripsAllReviewStatesAndUnicodeTaskIds() {
        val records = RecoveryReviewState.entries.mapIndexed { index, state ->
            RecoveryReviewRecord("任务-$index", state, 100L + index)
        }
        assertEquals(records, RecoveryReviewCodec.decode(RecoveryReviewCodec.encode(records)))
    }

    @Test
    fun codecRejectsDuplicateIdsUnsupportedVersionAndMalformedRows() {
        val duplicate = listOf(
            RecoveryReviewRecord("task-1", RecoveryReviewState.REVIEWED_UNRESOLVED, 1L),
            RecoveryReviewRecord("task-1", RecoveryReviewState.USER_REPORTED_COMPLETED, 2L)
        )
        assertThrows(IllegalArgumentException::class.java) { RecoveryReviewCodec.encode(duplicate) }
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryReviewCodec.decode("JARVIS_RECOVERY_REVIEW\t2\t0\n".toByteArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryReviewCodec.decode("JARVIS_RECOVERY_REVIEW\t1\t1\nbad\n".toByteArray())
        }
    }

    @Test
    fun codecRejectsUnknownStatesNegativeTimestampsAndMalformedUtf8() {
        val valid = String(
            RecoveryReviewCodec.encode(
                listOf(RecoveryReviewRecord("task-1", RecoveryReviewState.REVIEWED_UNRESOLVED, 5L))
            ),
            StandardCharsets.UTF_8
        )
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryReviewCodec.decode(valid.replace("REVIEWED_UNRESOLVED", "VERIFIED").toByteArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryReviewCodec.decode(valid.replace("\t5\n", "\t-1\n").toByteArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            RecoveryReviewCodec.decode(byteArrayOf(0xC3.toByte(), 0x28))
        }
    }

    @Test
    fun unknownTaskReferencesFailClosedDuringInitialization() {
        val store = MemoryStore(
            listOf(RecoveryReviewRecord("orphan-task", RecoveryReviewState.REVIEWED_UNRESOLVED, 10L))
        )
        val repository = RecoveryReviewRepository(store)
        assertThrows(IllegalArgumentException::class.java) { repository.initialize(setOf("known-task")) }
        assertThrows(IllegalStateException::class.java) { repository.all() }
        assertEquals(1, store.records.size)
    }

    @Test
    fun terminalTaskCanRemainAValidReferenceForPersistedReviewMetadata() {
        val store = MemoryStore()
        val first = RecoveryReviewRepository(store)
        first.initialize(setOf("terminal-task"))
        first.put("terminal-task", RecoveryReviewState.USER_REPORTED_COMPLETED, 40L)

        val reopened = RecoveryReviewRepository(store)
        reopened.initialize(setOf("terminal-task"))

        assertEquals(
            RecoveryReviewState.USER_REPORTED_COMPLETED,
            reopened.get("terminal-task")
        )
        assertEquals(setOf("terminal-task"), reopened.retainedTaskIdsOrNull())
    }

    @Test
    fun unavailableReviewRepositoryReturnsNullRetentionProtection() {
        val repository = RecoveryReviewRepository(MemoryStore())
        assertEquals(null, repository.retainedTaskIdsOrNull())
    }

    @Test
    fun failedWriteDoesNotPublishReviewState() {
        val store = MemoryStore()
        val repository = RecoveryReviewRepository(store)
        repository.initialize(setOf("task-1"))
        store.failWrites = true
        assertThrows(IllegalStateException::class.java) {
            repository.put("task-1", RecoveryReviewState.USER_REPORTED_COMPLETED, 20L)
        }
        assertEquals(RecoveryReviewState.NOT_REVIEWED, repository.get("task-1"))
        assertTrue(store.records.isEmpty())
    }

    @Test
    fun reviewUpdatesNeverChangeExecutionSnapshots() {
        val execution = TaskRecoverySnapshot(
            taskId = "task-1",
            capabilityId = "device.report",
            state = TaskState.NEEDS_ATTENTION,
            outcome = TaskExecutionOutcome.NEEDS_ATTENTION,
            revision = 4L,
            createdAtMillis = 10L,
            updatedAtMillis = 20L,
            dispatchStartedAtMillis = 15L
        )
        val before = execution.copy()
        val repository = RecoveryReviewRepository(MemoryStore())
        repository.initialize(setOf(execution.taskId))
        repository.put(execution.taskId, RecoveryReviewState.USER_REPORTED_COMPLETED, 30L)
        assertEquals(before, execution)
        assertEquals(TaskState.NEEDS_ATTENTION, execution.state)
        assertEquals(TaskExecutionOutcome.NEEDS_ATTENTION, execution.outcome)
        assertEquals(RecoveryReviewState.USER_REPORTED_COMPLETED, repository.get(execution.taskId))
    }

    @Test
    fun reviewHistoryIsBoundedAndNeverSilentlyEvicted() {
        val store = MemoryStore()
        val repository = RecoveryReviewRepository(store, maxRecords = 2)
        repository.initialize(setOf("task-1", "task-2", "task-3"))
        repository.put("task-1", RecoveryReviewState.REVIEWED_UNRESOLVED, 1L)
        repository.put("task-2", RecoveryReviewState.USER_REPORTED_NOT_COMPLETED, 2L)
        assertThrows(IllegalStateException::class.java) {
            repository.put("task-3", RecoveryReviewState.REVIEWED_UNRESOLVED, 3L)
        }
        assertEquals(setOf("task-1", "task-2"), repository.all().map { it.taskId }.toSet())
    }

    @Test
    fun taskReferencesAndTimestampsAreValidatedOnUpdates() {
        val repository = RecoveryReviewRepository(MemoryStore())
        repository.initialize(setOf("task-1"))
        assertThrows(IllegalArgumentException::class.java) {
            repository.put("unknown", RecoveryReviewState.REVIEWED_UNRESOLVED, 1L)
        }
        repository.put("task-1", RecoveryReviewState.REVIEWED_UNRESOLVED, 10L)
        assertThrows(IllegalArgumentException::class.java) {
            repository.put("task-1", RecoveryReviewState.USER_REPORTED_COMPLETED, 9L)
        }
        assertEquals(RecoveryReviewState.REVIEWED_UNRESOLVED, repository.get("task-1"))
    }
    @Test
    fun corruptReviewStoreFailsClosedWithoutChangingPrimaryHistoryAvailability() {
        val store = object : RecoveryReviewStore {
            override fun load(): List<RecoveryReviewRecord> {
                throw IllegalArgumentException("corrupt review bytes")
            }
            override fun save(records: List<RecoveryReviewRecord>) {
                throw AssertionError("corrupt store must not be overwritten")
            }
        }
        val review = RecoveryReviewRepository(store)
        val primarySnapshotStorageReady = true

        val result = initializeRecoveryReviewSafely(
            repository = review,
            knownTaskIds = setOf("attention-task"),
            primarySnapshotStorageReady = primarySnapshotStorageReady
        )

        assertTrue(primarySnapshotStorageReady)
        assertEquals(false, result.ready)
        assertEquals("IllegalArgumentException", result.failureType)
        assertThrows(IllegalStateException::class.java) { review.get("attention-task") }
    }

    @Test
    fun unavailablePrimaryHistoryPreventsReviewInitialization() {
        val store = object : RecoveryReviewStore {
            override fun load(): List<RecoveryReviewRecord> {
                throw AssertionError("review store must not be read without primary history")
            }
            override fun save(records: List<RecoveryReviewRecord>) {
                throw AssertionError("review store must not be written")
            }
        }
        val result = initializeRecoveryReviewSafely(
            repository = RecoveryReviewRepository(store),
            knownTaskIds = emptySet(),
            primarySnapshotStorageReady = false
        )

        assertEquals(false, result.ready)
        assertEquals("PrimaryTaskHistoryUnavailable", result.failureType)
    }

}
