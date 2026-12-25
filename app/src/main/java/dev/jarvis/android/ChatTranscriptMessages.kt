package dev.jarvis.android

/**
 * Small, UI-independent transcript operations that can be regression-tested without an Activity.
 */
internal object ChatTranscriptMessages {
    /**
     * Removes the most recent matching assistant placeholder wherever it appears in the transcript.
     * Newer user/assistant messages may have been appended while the asynchronous request was running.
     */
    fun removePendingAssistantMessage(
        messages: MutableList<Pair<Boolean, String>>,
        pendingText: String
    ): Boolean {
        val index = messages.indexOfLast { (fromUser, text) ->
            !fromUser && text == pendingText
        }
        if (index < 0) return false
        messages.removeAt(index)
        return true
    }

    /**
     * Returns true only for the first transcript presentation of a proposal in this process/session.
     * The coordinator permits one unresolved proposal at a time, so a small insertion-ordered
     * window is enough to survive Activity recreation without unbounded per-process growth.
     */
    fun markProposalSummaryPresented(presentedIds: MutableSet<Long>, requestId: Long): Boolean {
        val added = presentedIds.add(requestId)
        while (presentedIds.size > 16) presentedIds.remove(presentedIds.first())
        return added
    }

    /**
     * Reconciles only process-local AI work after an OS process replacement.
     * A normal Activity recreation must not call this: its process-owned mailbox is still alive.
     * Executable proposals are never persisted or reconstructed from transcript text.
     */
    fun reconcileAfterProcessRestart(
        messages: MutableList<Pair<Boolean, String>>,
        pendingTexts: Set<String>,
        reviewPrefixes: List<String>,
        interruptionText: String,
        hadUnresolvedRequest: Boolean,
        hadPendingReview: Boolean = false
    ): Boolean {
        val hasSavedPlaceholder = messages.any { (fromUser, text) ->
            !fromUser && text in pendingTexts
        }
        val hasPendingReviewSummary = hadPendingReview && messages.any { (fromUser, text) ->
            !fromUser && reviewPrefixes.any { prefix -> text.startsWith(prefix) }
        }
        if (!hadUnresolvedRequest && !hasSavedPlaceholder && !hasPendingReviewSummary) return false

        // A request still in flight has no review summary to remove. Preserve earlier,
        // already-reviewed proposal summaries in the transcript.
        messages.removeAll { (fromUser, text) -> !fromUser && text in pendingTexts }
        if (hadPendingReview) {
            // Only the latest matching summary belongs to the one unresolved proposal.
            val pendingReviewIndex = messages.indexOfLast { (fromUser, text) ->
                !fromUser && reviewPrefixes.any { prefix -> text.startsWith(prefix) }
            }
            if (pendingReviewIndex >= 0) messages.removeAt(pendingReviewIndex)
        }
        messages += false to interruptionText
        while (messages.size > 40) messages.removeAt(0)
        return true
    }
}
