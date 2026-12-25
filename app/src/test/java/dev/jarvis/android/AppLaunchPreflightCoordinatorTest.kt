package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLaunchPreflightCoordinatorTest {
    @Test
    fun ambiguousTargetStopsBeforePromptCheckAndAuthorizationOrTaskCreation() {
        var promptPolicyChecks = 0
        var promptCalls = 0
        var authorizationAndTaskCreationCalls = 0
        var rejected: AndroidCapabilityResult? = null

        coordinator(
            resolution = InstalledAppResolution.Ambiguous,
            promptPolicyChecks = { promptPolicyChecks += 1 },
            prompt = { promptCalls += 1 },
            authorizeAndExecute = { authorizationAndTaskCreationCalls += 1 },
            reject = { rejected = it }
        ).run("messenger")

        assertSame(AndroidCapabilityResult.AmbiguousAppName, rejected)
        assertEquals(0, promptPolicyChecks)
        assertEquals(0, promptCalls)
        assertEquals(0, authorizationAndTaskCreationCalls)
    }

    @Test
    fun missingTargetStopsBeforePromptAndAuthorization() {
        var promptChecks = 0
        var authorizationCalls = 0
        var rejected: AndroidCapabilityResult? = null

        coordinator(
            resolution = InstalledAppResolution.NotFound,
            promptPolicyChecks = { promptChecks += 1 },
            authorizeAndExecute = { authorizationCalls += 1 },
            reject = { rejected = it }
        ).run("unknown-app")

        assertTrue(rejected is AndroidCapabilityResult.AppNotFound)
        assertEquals(0, promptChecks)
        assertEquals(0, authorizationCalls)
    }

    @Test
    fun uniqueTargetMayPromptBeforeAuthorization() {
        val target = InstalledAppTarget("Messenger", "example.messenger")
        var prompted: InstalledAppTarget? = null
        var authorizationCalls = 0

        coordinator(
            resolution = InstalledAppResolution.Resolved(target),
            shouldPrompt = true,
            prompt = { prompted = it },
            authorizeAndExecute = { authorizationCalls += 1 }
        ).run("Messenger")

        assertEquals(target, prompted)
        assertEquals(0, authorizationCalls)
    }

    @Test
    fun uniqueTargetWithoutPromptEntersAuthorizationWithResolvedIdentity() {
        val target = InstalledAppTarget("Messenger", "example.messenger")
        var authorizedTarget: InstalledAppTarget? = null

        coordinator(
            resolution = InstalledAppResolution.Resolved(target),
            shouldPrompt = false,
            authorizeAndExecute = { authorizedTarget = it }
        ).run("Messenger")

        assertEquals(target, authorizedTarget)
    }

    @Test
    fun changedExpectedPackageStopsBeforePromptAndAuthorization() {
        val resolved = InstalledAppTarget("Messenger", "example.new")
        val expected = InstalledAppTarget("Messenger", "example.old")
        var promptChecks = 0
        var authorizationCalls = 0
        var rejected: AndroidCapabilityResult? = null

        coordinator(
            resolution = InstalledAppResolution.Resolved(resolved),
            promptPolicyChecks = { promptChecks += 1 },
            authorizeAndExecute = { authorizationCalls += 1 },
            reject = { rejected = it }
        ).run("Messenger", expected)

        assertSame(AndroidCapabilityResult.ResolvedTargetChanged, rejected)
        assertEquals(0, promptChecks)
        assertEquals(0, authorizationCalls)
    }

    private fun coordinator(
        resolution: InstalledAppResolution,
        shouldPrompt: Boolean = false,
        promptPolicyChecks: () -> Unit = {},
        prompt: (InstalledAppTarget) -> Unit = {},
        authorizeAndExecute: (InstalledAppTarget) -> Unit = {},
        reject: (AndroidCapabilityResult) -> Unit = {}
    ) = AppLaunchPreflightCoordinator(
        resolve = { resolution },
        shouldPromptFirstUse = {
            promptPolicyChecks()
            shouldPrompt
        },
        showPrompt = prompt,
        authorizeAndExecute = authorizeAndExecute,
        reject = reject
    )
}
