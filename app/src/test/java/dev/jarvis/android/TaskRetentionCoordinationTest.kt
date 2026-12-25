package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exercises the coordination contract between authoritative task snapshots and
 * secondary recovery-review metadata without changing either retention policy.
 */
class TaskRetentionCoordinationTest {
    private class SnapshotMemoryStore : TaskSnapshotStore {
        var records = emptyList<TaskRecoverySnapshot>()
        override fun load(): List<TaskRecoverySnapshot> = records.toList()
        override fun save(snapshots: List<TaskRecoverySnapshot>) {
            records = snapshots.toList()
        }
    }

    private class ReviewMemoryStore : RecoveryReviewStore {
        var records = emptyList<RecoveryReviewRecord>()
        override fun load(): List<RecoveryReviewRecord> = records.toList()
        override fun save(records: List<RecoveryReviewRecord>) {
            this.records = records.toList()
        }
    }

    @Test
    fun fullReviewAndSnapshotCapacityFailClosedWithoutPartialTaskCreationOrHistoryLoss() {
        val snapshotStore = SnapshotMemoryStore()
        val reviewStore = ReviewMemoryStore()
        var now = 100L
        val reviewRepository = RecoveryReviewRepository(reviewStore, maxRecords = 1)
        val snapshotRepository = TaskSnapshotRepository(
            store = snapshotStore,
            nowMillis = { now++ },
            maxSnapshots = 2,
            protectedSnapshotTaskIds = { reviewRepository.retainedTaskIdsOrNull() }
        )
        snapshotRepository.initialize()
        reviewRepository.initialize(emptySet())
        val lifecycle = TaskLifecycleCoordinator(
            orchestrator = TaskOrchestrator(maxRetainedTasks = 2),
            nowMillis = { now++ },
            repository = snapshotRepository
        )

        fun createNeedsAttentionTask(): String {
            val proposed = lifecycle.createForAuthorization("app.launch")
            val running = lifecycle.beginAuthorizedExecution(proposed.taskId)
            lifecycle.recordDispatched(proposed.taskId)
            lifecycle.recordVerification(
                proposed.taskId,
                running.executionIdentity!!,
                TaskVerificationResult.NEEDS_ATTENTION
            )
            return proposed.taskId
        }

        val reviewedTaskId = createNeedsAttentionTask()
        reviewRepository.registerKnownTask(reviewedTaskId)
        reviewRepository.put(
            reviewedTaskId,
            RecoveryReviewState.USER_REPORTED_COMPLETED,
            now++
        )
        lifecycle.cancel(reviewedTaskId)

        val unresolvedTaskId = createNeedsAttentionTask()
        reviewRepository.registerKnownTask(unresolvedTaskId)
        val unresolvedBeforeFailedReview = snapshotRepository.get(unresolvedTaskId)
        val snapshotsBeforeCapacityFailure = snapshotRepository.all()
        val reviewsBeforeCapacityFailure = reviewRepository.all()

        // The review store is full. A failed annotation must not mutate either store.
        assertThrows(IllegalStateException::class.java) {
            reviewRepository.put(
                unresolvedTaskId,
                RecoveryReviewState.REVIEWED_UNRESOLVED,
                now++
            )
        }
        assertEquals(unresolvedBeforeFailedReview, snapshotRepository.get(unresolvedTaskId))
        assertEquals(snapshotsBeforeCapacityFailure, snapshotRepository.all())
        assertEquals(reviewsBeforeCapacityFailure, reviewRepository.all())
        assertEquals(reviewedTaskId, reviewStore.records.single().taskId)

        // One terminal snapshot is protected by review metadata; the other is active
        // NEEDS_ATTENTION. There is no safe eviction candidate, so creation fails
        // before the in-memory orchestrator can publish a partial task.
        val rejectedTaskId = "task-${now}-3"
        assertThrows(IllegalStateException::class.java) {
            lifecycle.createForAuthorization("app.launch")
        }
        assertEquals(snapshotsBeforeCapacityFailure, snapshotRepository.all())
        assertEquals(snapshotsBeforeCapacityFailure, snapshotStore.records)
        assertEquals(reviewsBeforeCapacityFailure, reviewRepository.all())
        assertNull(lifecycle.get(rejectedTaskId))
        assertTrue(snapshotRepository.all().any { it.taskId == reviewedTaskId && it.state == TaskState.CANCELLED })
        assertTrue(snapshotRepository.all().any { it.taskId == unresolvedTaskId && it.state == TaskState.NEEDS_ATTENTION })

        // Reopening both repositories preserves the authoritative task states and
        // the review reference; no history is silently pruned during recovery.
        val reopenedSnapshots = TaskSnapshotRepository(
            store = snapshotStore,
            nowMillis = { now + 100L },
            maxSnapshots = 2,
            protectedSnapshotTaskIds = { null }
        )
        reopenedSnapshots.initialize()
        val reopenedReviews = RecoveryReviewRepository(reviewStore, maxRecords = 1)
        reopenedReviews.initialize(reopenedSnapshots.all().mapTo(linkedSetOf()) { it.taskId })

        assertEquals(
            snapshotsBeforeCapacityFailure.map { it.taskId }.toSet(),
            reopenedSnapshots.all().map { it.taskId }.toSet()
        )
        assertEquals(TaskState.CANCELLED, reopenedSnapshots.get(reviewedTaskId)?.state)
        assertEquals(TaskState.NEEDS_ATTENTION, reopenedSnapshots.get(unresolvedTaskId)?.state)
        assertEquals(
            RecoveryReviewState.USER_REPORTED_COMPLETED,
            reopenedReviews.get(reviewedTaskId)
        )
        assertEquals(setOf(reviewedTaskId), reopenedReviews.retainedTaskIdsOrNull())
    }
}
