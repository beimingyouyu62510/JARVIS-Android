package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalTaskDispatcherTest {
    @Test fun routesSystemSettingsWithoutAndroidDependencies() {
        assertEquals(
            LocalTaskCommand.OpenSettings,
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开系统设置"))
        )
    }

    @Test fun routesInstalledAppByValidatedRequestedName() {
        assertEquals(
            LocalTaskCommand.LaunchInstalledApp("微信"),
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开微信"))
        )
    }

    @Test fun routesDiagnosticsToExplicitKinds() {
        assertEquals(
            LocalTaskCommand.RunDiagnostic("report"),
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("查看设备报告"))
        )
        assertEquals(
            LocalTaskCommand.RunDiagnostic("root"),
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("检查 Root"))
        )
        assertEquals(
            LocalTaskCommand.RunDiagnostic("module"),
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("查看模块"))
        )
    }

    @Test fun logCaptureRequiresExplicitUserConfirmationAndUsesRegisteredCapability() {
        val plan = LocalTaskPlan(LocalTaskAction.CAPTURE_SYSTEM_LOG, "capture_system_log")
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(plan)
        )
        assertEquals(
            LocalTaskCommand.RunDiagnostic("logcat"),
            LocalTaskDispatcher.dispatch(plan, DispatchApproval.EXPLICIT_USER_CONFIRMATION)
        )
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
