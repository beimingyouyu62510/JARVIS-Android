package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatTranscriptMessagesTest {
    private val pending = "Planning your task securely…"

    @Test fun removesPendingAssistantMessageWhenNewerMessagesWereAppended() {
        val messages = mutableListOf(
            true to "first request",
            false to pending,
            true to "follow-up",
            false to "Please wait"
        )

        assertTrue(ChatTranscriptMessages.removePendingAssistantMessage(messages, pending))
        assertEquals(
            listOf(true to "first request", true to "follow-up", false to "Please wait"),
            messages
        )
    }

    @Test fun removesOnlyTheMostRecentMatchingAssistantPlaceholder() {
        val messages = mutableListOf(
            false to pending,
            true to "new request",
            false to pending
        )

        assertTrue(ChatTranscriptMessages.removePendingAssistantMessage(messages, pending))
        assertEquals(listOf(false to pending, true to "new request"), messages)
    }

    @Test fun doesNotRemoveUserMessageOrUnrelatedAssistantMessage() {
        val messages = mutableListOf(
            true to pending,
            false to "A different response"
        )

        assertFalse(ChatTranscriptMessages.removePendingAssistantMessage(messages, pending))
        assertEquals(listOf(true to pending, false to "A different response"), messages)
    }
}
