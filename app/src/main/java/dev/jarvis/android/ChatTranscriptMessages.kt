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

    /** Returns true only for the first transcript presentation of a proposal in this process/session. */
    fun markProposalSummaryPresented(presentedIds: MutableSet<Long>, requestId: Long): Boolean =
        presentedIds.add(requestId)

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
        hadUnresolvedRequest: Boolean
    ): Boolean {
        val hasSavedPlaceholder = messages.any { (fromUser, text) ->
            !fromUser && text in pendingTexts
        }
        if (!hadUnresolvedRequest && !hasSavedPlaceholder) return false

        messages.removeAll { (fromUser, text) ->
            !fromUser && (
                text in pendingTexts ||
                    (hadUnresolvedRequest && reviewPrefixes.any { prefix -> text.startsWith(prefix) })
                )
        }
        messages += false to interruptionText
        while (messages.size > 40) messages.removeAt(0)
        return true
    }
}
