package dev.jarvis.android

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RootInvocationGateTest {
    @Test fun rejectsOverlappingInvocations() {
        val gate = RootInvocationGate()
        val first = gate.tryAcquire()
        assertNotNull(first)
        assertNull(gate.tryAcquire())
        assertTrue(gate.release(first!!))
        val second = gate.tryAcquire()
        assertNotNull(second)
        assertTrue(gate.release(second!!))
    }

    @Test fun staleReleaseCannotClearNewInvocation() {
        val gate = RootInvocationGate()
        val first = gate.tryAcquire()!!
        assertTrue(gate.release(first))
        val second = gate.tryAcquire()!!
        assertFalse(gate.release(first))
        assertTrue(gate.cancelActive())
        assertTrue(second.isCancellationRequested())
        assertTrue(gate.release(second))
    }

    @Test fun cancellationBelongsOnlyToCurrentInvocation() {
        val gate = RootInvocationGate()
        val first = gate.tryAcquire()!!
        assertTrue(gate.cancelActive())
        assertTrue(first.isCancellationRequested())
        assertTrue(gate.release(first))

        val second = gate.tryAcquire()!!
        assertFalse(second.isCancellationRequested())
        assertTrue(gate.release(second))
        assertFalse(gate.cancelActive())
    }

    @Test fun cancellationBeforeProcessAttachmentTerminatesLateProcess() {
        val invocation = RootInvocationGate.Invocation()
        val process = TrackingProcess()

        invocation.cancel()
        invocation.attachProcess(process)

        assertTrue(invocation.isCancellationRequested())
        assertTrue(process.destroyCalled)
        assertFalse(process.isAlive)
    }

    @Test fun cancellationAfterProcessAttachmentTerminatesAttachedProcess() {
        val invocation = RootInvocationGate.Invocation()
        val process = TrackingProcess()

        invocation.attachProcess(process)
        invocation.cancel()

        assertTrue(invocation.isCancellationRequested())
        assertTrue(process.destroyCalled)
        assertFalse(process.isAlive)
    }

    @Test fun detachedProcessIsNotTouchedByLaterCancellation() {
        val invocation = RootInvocationGate.Invocation()
        val process = TrackingProcess()

        invocation.attachProcess(process)
        invocation.detachProcess(process)
        invocation.cancel()

        assertTrue(invocation.isCancellationRequested())
        assertFalse(process.destroyCalled)
        assertTrue(process.isAlive)
    }

    private class TrackingProcess : Process() {
        @Volatile private var alive = true
        @Volatile var destroyCalled = false

        override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
        override fun getInputStream(): InputStream = ByteArrayInputStream(byteArrayOf())
        override fun getErrorStream(): InputStream = ByteArrayInputStream(byteArrayOf())
        override fun waitFor(): Int {
            alive = false
            return 0
        }
        override fun exitValue(): Int {
            if (alive) throw IllegalThreadStateException("process is alive")
            return 0
        }
        override fun destroy() {
            destroyCalled = true
            alive = false
        }
        override fun destroyForcibly(): Process {
            destroy()
            return this
        }
        override fun isAlive(): Boolean = alive
        override fun waitFor(timeout: Long, unit: TimeUnit): Boolean = !alive
    }
}
