package dev.jarvis.android

import java.io.Reader
import java.util.concurrent.atomic.AtomicReference

/**
 * Bounded, thread-safe Root output capture. Ordinary reader failures mark the output
 * incomplete; VM-fatal Errors are remembered and rethrown on the command thread.
 */
internal class RootOutputCapture(private val maxOutputChars: Int) {
    private val captured = StringBuilder()
    private val incomplete = java.util.concurrent.atomic.AtomicBoolean(false)
    private val readerFailure = AtomicReference<Throwable?>(null)

    init {
        require(maxOutputChars >= 0) { "Output limit must not be negative" }
    }

    fun read(reader: Reader) {
        try {
            reader.use { stream ->
                val buffer = CharArray(4096)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    synchronized(captured) {
                        val remaining = (maxOutputChars - captured.length).coerceAtLeast(0)
                        val accepted = minOf(count, remaining)
                        if (accepted > 0) captured.append(buffer, 0, accepted)
                        if (accepted < count) incomplete.set(true)
                    }
                }
            }
        } catch (failure: Exception) {
            readerFailure.compareAndSet(null, failure)
            incomplete.set(true)
        } catch (fatal: Error) {
            // Do not let an uncaught background-thread Error kill the process before the
            // command thread can clean up the child and rethrow the same fatal condition.
            readerFailure.compareAndSet(null, fatal)
            incomplete.set(true)
        }
    }

    fun output(): String = synchronized(captured) { captured.toString() }

    fun failure(): Throwable? = readerFailure.get()

    /**
     * Ordinary reader failures are execution failures, not merely a successful command
     * with truncated output. Fatal Errors are rethrown to the caller.
     */
    fun commandFailureResult(): RootCommandResult? {
        val failure = readerFailure.get() ?: return null
        if (failure is Error) throw failure
        return RootCommandResult.Failed("OutputReaderFailure", failure.javaClass.simpleName, output())
    }

    fun markIncomplete() { incomplete.set(true) }

    fun isIncomplete(): Boolean = incomplete.get() || readerFailure.get() != null

    /** Must be called on the command thread after the reader has been joined. */
    fun throwIfFatalError() {
        (readerFailure.get() as? Error)?.let { throw it }
    }
}
