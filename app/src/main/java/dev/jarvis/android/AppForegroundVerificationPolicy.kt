package dev.jarvis.android

/**
 * Pure policy for the optional Usage Access flow. Kept separate from Activity lifecycle
 * so consent and recovery boundaries can be regression-tested without Android UI.
 */
internal object AppForegroundVerificationPolicy {
    fun shouldPromptFirstUse(
        supported: Boolean,
        verificationEnabled: Boolean,
        consentChoiceRecorded: Boolean
    ): Boolean = supported && !verificationEnabled && !consentChoiceRecorded

    fun canEnable(supported: Boolean, usageAccessGranted: Boolean): Boolean =
        supported && usageAccessGranted

    fun shouldShowLaunchConfirmation(
        launchWasPending: Boolean,
        commandAvailable: Boolean,
        confirmationAlreadyShown: Boolean
    ): Boolean = launchWasPending && commandAvailable && !confirmationAlreadyShown

    fun shouldReportInterruptedLaunch(
        launchWasPending: Boolean,
        inMemoryCommandRestored: Boolean
    ): Boolean = launchWasPending && !inMemoryCommandRestored
}
