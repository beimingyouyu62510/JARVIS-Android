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

    @Test fun routesBatterySettingsSeparately() {
        assertEquals(
            LocalTaskCommand.OpenBatterySettings,
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("打开电池设置"))
        )
    }

    @Test fun routesInstalledAppByRequestedName() {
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

    @Test fun refusesUnknownOrMalformedPlans() {
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(LocalTaskPlanner.plan("帮我买一台手机"))
        )
        assertEquals(
            LocalTaskCommand.Unsupported,
            LocalTaskDispatcher.dispatch(LocalTaskPlan(LocalTaskAction.OPEN_APP, "open_app"))
        )
    }
}
