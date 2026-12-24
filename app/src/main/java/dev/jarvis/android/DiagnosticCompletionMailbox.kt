package dev.jarvis.android

import java.lang.ref.WeakReference

/** Pending completion delivery survives Activity replacement without retaining Activities. */
internal class DiagnosticCompletionMailbox {
    private val lock = Any()
    private val listeners = mutableListOf<WeakReference<DiagnosticCompletionListener>>()
    private val pending = LinkedHashMap<String, DiagnosticCompletion>()

    fun addListener(listener: DiagnosticCompletionListener) {
        val events = synchronized(lock) {
            prune()
            if (listeners.none { it.get() === listener }) listeners += WeakReference(listener)
            pending.values.toList()
        }
        events.forEach(listener::onDiagnosticCompletion)
    }

    fun removeListener(listener: DiagnosticCompletionListener) {
        synchronized(lock) { listeners.removeAll { it.get() == null || it.get() === listener } }
    }

    fun publish(event: DiagnosticCompletion) {
        val targets = synchronized(lock) { pending[event.taskId] = event; liveListeners() }
        targets.forEach { it.onDiagnosticCompletion(event) }
    }

    fun dispatchPending() {
        val pair = synchronized(lock) { pending.values.toList() to liveListeners() }
        pair.second.forEach { listener -> pair.first.forEach(listener::onDiagnosticCompletion) }
    }

    fun acknowledge(taskId: String) { synchronized(lock) { pending.remove(taskId) } }
    fun pendingCount(): Int = synchronized(lock) { pending.size }
    private fun prune() { listeners.removeAll { it.get() == null } }
    private fun liveListeners(): List<DiagnosticCompletionListener> { prune(); return listeners.mapNotNull { it.get() } }
}
