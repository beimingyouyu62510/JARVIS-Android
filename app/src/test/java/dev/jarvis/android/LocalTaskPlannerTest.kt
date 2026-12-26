package dev.jarvis.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalTaskPlannerTest {
    @Test fun recognizesSystemSettings() {
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("打开设置").action)
        assertEquals(95, LocalTaskPlanner.plan("打开设置").routeConfidence)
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
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("请打开手机设置").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("打开电池设置").action)
        assertEquals(LocalTaskAction.DEVICE_REPORT, LocalTaskPlanner.plan("查看手机型号").action)
        assertEquals(LocalTaskAction.DEVICE_REPORT, LocalTaskPlanner.plan("查看设备信息").action)
    }

    @Test fun recognizesInstalledAppLaunch() {
        val plan = LocalTaskPlanner.plan("请帮我打开微信")
        assertEquals(LocalTaskAction.OPEN_APP, plan.action)
        assertEquals("微信", plan.target)
    }

    @Test fun recognizesMultiwordInstalledAppLabels() {
        assertEquals("google play store", LocalTaskPlanner.plan("打开 Google Play Store").target)
        assertEquals("youtube music", LocalTaskPlanner.plan("open YouTube Music").target)
        assertEquals("candy crush", LocalTaskPlanner.plan("open Candy Crush").target)
        assertEquals("whatsapp messenger", LocalTaskPlanner.plan("请帮我打开 WhatsApp Messenger").target)
    }

    @Test fun recognizesPoliteEnglishCommands() {
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("Please open settings").action)
        assertEquals(LocalTaskAction.ROOT_CHECK, LocalTaskPlanner.plan("Can you check root?").action)
        assertEquals(LocalTaskAction.OPEN_APP, LocalTaskPlanner.plan("Could you open WeChat").action)
    }

    @Test fun negatedChineseCommandsNeverDispatch() {
        listOf(
            "不要打开设置", "请别打开设置", "我不想打开设置",
            "不要检查 Root", "别查看 KernelSU 模块", "不需要查看电池健康",
            "不要帮我打开微信"
        ).forEach { assertEquals(it, LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan(it).action) }
    }

    @Test fun negatedEnglishCommandsNeverDispatch() {
        listOf(
            "don't open settings", "do not open settings", "never open settings",
            "don't check root", "do not list modules", "please don't open WeChat"
        ).forEach { assertEquals(it, LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan(it).action) }
    }

    @Test fun quotedCommandsNeverDispatch() {
        listOf(
            "他说“打开设置”", "不要执行 'check root'", "the phrase \"open settings\"",
            "I was told to say open settings"
        ).forEach { assertEquals(it, LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan(it).action) }
    }

    @Test fun hypotheticalAndInstructionalTextNeverDispatch() {
        listOf(
            "如果打开设置会怎样", "假设检查 Root", "怎么打开设置",
            "教我如何检查 Root", "how to open settings", "what if I check root"
        ).forEach { assertEquals(it, LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan(it).action) }
    }

    @Test fun embeddedActionWordsAreNotCommands() {
        listOf(
            "我刚才打开设置了", "朋友让我检查 Root", "the app can open settings",
            "I already checked root"
        ).forEach { assertEquals(it, LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan(it).action) }
    }

    @Test fun invalidAndCompoundAppLaunchRequestsStayUnknown() {
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("打开").action)
        assertEquals(LocalTaskAction.OPEN_SETTINGS, LocalTaskPlanner.plan("打开系统设置").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("打开微信然后发消息").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("打开微信并删除数据").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("open WeChat and send a message").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("open settings and delete data").action)
    }

    @Test fun appNamesEndingInAppAreNotTruncated() {
        assertEquals("whatsapp", LocalTaskPlanner.plan("打开WhatsApp").target)
        assertEquals("wechat", LocalTaskPlanner.plan("open WeChat app").target)
    }

    @Test fun appDisplayNamePunctuationIsPreservedForExactMatching() {
        assertEquals("foo-bar", LocalTaskPlanner.plan("open Foo-Bar").target)
        assertEquals("foo, bar", LocalTaskPlanner.plan("打开 Foo, Bar").target)
        assertEquals("foo.bar", LocalTaskPlanner.plan("open Foo.Bar!").target)
        assertEquals("foo (beta)", LocalTaskPlanner.plan("打开 Foo (Beta)。").target)
        assertEquals("google play store", LocalTaskPlanner.plan("Please open Google Play Store").target)
    }

    @Test fun appNamesWithInternalApostrophesAreNotMistakenForQuotedCommands() {
        assertEquals("o'reilly", LocalTaskPlanner.plan("open O'Reilly").target)
        assertEquals("foo'bar", LocalTaskPlanner.plan("open Foo'Bar").target)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("open 'Foo Bar'").action)
    }

    @Test fun appDisplayNameInternalSpacingIsPreserved() {
        assertEquals("foo  bar", LocalTaskPlanner.plan("open Foo  Bar").target)
    }

    @Test fun emptyAndUnrelatedCommandsStayUnknown() {
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("打开设置并删除数据").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("open settings and delete data").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("   ").action)
        assertEquals(LocalTaskAction.UNKNOWN, LocalTaskPlanner.plan("帮我买一台手机").action)
    }

    @Test fun unknownCommandsAreNeverGuessed() {
        val plan = LocalTaskPlanner.plan("帮我买一台手机")
        assertEquals(LocalTaskAction.UNKNOWN, plan.action)
        assertNull(plan.target)
    }
}
