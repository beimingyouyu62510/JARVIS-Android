package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Test

class DiagnosticCompletionMailboxTest {
    private class Listener : DiagnosticCompletionListener {
        val received = mutableListOf<DiagnosticCompletion>()
        override fun onDiagnosticCompletion(event: DiagnosticCompletion) { received += event }
    }
    private fun event(id: String) = DiagnosticCompletion(id, "root", "result-$id", false)

    @Test fun completionRemainsPendingUntilAnActivityCanObserveIt() {
        val mailbox = DiagnosticCompletionMailbox()
        mailbox.publish(event("task-1"))
        val recreatedActivity = Listener()
        mailbox.addListener(recreatedActivity)
        assertEquals(listOf(event("task-1")), recreatedActivity.received)
        assertEquals(1, mailbox.pendingCount())
    }

    @Test fun acknowledgedCompletionIsNotRedelivered() {
        val mailbox = DiagnosticCompletionMailbox()
        val oldActivity = Listener()
        mailbox.addListener(oldActivity)
        mailbox.publish(event("task-1"))
        mailbox.acknowledge("task-1")
        mailbox.removeListener(oldActivity)
        val newActivity = Listener()
        mailbox.addListener(newActivity)
        mailbox.dispatchPending()
        assertEquals(0, newActivity.received.size)
        assertEquals(0, mailbox.pendingCount())
    }

    @Test fun unacknowledgedCompletionSurvivesActivityReplacement() {
        val mailbox = DiagnosticCompletionMailbox()
        val oldActivity = Listener()
        mailbox.addListener(oldActivity)
        mailbox.publish(event("task-1"))
        mailbox.removeListener(oldActivity)
        val newActivity = Listener()
        mailbox.addListener(newActivity)
        assertEquals(1, oldActivity.received.size)
        assertEquals(1, newActivity.received.size)
    }
}
