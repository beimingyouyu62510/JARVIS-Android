package dev.jarvis.android

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RootProcessLifecycleTest {
    @Test fun gracefulTerminationDoesNotEscalate() {
        val process = FakeProcess(gracefulExit = true)
        assertTrue(RootProcessLifecycle.terminate(process, 10, 10))
        assertTrue(process.destroyCalled)
        assertFalse(process.destroyForciblyCalled)
    }

    @Test fun unresponsiveProcessEscalatesToForcibleTermination() {
        val process = FakeProcess(gracefulExit = false, forcibleExit = true)
        assertTrue(RootProcessLifecycle.terminate(process, 0, 10))
        assertTrue(process.destroyCalled)
        assertTrue(process.destroyForciblyCalled)
    }

    @Test fun reportsWhenProcessSurvivesBothWaitWindows() {
        val process = FakeProcess(gracefulExit = false, forcibleExit = false)
        assertFalse(RootProcessLifecycle.terminate(process, 0, 0))
        assertTrue(process.destroyForciblyCalled)
    }

    @Test fun alreadyExitedProcessIsLeftAlone() {
        val process = FakeProcess(initiallyAlive = false)
        assertTrue(RootProcessLifecycle.terminate(process))
        assertFalse(process.destroyCalled)
    }

    @Test fun closesPipeAndWaitsForReaderToExit() {
        val process = FakeProcess()
        val readerReleased = java.util.concurrent.CountDownLatch(1)
        process.input = object : InputStream() {
            override fun read(): Int = -1
            override fun close() { readerReleased.countDown() }
        }
        val reader = Thread {
            try {
                readerReleased.await(1, TimeUnit.SECONDS)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
        reader.start()
        assertTrue(RootProcessLifecycle.closeOutputReader(process, reader, 500))
        assertFalse(reader.isAlive)
    }

    @Test(timeout = 2_000)
    fun reportsReaderThatDoesNotExitWithinBoundedJoin() {
        val process = FakeProcess()
        val release = java.util.concurrent.CountDownLatch(1)
        process.input = object : InputStream() {
            override fun read(): Int = -1
            override fun close() = Unit
        }
        val reader = Thread { release.await() }
        reader.isDaemon = true
        reader.start()
        assertFalse(RootProcessLifecycle.closeOutputReader(process, reader, 0))
        release.countDown()
        reader.join(500)
        assertFalse(reader.isAlive)
    }

    private class FakeProcess(
        private val initiallyAlive: Boolean = true,
        private val gracefulExit: Boolean = true,
        private val forcibleExit: Boolean = true
    ) : Process() {
        private var alive = initiallyAlive
        var destroyCalled = false
        var destroyForciblyCalled = false
        var input: InputStream = ByteArrayInputStream(byteArrayOf())

        override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
        override fun getInputStream(): InputStream = input
        override fun getErrorStream(): InputStream = ByteArrayInputStream(byteArrayOf())
        override fun waitFor(): Int { alive = false; return 0 }
        override fun exitValue(): Int = if (alive) throw IllegalThreadStateException() else 0
        override fun destroy() {
            destroyCalled = true
            if (gracefulExit) alive = false
        }
        override fun destroyForcibly(): Process {
            destroyForciblyCalled = true
            if (forcibleExit) alive = false
            return this
        }
        override fun isAlive(): Boolean = alive
        override fun waitFor(timeout: Long, unit: TimeUnit): Boolean {
            if (!alive) return true
            if (destroyForciblyCalled && forcibleExit) alive = false
            else if (destroyCalled && gracefulExit) alive = false
            return !alive
        }
    }
}
