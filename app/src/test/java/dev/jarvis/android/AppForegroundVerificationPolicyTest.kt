package dev.jarvis.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppForegroundVerificationPolicyTest {
    @Test fun firstUsePromptRequiresSupportedPlatformAndNoPriorChoice() {
        assertTrue(AppForegroundVerificationPolicy.shouldPromptFirstUse(true, false, false))
        assertFalse(AppForegroundVerificationPolicy.shouldPromptFirstUse(false, false, false))
        assertFalse(AppForegroundVerificationPolicy.shouldPromptFirstUse(true, true, false))
        assertFalse(AppForegroundVerificationPolicy.shouldPromptFirstUse(true, false, true))
        assertFalse(AppForegroundVerificationPolicy.shouldPromptFirstUse(false, true, true))
    }

    @Test fun verificationRequiresBothSupportedPlatformAndSystemAccess() {
        assertTrue(AppForegroundVerificationPolicy.canEnable(true, true))
        assertFalse(AppForegroundVerificationPolicy.canEnable(true, false))
        assertFalse(AppForegroundVerificationPolicy.canEnable(false, true))
        assertFalse(AppForegroundVerificationPolicy.canEnable(false, false))
    }

    @Test fun lostInMemoryLaunchCommandIsReportedButSettingsOnlyVisitIsNot() {
        assertTrue(AppForegroundVerificationPolicy.shouldReportInterruptedLaunch(true, false))
        assertFalse(AppForegroundVerificationPolicy.shouldReportInterruptedLaunch(true, true))
        assertFalse(AppForegroundVerificationPolicy.shouldReportInterruptedLaunch(false, false))
        assertFalse(AppForegroundVerificationPolicy.shouldReportInterruptedLaunch(false, true))
    }

    @Test fun postSettingsConfirmationRequiresPendingLaunchAndRestoredCommand() {
        assertTrue(AppForegroundVerificationPolicy.shouldShowLaunchConfirmation(true, true, false))
        assertFalse(AppForegroundVerificationPolicy.shouldShowLaunchConfirmation(false, true, false))
        assertFalse(AppForegroundVerificationPolicy.shouldShowLaunchConfirmation(true, false, false))
        assertFalse(AppForegroundVerificationPolicy.shouldShowLaunchConfirmation(true, true, true))
        assertFalse(AppForegroundVerificationPolicy.shouldShowLaunchConfirmation(false, false, true))
    }
}
