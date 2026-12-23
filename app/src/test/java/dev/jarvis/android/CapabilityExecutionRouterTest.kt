package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityExecutionRouterTest {
    @Test fun resolvesOnlyCanonicalRegisteredInvocations() {
        val settings = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开系统设置"))
        assertTrue(settings is LocalTaskCommand.InvokeCapability)
        val settingsResult = CapabilityExecutionRouter.resolve(settings as LocalTaskCommand.InvokeCapability)
        assertEquals(
            CapabilityExecutionTarget.OpenSystemSettings,
            (settingsResult as CapabilityRoutingResult.Ready).target
        )

        val app = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开微信"))
        val appResult = CapabilityExecutionRouter.resolve(app as LocalTaskCommand.InvokeCapability)
        assertEquals(
            CapabilityExecutionTarget.LaunchInstalledApp("微信"),
            (appResult as CapabilityRoutingResult.Ready).target
        )
    }

    @Test fun bindsRootExecutionToRegisteredCapabilityAndTimeout() {
        val command = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("检查 Root"))
            as LocalTaskCommand.InvokeCapability
        val result = CapabilityExecutionRouter.resolve(command)
        val target = (result as CapabilityRoutingResult.Ready).target
        assertEquals(
            CapabilityExecutionTarget.RunRootDiagnostic("root.status", 14_000L),
            target
        )
    }

    @Test fun rejectsForgedRouteAndModifiedDefinitionMetadata() {
        val valid = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开系统设置"))
            as LocalTaskCommand.InvokeCapability
        val forged = LocalTaskCommand.InvokeCapability(
            definition = valid.definition.copy(
                route = CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC,
                requiresRoot = false,
                timeoutMillis = 999_999L
            ),
            arguments = valid.arguments
        )
        val result = CapabilityExecutionRouter.resolve(forged)
        assertEquals(
            CapabilityRoutingResult.Reason.INVOCATION_NOT_CANONICAL,
            (result as CapabilityRoutingResult.Rejected).reason
        )
    }

    @Test fun rejectsUnknownAndInvalidArgumentsBeforeDispatch() {
        val base = CapabilityRegistry.find("app.launch")!!
        val invalid = LocalTaskCommand.InvokeCapability(
            definition = base,
            arguments = mapOf("label" to " ")
        )
        val result = CapabilityExecutionRouter.resolve(invalid)
        assertEquals(
            CapabilityRoutingResult.Reason.UNKNOWN_OR_INVALID_CAPABILITY,
            (result as CapabilityRoutingResult.Rejected).reason
        )
    }
}
