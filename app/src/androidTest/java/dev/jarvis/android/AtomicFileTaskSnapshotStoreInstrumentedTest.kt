package dev.jarvis.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import android.util.AtomicFile
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
}
