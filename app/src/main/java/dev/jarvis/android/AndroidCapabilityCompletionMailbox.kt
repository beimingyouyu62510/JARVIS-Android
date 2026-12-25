package dev.jarvis.android

import java.lang.ref.WeakReference

/** A completed Android capability result stays process-local until an Activity presents it. */
internal data class AndroidCapabilityCompletion(
    val taskId: String,
    val result: AndroidCapabilityResult,
    val closureFailureNotice: String?
)

interface AndroidCapabilityCompletionListener {
    fun onAndroidCapabilityCompletion(taskId: String)
}

/** Keeps final UI feedback deliverable across Activity replacement without retaining Activities. */
internal class AndroidCapabilityCompletionMailbox {
    private val lock = Any()
    private val listeners = mutableListOf<WeakReference<AndroidCapabilityCompletionListener>>()
    private val pending = LinkedHashMap<String, AndroidCapabilityCompletion>()

    fun addListener(listener: AndroidCapabilityCompletionListener) {
        val events = synchronized(lock) {
            prune()
            if (listeners.none { it.get() === listener }) listeners += WeakReference(listener)
            pending.values.toList()
        }
        events.forEach { listener.onAndroidCapabilityCompletion(it.taskId) }
    }

    fun removeListener(listener: AndroidCapabilityCompletionListener) {
        synchronized(lock) {
            listeners.removeAll { it.get() == null || it.get() === listener }
        }
    }

    fun publish(event: AndroidCapabilityCompletion) {
        val targets = synchronized(lock) {
            pending[event.taskId] = event
            liveListeners()
        }
        targets.forEach { it.onAndroidCapabilityCompletion(event.taskId) }
    }

    fun dispatchPending() {
        val pair = synchronized(lock) { pending.values.toList() to liveListeners() }
        pair.second.forEach { listener ->
            pair.first.forEach { listener.onAndroidCapabilityCompletion(it.taskId) }
        }
    }

    fun acknowledge(taskId: String) {
        synchronized(lock) { pending.remove(taskId) }
    }

    fun pendingCount(): Int = synchronized(lock) { pending.size }

    fun get(taskId: String): AndroidCapabilityCompletion? =
        synchronized(lock) { pending[taskId] }

    private fun prune() {
        listeners.removeAll { it.get() == null }
    }

    private fun liveListeners(): List<AndroidCapabilityCompletionListener> {
        prune()
        return listeners.mapNotNull { it.get() }
    }
}
