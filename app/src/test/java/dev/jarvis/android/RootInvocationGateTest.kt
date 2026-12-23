package dev.jarvis.android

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
}
