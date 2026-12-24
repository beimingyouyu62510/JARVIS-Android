package dev.jarvis.android

import java.util.concurrent.Executor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPlanningCoordinatorTest {
    private class ManualExecutor : Executor {
        private val tasks = ArrayDeque<Runnable>()
        override fun execute(command: Runnable) { tasks.addLast(command) }
        fun runNext() { tasks.removeFirst().run() }
        val size: Int get() = tasks.size
    }

    private class Listener : AiPlanningCompletionListener {
        val events = mutableListOf<AiPlanningCompletion>()
        override fun onAiPlanningCompletion(event: AiPlanningCompletion) { events += event }
    }

    private fun proposal(label: String) = AiProviderResult.Proposal(
        AiCapabilityProposal("app.launch", mapOf("label" to label))
    )

    @Test fun onlyOneProviderRequestCanBeInFlight() {
        val executor = ManualExecutor()
        val coordinator = AiPlanningCoordinator({ proposal("Maps") }, executor)

        assertTrue(coordinator.submit("open Maps") is AiPlanningSubmission.Accepted)
        assertEquals(AiPlanningSubmission.AlreadyRunning, coordinator.submit("open Settings"))
        assertEquals(1, executor.size)
        assertTrue(coordinator.hasUnresolvedRequest())
    }

    @Test fun completedProposalBlocksAnotherRequestUntilUserReviewIsAcknowledged() {
        val executor = ManualExecutor()
        val coordinator = AiPlanningCoordinator({ proposal("Maps") }, executor)
        val accepted = coordinator.submit("open Maps") as AiPlanningSubmission.Accepted

        executor.runNext()

        assertEquals(AiPlanningSubmission.AwaitingReview, coordinator.submit("open Settings"))
        val listener = Listener()
        coordinator.addListener(listener)
        assertEquals(1, listener.events.size)
        assertEquals(accepted.requestId, listener.events.single().requestId)
        coordinator.acknowledge(accepted.requestId)
        assertTrue(coordinator.submit("open Settings") is AiPlanningSubmission.Accepted)
    }

    @Test fun resultSurvivesActivityReplacementUntilAcknowledged() {
        val executor = ManualExecutor()
        val coordinator = AiPlanningCoordinator({ proposal("Maps") }, executor)
        val accepted = coordinator.submit("open Maps") as AiPlanningSubmission.Accepted
        val oldActivity = Listener()
        coordinator.addListener(oldActivity)

        executor.runNext()
        assertEquals(1, oldActivity.events.size)
        coordinator.removeListener(oldActivity)

        val recreatedActivity = Listener()
        coordinator.addListener(recreatedActivity)
        assertEquals(oldActivity.events.single(), recreatedActivity.events.single())
        coordinator.acknowledge(accepted.requestId)

        val laterActivity = Listener()
        coordinator.addListener(laterActivity)
        coordinator.dispatchPending()
        assertTrue(laterActivity.events.isEmpty())
    }

    @Test fun plannerExceptionBecomesBoundedFailureAndReleasesSingleFlightGate() {
        val executor = ManualExecutor()
        val coordinator = AiPlanningCoordinator(
            planner = { throw IllegalStateException("private provider detail") },
            executor = executor
        )
        val accepted = coordinator.submit("open Maps") as AiPlanningSubmission.Accepted
        val listener = Listener()

        executor.runNext()
        coordinator.addListener(listener)

        assertEquals(AiProviderResult.Failure(AiProviderResult.Reason.INVALID_RESPONSE), listener.events.single().result)
        coordinator.acknowledge(accepted.requestId)
        assertTrue(coordinator.submit("open Settings") is AiPlanningSubmission.Accepted)
    }
    @Test fun fatalPlannerErrorIsRethrownButDoesNotStrandSingleFlightGate() {
        val executor = ManualExecutor()
        val coordinator = AiPlanningCoordinator(
            planner = { throw AssertionError("fatal planner failure") },
            executor = executor
        )

        assertTrue(coordinator.submit("open Maps") is AiPlanningSubmission.Accepted)
        try {
            executor.runNext()
            throw AssertionError("fatal planner error should propagate")
        } catch (_: AssertionError) {
            // Fatal errors are not converted into ordinary provider failures.
        }

        assertTrue(coordinator.submit("open Settings") is AiPlanningSubmission.Accepted)
    }

}
