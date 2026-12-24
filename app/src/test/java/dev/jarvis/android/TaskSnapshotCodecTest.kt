package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.charset.StandardCharsets

class TaskSnapshotCodecTest {
    private fun snapshot(
        taskId: String = "task-123",
        state: TaskState = TaskState.RUNNING,
        outcome: TaskExecutionOutcome = TaskExecutionOutcome.NONE,
        dispatchAt: Long? = 150L
    ) = TaskRecoverySnapshot(
        taskId = taskId, capabilityId = "device.report", state = state, outcome = outcome,
        revision = 7L, createdAtMillis = 100L, updatedAtMillis = 200L,
        dispatchStartedAtMillis = dispatchAt
    )

    @Test fun roundTripsMetadataIncludingUnicodeIdentifiers() {
        val original = listOf(
            snapshot(taskId = "任务-α"),
            snapshot("terminal", TaskState.SUCCEEDED, TaskExecutionOutcome.VERIFIED, 150L)
        )
        assertEquals(original, TaskSnapshotCodec.decode(TaskSnapshotCodec.encode(original)))
    }

    @Test fun emptyHistoryRoundTrips() {
        assertEquals(emptyList<TaskRecoverySnapshot>(), TaskSnapshotCodec.decode(TaskSnapshotCodec.encode(emptyList())))
    }

    @Test fun rejectsDuplicateTaskIds() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.encode(listOf(snapshot(), snapshot()))
        }
    }

    @Test fun rejectsUnsupportedVersionAndMalformedHeader() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode("JARVIS_TASK_SNAPSHOT\t2\t0\n".toByteArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode("not-a-snapshot\n".toByteArray())
        }
    }

    @Test fun rejectsCountMismatchUnknownEnumsAndInvalidIdentifiers() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode("JARVIS_TASK_SNAPSHOT\t1\t1\n".toByteArray())
        }
        val encoded = String(TaskSnapshotCodec.encode(listOf(snapshot())), StandardCharsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode(encoded.replace("RUNNING", "UNKNOWN").toByteArray())
        }
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode(encoded.replace("ZGV2aWNlLnJlcG9ydA", "***").toByteArray())
        }
    }

    @Test fun rejectsOversizedPayload() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode(ByteArray(TaskSnapshotCodec.MAX_ENCODED_BYTES + 1))
        }
    }

    @Test fun rejectsMalformedUtf8InsteadOfSilentlyReplacingBytes() {
        val valid = TaskSnapshotCodec.encode(listOf(snapshot()))
        val malformed = valid.copyOf(valid.size + 1).also { it[it.lastIndex] = 0xC3.toByte() }
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode(malformed)
        }
    }

    @Test fun rejectsRunningWithoutDispatchBoundaryEvidence() {
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.encode(listOf(snapshot(dispatchAt = null)))
        }
    }

    @Test fun rejectsInconsistentStateAndOutcomeDuringEncoding() {
        val inconsistent = snapshot(
            state = TaskState.SUCCEEDED,
            outcome = TaskExecutionOutcome.DISPATCHED
        )
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.encode(listOf(inconsistent))
        }
    }

    @Test fun rejectsInvalidRevisionAndTimestampMetadata() {
        val invalid = "JARVIS_TASK_SNAPSHOT\t1\t1\n" +
            "dGFzaw\tZGV2aWNlLnJlcG9ydA\tRUNNING\tNONE\t-1\t100\t200\t-\n"
        assertThrows(IllegalArgumentException::class.java) {
            TaskSnapshotCodec.decode(invalid.toByteArray())
        }
    }
}
