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
}
