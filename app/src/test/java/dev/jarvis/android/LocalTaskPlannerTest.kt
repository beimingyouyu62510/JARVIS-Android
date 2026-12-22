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

    @Test fun unknownCommandsAreNeverGuessed() {
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("帮我买一台手机").action)
    }
}
