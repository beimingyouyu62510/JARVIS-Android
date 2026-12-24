package dev.jarvis.android

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import android.util.AtomicFile
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AtomicFileTaskSnapshotStoreInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val directory = File(context.cacheDir, "jarvis-atomic-file-instrumented").apply {
        deleteRecursively()
        mkdirs()
    }
    private val file = File(directory, "snapshots.v1")
    private val store = AtomicFileTaskSnapshotStore(file)

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    private fun snapshot(id: String) = TaskRecoverySnapshot(
        taskId = id,
        capabilityId = "device.report",
        state = TaskState.PROPOSED,
        outcome = TaskExecutionOutcome.NONE,
        revision = 0L,
        createdAtMillis = 100L,
        updatedAtMillis = 100L
    )

    @Test
    fun atomicFileStoreRoundTripsSnapshotOnAndroid() {
        val expected = listOf(snapshot("task-atomic-1"))
        store.save(expected)
        assertEquals(expected, store.load())
    }

    @Test
    fun interruptedAtomicFileWriteRestoresPreviousSnapshot() {
        val previous = listOf(snapshot("task-before-interruption"))
        store.save(previous)

        val atomicFile = AtomicFile(file)
        val interrupted = atomicFile.startWrite()
        interrupted.write("partial-corrupt-payload".toByteArray(Charsets.UTF_8))
        atomicFile.failWrite(interrupted)

        assertEquals(previous, store.load())
    }

    @Test
    fun corruptSnapshotIsRejectedWithoutOverwritingOriginalBytes() {
        val corrupt = "not-a-jarvis-snapshot".toByteArray(Charsets.UTF_8)
        file.writeBytes(corrupt)

        try {
            store.load()
            fail("Corrupt snapshot must not be treated as empty history")
        } catch (_: IllegalArgumentException) {
            // Expected: corruption is surfaced to the caller.
        }

        assertArrayEquals(corrupt, file.readBytes())
    }

    @Test
    fun atomicFileRecoveryAfterRuntimeRecreationNeverReplaysPossiblyDispatchedWork() {
        val firstRuntimeRepository = TaskSnapshotRepository(store, nowMillis = { 100L })
        firstRuntimeRepository.initialize()

        var proposed = snapshot("task-before-dispatch")
        firstRuntimeRepository.put(proposed)
        proposed = proposed.copy(
            state = TaskState.VALIDATING,
            revision = 1L,
            updatedAtMillis = 101L
        )
        firstRuntimeRepository.put(proposed)

        var running = snapshot("task-maybe-dispatched")
        firstRuntimeRepository.put(running)
        running = running.copy(
            state = TaskState.VALIDATING,
            revision = 1L,
            updatedAtMillis = 101L
        )
        firstRuntimeRepository.put(running)
        running = running.copy(
            state = TaskState.RUNNING,
            revision = 2L,
            updatedAtMillis = 102L,
            dispatchStartedAtMillis = 102L
        )
        firstRuntimeRepository.put(running)

        // A new repository instance models a fresh process runtime reading the
        // same app-private AtomicFile after the old runtime is gone.
        val restartedRepository = TaskSnapshotRepository(
            AtomicFileTaskSnapshotStore(file),
            nowMillis = { 200L }
        )
        val recovered = restartedRepository.initialize().associateBy { it.snapshot.taskId }

        assertEquals(
            TaskRecoveryDisposition.CANCELLED_BEFORE_DISPATCH,
            recovered["task-before-dispatch"]?.disposition
        )
        assertEquals(
            TaskState.CANCELLED,
            restartedRepository.get("task-before-dispatch")?.state
        )
        assertEquals(
            TaskRecoveryDisposition.REQUIRES_ATTENTION,
            recovered["task-maybe-dispatched"]?.disposition
        )
        assertEquals(
            TaskState.NEEDS_ATTENTION,
            restartedRepository.get("task-maybe-dispatched")?.state
        )
        assertEquals(
            TaskExecutionOutcome.NEEDS_ATTENTION,
            restartedRepository.get("task-maybe-dispatched")?.outcome
        )
    }


    @Test
    fun taskRuntimeFailsClosedOnCorruptAtomicFileWithoutReplacingIt() {
        val isolatedFiles = File(directory, "runtime-files").apply { mkdirs() }
        val snapshotFile = File(isolatedFiles, "task-recovery/snapshots.v1").apply {
            parentFile?.mkdirs()
        }
        val corrupt = "corrupt-task-history-must-survive".toByteArray(Charsets.UTF_8)
        snapshotFile.writeBytes(corrupt)

        val isolatedContext = object : ContextWrapper(context) {
            override fun getFilesDir(): File = isolatedFiles
        }
        val runtime = TaskRuntime(isolatedContext)
        try {
            assertFalse(runtime.snapshotStorageReady)
            assertEquals("IllegalArgumentException", runtime.snapshotStorageFailure)
            assertArrayEquals(corrupt, snapshotFile.readBytes())
            try {
                runtime.snapshotRepository.all()
                fail("A runtime with corrupt history must not expose an empty repository")
            } catch (_: IllegalStateException) {
                // Expected: failed initialization leaves the repository unavailable.
            }
        } finally {
            runtime.worker.shutdownNow()
        }
    }

}
