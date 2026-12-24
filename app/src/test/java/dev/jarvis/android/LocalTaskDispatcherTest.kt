package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalTaskDispatcherTest {
    @Test fun routesSystemSettingsWithoutAndroidDependencies() {
        val command = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开系统设置"))
        assertTrue(command is LocalTaskCommand.InvokeCapability)
        command as LocalTaskCommand.InvokeCapability
        assertEquals("android.settings.open", command.definition.id)
        assertEquals(CapabilityRoute.ANDROID_SETTINGS_INTENT, command.definition.route)
        assertEquals(95, command.intentConfidence)
    }

    @Test fun routesInstalledAppByValidatedRequestedName() {
        val command = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开微信"))
        assertTrue(command is LocalTaskCommand.InvokeCapability)
        command as LocalTaskCommand.InvokeCapability
        assertEquals("app.launch", command.definition.id)
        assertEquals("微信", command.arguments["label"])
    }

    @Test fun routesDiagnosticsToExplicitKinds() {
        val report = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("查看设备报告"))
        val root = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("检查 Root"))
        val modules = LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("查看模块"))
        assertTrue(report is LocalTaskCommand.InvokeCapability)
        assertTrue(root is LocalTaskCommand.InvokeCapability)
        assertTrue(modules is LocalTaskCommand.InvokeCapability)
        assertEquals("device.report", (report as LocalTaskCommand.InvokeCapability).definition.id)
        assertEquals("root.status", (root as LocalTaskCommand.InvokeCapability).definition.id)
        assertEquals("kernelsu.modules", (modules as LocalTaskCommand.InvokeCapability).definition.id)
    }

    @Test fun logCaptureRequiresExplicitUserConfirmationAndUsesRegisteredCapability() {
        val plan = LocalTaskPlan(LocalTaskAction.CAPTURE_SYSTEM_LOG, "capture_system_log")
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(plan)
        )
        val command = LocalTaskDispatcher.dispatch(plan, DispatchApproval.EXPLICIT_USER_CONFIRMATION)
        assertTrue(command is LocalTaskCommand.InvokeCapability)
        command as LocalTaskCommand.InvokeCapability
        assertEquals("system.logcat.capture", command.definition.id)
        assertEquals(CapabilityRoute.ROOT_READ_ONLY_DIAGNOSTIC, command.definition.route)
        assertEquals(100, command.intentConfidence)
    }

    @Test fun refusesUnknownOrMalformedPlans() {
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("帮我买一台手机"))
        )
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(LocalTaskPlan(LocalTaskAction.OPEN_APP, "open_app"))
        )
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(
                LocalTaskPlan(LocalTaskAction.OPEN_APP, "open_app", " ")
            )
        )
    }
}
