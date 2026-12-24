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
class AtomicFileRecoveryReviewStoreInstrumentedTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val directory = File(context.cacheDir, "jarvis-review-atomic-file").apply {
        deleteRecursively()
        mkdirs()
    }
    private val file = File(directory, "review.v1")
    private val store = AtomicFileRecoveryReviewStore(file)

    @After
    fun cleanUp() {
        directory.deleteRecursively()
    }

    @Test
    fun atomicFileStoreRoundTripsReviewRecords() {
        val expected = listOf(
            RecoveryReviewRecord("task-1", RecoveryReviewState.REVIEWED_UNRESOLVED, 100L),
            RecoveryReviewRecord("task-2", RecoveryReviewState.USER_REPORTED_COMPLETED, 200L)
        )
        store.save(expected)
        assertEquals(expected, store.load())
    }

    @Test
    fun interruptedAtomicFileWriteRestoresPreviousReviewRecords() {
        val previous = listOf(
            RecoveryReviewRecord("task-before-interruption", RecoveryReviewState.REVIEWED_UNRESOLVED, 100L)
        )
        store.save(previous)
        val atomicFile = AtomicFile(file)
        val interrupted = atomicFile.startWrite()
        interrupted.write("partial-corrupt-review".toByteArray(Charsets.UTF_8))
        atomicFile.failWrite(interrupted)
        assertEquals(previous, store.load())
    }

    @Test
    fun corruptReviewFileFailsClosedWithoutChangingOriginalBytes() {
        val corrupt = "not-a-review-file".toByteArray(Charsets.UTF_8)
        file.writeBytes(corrupt)
        try {
            store.load()
            fail("Corrupt review history must not be treated as empty")
        } catch (_: IllegalArgumentException) {
            // Expected: corruption remains visible to the caller.
        }
        assertArrayEquals(corrupt, file.readBytes())
    }
}
