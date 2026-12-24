package dev.jarvis.android

import java.lang.ref.WeakReference
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/** A provider result stays in process memory until an Activity presents and acknowledges it. */
class AiPlanningCompletion internal constructor(
    val requestId: Long,
    internal val userText: String,
    internal val result: AiProviderResult
)

interface AiPlanningCompletionListener {
    fun onAiPlanningCompletion(event: AiPlanningCompletion)
}

internal sealed class AiPlanningSubmission {
    data class Accepted(val requestId: Long) : AiPlanningSubmission()
    object AlreadyRunning : AiPlanningSubmission()
    object AwaitingReview : AiPlanningSubmission()
    object SchedulingFailed : AiPlanningSubmission()
}

/** Weak listeners and pending events let an Activity detach/recreate without losing a response. */
internal class AiPlanningCompletionMailbox {
    private val lock = Any()
    private val listeners = mutableListOf<WeakReference<AiPlanningCompletionListener>>()
    private val pending = LinkedHashMap<Long, AiPlanningCompletion>()

    fun addListener(listener: AiPlanningCompletionListener) {
        val events = synchronized(lock) {
            prune()
            if (listeners.none { it.get() === listener }) listeners += WeakReference(listener)
            pending.values.toList()
        }
        events.forEach(listener::onAiPlanningCompletion)
    }

    fun removeListener(listener: AiPlanningCompletionListener) {
        synchronized(lock) {
            listeners.removeAll { it.get() == null || it.get() === listener }
        }
    }

    fun publish(event: AiPlanningCompletion) {
        val targets = synchronized(lock) {
            pending[event.requestId] = event
            liveListeners()
        }
        targets.forEach { it.onAiPlanningCompletion(event) }
    }

    fun dispatchPending() {
        val pair = synchronized(lock) { pending.values.toList() to liveListeners() }
        pair.second.forEach { listener ->
            pair.first.forEach(listener::onAiPlanningCompletion)
        }
    }

    fun acknowledge(requestId: Long) {
        synchronized(lock) { pending.remove(requestId) }
    }

    fun pendingCount(): Int = synchronized(lock) { pending.size }

    private fun prune() {
        listeners.removeAll { it.get() == null }
    }

    private fun liveListeners(): List<AiPlanningCompletionListener> {
        prune()
        return listeners.mapNotNull { it.get() }
    }
}

/**
 * Owns remote planning independently of any Activity. It permits one request at a time
 * and retains a completed proposal until the user explicitly reviews or dismisses it.
 * Requests/results are process-local only: process death never replays a provider call.
 */
internal class AiPlanningCoordinator(
    private val planner: (String) -> AiProviderResult,
    private val executor: Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "jarvis-ai-planner").apply { isDaemon = true }
    }
) {
    private val lock = Any()
    private val mailbox = AiPlanningCompletionMailbox()
    private var inFlight = false
    private var nextRequestId = 0L

    fun submit(userText: String): AiPlanningSubmission = synchronized(lock) {
        if (inFlight) return AiPlanningSubmission.AlreadyRunning
        if (mailbox.pendingCount() > 0) return AiPlanningSubmission.AwaitingReview

        inFlight = true
        val requestId = ++nextRequestId
        try {
            executor.execute {
                try {
                    val result = try {
                        planner(userText)
                    } catch (_: Exception) {
                        AiProviderResult.Failure(AiProviderResult.Reason.INVALID_RESPONSE)
                    }
                    synchronized(lock) {
                        mailbox.publish(AiPlanningCompletion(requestId, userText, result))
                    }
                } finally {
                    // Even a fatal planner/publication failure must not strand the
                    // process-scoped single-flight gate if the process remains alive.
                    synchronized(lock) { inFlight = false }
                }
            }
        } catch (_: Exception) {
            inFlight = false
            return AiPlanningSubmission.SchedulingFailed
        }
        AiPlanningSubmission.Accepted(requestId)
    }

    fun addListener(listener: AiPlanningCompletionListener) = mailbox.addListener(listener)
    fun removeListener(listener: AiPlanningCompletionListener) = mailbox.removeListener(listener)
    fun dispatchPending() = mailbox.dispatchPending()
    fun acknowledge(requestId: Long) = mailbox.acknowledge(requestId)

    fun hasUnresolvedRequest(): Boolean = synchronized(lock) {
        inFlight || mailbox.pendingCount() > 0
    }
}
