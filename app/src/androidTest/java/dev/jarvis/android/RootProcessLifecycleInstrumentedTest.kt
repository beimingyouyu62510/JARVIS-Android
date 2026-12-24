package dev.jarvis.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.IOException
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class RootProcessLifecycleInstrumentedTest {
    @Test(timeout = 5_000)
    fun terminatesAnActualAndroidProcessWithinBoundedWait() {
        val process = startDirectSleepProcess()
        try {
            assertTrue(process.isAlive)
            assertTrue(RootProcessLifecycle.terminate(process, 250, 1_000))
            assertFalse(process.isAlive)
        } finally {
            if (process.isAlive) {
                process.destroyForcibly()
                process.waitFor(1, TimeUnit.SECONDS)
            }
        }
    }

    @Test(timeout = 5_000)
    fun closesARealProcessOutputPipeAndJoinsItsReader() {
        val process = startDirectSleepProcess()
        val readerFailure = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)
        val reader = Thread {
            try {
                process.inputStream.use { stream ->
                    while (stream.read() != -1) {
                        // Drain until the process exits or the pipe is closed.
                    }
                }
            } catch (failure: IOException) {
                // Closing a pipe while reading may surface an IOException; termination still
                // requires the reader thread to stop within the bounded join.
            } catch (failure: Throwable) {
                readerFailure.set(failure)
            }
        }.apply {
            name = "jarvis-instrumented-process-reader"
            isDaemon = true
            start()
        }

        try {
            assertTrue(RootProcessLifecycle.terminate(process, 250, 1_000))
            assertTrue(RootProcessLifecycle.closeOutputReader(process, reader, 1_000))
            assertFalse(reader.isAlive)
            assertTrue("Unexpected reader failure: ${readerFailure.get()}", readerFailure.get() == null)
        } finally {
            if (process.isAlive) {
                process.destroyForcibly()
                process.waitFor(1, TimeUnit.SECONDS)
            }
            process.inputStream.close()
            reader.join(1_000)
        }
    }

    private fun startDirectSleepProcess() =
        ProcessBuilder(
            "/system/bin/sh",
            "-c",
            "exec /system/bin/toybox sleep 30"
        ).start()
}
