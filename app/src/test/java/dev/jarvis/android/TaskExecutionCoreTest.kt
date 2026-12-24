package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskExecutionCoreTest {
    @Test fun userHandoffAndUnresolvedTasksRequireFreshTaskIdentity() {
        assertTrue(TaskStateMachine.canTransition(TaskState.RUNNING, TaskState.AWAITING_USER))
        assertFalse(TaskStateMachine.canTransition(TaskState.AWAITING_USER, TaskState.VALIDATING))
        assertFalse(TaskStateMachine.canTransition(TaskState.AWAITING_USER, TaskState.RUNNING))
        assertFalse(TaskStateMachine.canTransition(TaskState.NEEDS_ATTENTION, TaskState.VALIDATING))
        assertFalse(TaskStateMachine.canTransition(TaskState.NEEDS_ATTENTION, TaskState.RUNNING))
        assertThrows(IllegalArgumentException::class.java) {
            TaskStateMachine.transition(TaskState.AWAITING_USER, TaskState.VALIDATING)
        }
        assertTrue(TaskStateMachine.canTransition(TaskState.AWAITING_APPROVAL, TaskState.VALIDATING))
    }

    @Test fun terminalTaskCannotSilentlyRestart() {
        assertFalse(TaskStateMachine.canTransition(TaskState.SUCCEEDED, TaskState.RUNNING))
        assertFalse(TaskStateMachine.canTransition(TaskState.CANCELLED, TaskState.VALIDATING))
    }

    @Test fun runningRequiresAnExplicitExecutePolicyDecision() {
        assertFalse(TaskStateMachine.canTransition(TaskState.AWAITING_APPROVAL, TaskState.RUNNING))
        assertTrue(TaskStateMachine.canTransition(TaskState.AWAITING_APPROVAL, TaskState.VALIDATING))
        assertThrows(IllegalArgumentException::class.java) {
            TaskStateMachine.transition(TaskState.VALIDATING, TaskState.RUNNING)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TaskStateMachine.transition(
                TaskState.VALIDATING, TaskState.RUNNING, ExecutionDecision.HANDOFF_TO_USER
            )
        }
        assertEquals(
            TaskState.RUNNING,
            TaskStateMachine.transition(
                TaskState.VALIDATING, TaskState.RUNNING, ExecutionDecision.EXECUTE
            )
        )
    }

    @Test fun invalidConfidenceIsRejectedInsteadOfClamped() {
        assertThrows(IllegalArgumentException::class.java) {
            ExecutionContext(
                risk = CapabilityRisk.READ_ONLY,
                confidence = 101,
                capabilityAvailable = true,
                permissionGranted = true
            )
        }
    }

    @Test fun uncertainOperationRequestsUserHandoff() {
        val decision = ExecutionPolicy.decide(
            ExecutionContext(
                risk = CapabilityRisk.READ_ONLY,
                confidence = 60,
                capabilityAvailable = true,
                permissionGranted = true
            )
        )
        assertEquals(ExecutionDecision.HANDOFF_TO_USER, decision)
    }

    @Test fun sensitiveChangeRequiresExplicitApproval() {
        val context = ExecutionContext(
            risk = CapabilityRisk.SENSITIVE_ACTION,
            confidence = 99,
            capabilityAvailable = true,
            permissionGranted = true
        )
        assertEquals(ExecutionDecision.REQUEST_CONFIRMATION, ExecutionPolicy.decide(context))
        assertEquals(
            ExecutionDecision.EXECUTE,
            ExecutionPolicy.decide(context.copy(userApproved = true))
        )
    }

    @Test fun missingCapabilityAndPermissionAreBlocked() {
        val base = ExecutionContext(
            risk = CapabilityRisk.READ_ONLY,
            confidence = 99,
            capabilityAvailable = false,
            permissionGranted = true
        )
        assertEquals(ExecutionDecision.BLOCK_UNAVAILABLE, ExecutionPolicy.decide(base))
        assertEquals(
            ExecutionDecision.BLOCK_PERMISSION,
            ExecutionPolicy.decide(base.copy(capabilityAvailable = true, permissionGranted = false))
        )
    }

    @Test fun destructiveActionsStayDisabledByDefault() {
        val context = ExecutionContext(
            risk = CapabilityRisk.DESTRUCTIVE_ACTION,
            confidence = 100,
            capabilityAvailable = true,
            permissionGranted = true,
            userApproved = true
        )
        assertEquals(ExecutionDecision.BLOCK_DESTRUCTIVE, ExecutionPolicy.decide(context))
    }

    @Test fun experienceNeedsRepeatedEvidenceAndMatchingAppVersion() {
        val firstSuccess = SkillExperience("shopping.search", "com.example.shop", 12)
            .recordVerifiedSuccess(100L)
        assertFalse(firstSuccess.isUsableFor("com.example.shop", 12))
        val secondSuccess = firstSuccess.recordVerifiedSuccess(200L)
        assertTrue(secondSuccess.isUsableFor("com.example.shop", 12))
        assertFalse(secondSuccess.isUsableFor("com.example.shop", 13))
    }

    @Test fun failedExperienceLosesConfidence() {
        val original = SkillExperience(
            "movie.search", "com.example.video", 3,
            confidence = 80, successCount = 4
        )
        val failed = original.recordFailure(300L)
        assertEquals(60, failed.confidence)
        assertEquals(1, failed.failureCount)
        assertFalse(failed.isUsableFor("com.example.video", 3))
    }
}
