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

    @Test fun proposalSummaryIsPresentedOnlyOncePerRequestId() {
        val presented = mutableSetOf<Long>()

        assertTrue(ChatTranscriptMessages.markProposalSummaryPresented(presented, 41L))
        assertFalse(ChatTranscriptMessages.markProposalSummaryPresented(presented, 41L))
        assertTrue(ChatTranscriptMessages.markProposalSummaryPresented(presented, 42L))
    }

    @Test fun proposalPresentationHistoryRemainsBounded() {
        val presented = linkedSetOf<Long>()

        repeat(20) { requestId ->
            assertTrue(ChatTranscriptMessages.markProposalSummaryPresented(presented, requestId.toLong()))
        }

        assertEquals(16, presented.size)
        assertFalse(ChatTranscriptMessages.markProposalSummaryPresented(presented, 19L))
    }

    @Test fun processRestartRemovesStalePlaceholderAndPendingReviewAndAddsInterruption() {
        val reviewPrefix = "I've prepared a proposal. Nothing has been executed."
        val messages = mutableListOf(
            true to "Open Maps",
            false to pending,
            false to "$reviewPrefix Review the target below.",
            true to "another message",
            false to "An unrelated completed response"
        )

        assertTrue(
            ChatTranscriptMessages.reconcileAfterProcessRestart(
                messages = messages,
                pendingTexts = setOf(pending),
                reviewPrefixes = listOf(reviewPrefix),
                interruptionText = "Previous request interrupted; no action executed.",
                hadUnresolvedRequest = true,
                hadPendingReview = true
            )
        )
        assertEquals(
            listOf(
                true to "Open Maps",
                true to "another message",
                false to "An unrelated completed response",
                false to "Previous request interrupted; no action executed."
            ),
            messages
        )
    }

    @Test fun processRestartWithoutUnresolvedAiWorkPreservesCompletedProposalHistory() {
        val reviewPrefix = "I've prepared a proposal. Nothing has been executed."
        val messages = mutableListOf(
            true to "Open Maps",
            false to "$reviewPrefix Maps",
            false to "Approval received. Running pre-execution checks."
        )

        assertFalse(
            ChatTranscriptMessages.reconcileAfterProcessRestart(
                messages = messages,
                pendingTexts = setOf(pending),
                reviewPrefixes = listOf(reviewPrefix),
                interruptionText = "Previous request interrupted.",
                hadUnresolvedRequest = false
            )
        )
        assertEquals(
            listOf(
                true to "Open Maps",
                false to "$reviewPrefix Maps",
                false to "Approval received. Running pre-execution checks."
            ),
            messages
        )
    }

    @Test fun processRestartPreservesCompletedProposalHistoryWhileNewRequestIsInFlight() {
        val reviewPrefix = "I've prepared a proposal. Nothing has been executed."
        val oldSummary = "$reviewPrefix Maps"
        val messages = mutableListOf(
            true to "Open Maps",
            false to oldSummary,
            false to pending,
            true to "Open Settings"
        )

        assertTrue(
            ChatTranscriptMessages.reconcileAfterProcessRestart(
                messages = messages,
                pendingTexts = setOf(pending),
                reviewPrefixes = listOf(reviewPrefix),
                interruptionText = "Previous request interrupted; no action executed.",
                hadUnresolvedRequest = true,
                hadPendingReview = false
            )
        )
        assertEquals(
            listOf(
                true to "Open Maps",
                false to oldSummary,
                true to "Open Settings",
                false to "Previous request interrupted; no action executed."
            ),
            messages
        )
    }

    @Test fun processRestartRemovesOnlyLatestPendingReviewAndPreservesOlderProposalSummaries() {
        val reviewPrefix = "I've prepared a proposal. Nothing has been executed."
        val oldSummary = "$reviewPrefix Maps"
        val pendingSummary = "$reviewPrefix Settings"
        val messages = mutableListOf(
            true to "Open Maps",
            false to oldSummary,
            true to "Open Settings",
            false to pendingSummary
        )

        assertTrue(
            ChatTranscriptMessages.reconcileAfterProcessRestart(
                messages = messages,
                pendingTexts = setOf(pending),
                reviewPrefixes = listOf(reviewPrefix),
                interruptionText = "Previous request interrupted; no action executed.",
                hadUnresolvedRequest = true,
                hadPendingReview = true
            )
        )
        assertEquals(
            listOf(
                true to "Open Maps",
                false to oldSummary,
                true to "Open Settings",
                false to "Previous request interrupted; no action executed."
            ),
            messages
        )
    }

    @Test fun processRestartRecognizesLegacyPendingPlaceholderWithoutSessionFlag() {
        val messages = mutableListOf(true to "Open Maps", false to pending)

        assertTrue(
            ChatTranscriptMessages.reconcileAfterProcessRestart(
                messages = messages,
                pendingTexts = setOf(pending),
                reviewPrefixes = emptyList(),
                interruptionText = "Previous request interrupted.",
                hadUnresolvedRequest = false
            )
        )
        assertEquals(
            listOf(true to "Open Maps", false to "Previous request interrupted."),
            messages
        )
    }
}
