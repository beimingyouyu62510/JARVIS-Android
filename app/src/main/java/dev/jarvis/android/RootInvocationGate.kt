package dev.jarvis.android

import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Single-owner gate for Root process invocations. Cancellation and process references belong to
 * one invocation, so a late cleanup from an old call cannot clear or cancel a newer call.
 */
internal class RootInvocationGate {
    internal class Invocation {
        private val cancelled = AtomicBoolean(false)
        private val process = AtomicReference<Process?>(null)

        fun isCancellationRequested(): Boolean = cancelled.get()

        fun attachProcess(value: Process) {
            process.set(value)
            if (cancelled.get()) value.destroy()
        }

        fun detachProcess(value: Process) {
            process.compareAndSet(value, null)
        }

        internal fun cancel() {
            cancelled.set(true)
            process.get()?.destroy()
        }
    }

    private val active = AtomicReference<Invocation?>(null)

    fun tryAcquire(): Invocation? {
        val invocation = Invocation()
        return if (active.compareAndSet(null, invocation)) invocation else null
    }

    fun release(invocation: Invocation): Boolean = active.compareAndSet(invocation, null)

    fun cancelActive(): Boolean {
        val invocation = active.get() ?: return false
        invocation.cancel()
        return true
    }
}
