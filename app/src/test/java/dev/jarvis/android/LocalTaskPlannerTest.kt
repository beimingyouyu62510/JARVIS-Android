package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalTaskPlannerTest {
    @Test fun recognizesSystemSettings() {
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("打开设置").action)
    }

    @Test fun batterySettingsTakePrecedenceOverGeneralSettings() {
        assertEquals(LocalTaskAction.OPEN_BATTERY_SETTINGS, LocalTaskPlanner.plan("打开电池设置").action)
    }

    @Test fun recognizesBatteryReport() {
        assertEquals(LocalTaskAction.DEVICE_REPORT, LocalTaskPlanner.plan("查看电池信息").action)
    }

    @Test fun recognizesRootCheck() {
        assertEquals(LocalTaskAction.ROOT_CHECK, LocalTaskPlanner.plan("检查 Root").action)
    }

    @Test fun recognizesKernelSuModules() {
        assertEquals(LocalTaskAction.MODULE_CHECK, LocalTaskPlanner.plan("查看 KernelSU 模块").action)
    }

    @Test fun recognizesCommandsWithExtraSpacingAndPunctuation() {
        assertEquals(LocalTaskAction.MODULE_CHECK, LocalTaskPlanner.plan("请帮我查看   KernelSU   模块！").action)
        assertEquals(LocalTaskAction.ROOT_CHECK, LocalTaskPlanner.plan("检查 ROOT：").action)
    }

    @Test fun recognizesNaturalBatteryAndSettingsPhrases() {
        assertEquals(LocalTaskAction.OPEN_BATTERY_SETTINGS, LocalTaskPlanner.plan("打开电池").action)
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("请打开手机设置").action)
        assertEquals(LocalTaskAction.DEVICE_REPORT, LocalTaskPlanner.plan("查看手机型号").action)
    }

    @Test fun recognizesInstalledAppLaunch() {
        val plan = LocalTaskPlanner.plan("请帮我打开微信")
        assertEquals(LocalTaskAction.OPEN_APP, plan.action)
        assertEquals("微信", plan.target)
    }

    @Test fun invalidAppLaunchRequestsStayUnknown() {
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("打开").action)
        // System settings is a supported system action, not an app-launch target.
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("打开系统设置").action)
    }

    @Test fun emptyAndUnrelatedCommandsStayUnknown() {
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("   ").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("帮我买一台手机").action)
    }

    @Test fun unknownCommandsAreNeverGuessed() {
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("帮我买一台手机").action)
    }
}
