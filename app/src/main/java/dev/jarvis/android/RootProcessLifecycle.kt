package dev.jarvis.android

import java.util.concurrent.TimeUnit

/**
 * Bounded cleanup for the directly-owned Process and its output reader.
 *
 * This deliberately makes no claim about descendants created by a shell or su implementation.
 */
internal object RootProcessLifecycle {
    fun terminate(
        process: Process,
        gracefulWaitMillis: Long = 1_000,
        forcibleWaitMillis: Long = 1_000
    ): Boolean {
        if (!process.isAlive) return true
        return try {
            process.destroy()
            if (process.waitFor(gracefulWaitMillis.coerceAtLeast(0), TimeUnit.MILLISECONDS)) {
                true
            } else {
                process.destroyForcibly()
                process.waitFor(forcibleWaitMillis.coerceAtLeast(0), TimeUnit.MILLISECONDS)
            }
        } catch (_: InterruptedException) {
            forceAndRestoreInterrupt(process)
            false
        } catch (_: Exception) {
            try {
                process.destroyForcibly()
            } catch (_: Exception) {
                // The caller receives false unless the process has actually exited.
            }
            !process.isAlive
        }
    }

    fun closeOutputReader(
        process: Process,
        reader: Thread?,
        joinMillis: Long = 500
    ): Boolean {
        try {
            process.inputStream.close()
        } catch (_: Exception) {
            // Closing the pipe is best-effort; the reader's liveness is reported below.
        }
        if (reader == null) return true
        return try {
            // Thread.join(0) means wait forever, not "do not wait".
            // Treat zero as an immediate liveness check to preserve bounded cleanup.
            val boundedWaitMillis = joinMillis.coerceAtLeast(0)
            if (boundedWaitMillis > 0) reader.join(boundedWaitMillis)
            !reader.isAlive
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
    }

    private fun forceAndRestoreInterrupt(process: Process) {
        try {
            process.destroyForcibly()
        } catch (_: Exception) {
            // The caller receives false unless the process has actually exited.
        } finally {
            Thread.currentThread().interrupt()
        }
    }
}
