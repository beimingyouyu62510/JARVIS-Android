package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidCapabilityCompletionMailboxTest {
    private class Listener : AndroidCapabilityCompletionListener {
        val events = mutableListOf<AndroidCapabilityCompletion>()
        override fun onAndroidCapabilityCompletion(event: AndroidCapabilityCompletion) {
            events += event
        }
    }

    private fun event(taskId: String = "task-1") = AndroidCapabilityCompletion(
        taskId = taskId,
        result = AndroidCapabilityResult.AppLaunchDispatched(
            label = "Maps",
            packageName = "com.example.maps",
            dispatchStartedAtMillis = 100L,
            foregroundObservedAtMillis = 150L
        ),
        closureFailureNotice = null
    )

    @Test fun unacknowledgedResultSurvivesActivityReplacement() {
        val mailbox = AndroidCapabilityCompletionMailbox()
        val oldActivity = Listener()
        mailbox.addListener(oldActivity)
        mailbox.publish(event())
        mailbox.removeListener(oldActivity)

        val recreatedActivity = Listener()
        mailbox.addListener(recreatedActivity)

        assertEquals(listOf(event()), recreatedActivity.events)
        assertEquals(1, mailbox.pendingCount())
    }

    @Test fun acknowledgedResultIsNotDeliveredToLaterActivity() {
        val mailbox = AndroidCapabilityCompletionMailbox()
        val oldActivity = Listener()
        mailbox.addListener(oldActivity)
        mailbox.publish(event())
        mailbox.acknowledge("task-1")
        mailbox.removeListener(oldActivity)

        val recreatedActivity = Listener()
        mailbox.addListener(recreatedActivity)
        mailbox.dispatchPending()

        assertTrue(recreatedActivity.events.isEmpty())
        assertEquals(0, mailbox.pendingCount())
    }

    @Test fun dispatchPendingMayRedeliverButAcknowledgementRemainsTaskScoped() {
        val mailbox = AndroidCapabilityCompletionMailbox()
        val listener = Listener()
        mailbox.addListener(listener)
        mailbox.publish(event())
        mailbox.dispatchPending()

        assertEquals(2, listener.events.size)
        mailbox.acknowledge("task-1")
        mailbox.dispatchPending()
        assertEquals(2, listener.events.size)
    }

    @Test fun separateTasksKeepIndependentPendingResults() {
        val mailbox = AndroidCapabilityCompletionMailbox()
        mailbox.publish(event("task-1"))
        mailbox.publish(event("task-2"))

        assertEquals(2, mailbox.pendingCount())
        mailbox.acknowledge("task-1")
        assertEquals(1, mailbox.pendingCount())
    }
}
