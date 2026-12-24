<div align="center">

# JARVIS Android

**面向 Android 的设备端个人智能助手 · Device-resident Personal Assistant for Android**

[中文](#中文) · [English](#english) · [架构](ARCHITECTURE.md) · [安全模型](SECURITY.md) · [产品愿景](PROJECT_VISION.md) · [产品路线](PRODUCT_GAPS.md) · [工程效率手册](ENGINEERING_PLAYBOOK.md)

</div>

---

<a id="中文"></a>

## 中文

> **用户表达目标，JARVIS 负责理解、规划、执行、验证；遇到不确定或需要人工操作时，主动交还控制权。**

JARVIS Android 是一个正在开发中的 Android 智能助手项目。它的目标不是把一组 Root 命令包装成聊天界面，也不是要求用户手工搭建复杂的自动化流程，而是逐步构建一个能够理解自然语言目标、调用手机能力、完成多步骤任务并验证结果的个人智能体。

项目长期采用 **Hybrid（混合式）架构**：确定性本地能力负责可靠、快速的基础操作；未来可接入本地或云端 AI 模型，处理复杂意图与任务规划。**AI 接口尚未接入**，当前自然语言处理仍由保守的本地规则规划器完成。

<sub>当前阶段：早期开发原型 · V0.5.0 · 尚不属于完整 AI 助手</sub>

### 设计原则

- **目标优先，而非命令优先：** 用户描述想要的结果，不必理解内部命令和自动化细节。
- **能力受控：** 所有可执行操作必须来自代码定义的能力注册表，调用参数经过验证。
- **默认拒绝：** 未知任务、未知能力、非法参数和缺失权限都应安全失败，不猜测、不绕过。
- **最小权限：** 优先使用 Android 官方 API 和 Intent；只有确实需要时才考虑无障碍或范围严格受限的 Root 操作。
- **结果可验证：** 发出点击或命令不等于任务完成；系统必须尽可能读取实际状态进行验证。
- **人机协作：** 不确定、敏感或需要登录/人工确认的步骤应暂停并请求用户接管。
- **隐私优先：** 本地数据优先、日志有界；未来长期记忆只保留经验证且必要的经验，不保存密码、验证码或支付凭据。
- **保持轻量：** 模型和任务技能按需加载，不为了“常驻智能”而持续消耗电量和资源。

### 当前版本：V0.5.0

目前项目具备的是本地助手原型和智能体基础架构，不应将规划中的功能误认为已经可用。

| 能力 | 当前状态 |
|---|---|
| 对话式主界面、应用图标和本地设置 | 已实现 |
| 保守的中文/英文本地指令识别 | 已实现，覆盖范围有限 |
| 打开 Android 系统设置 | 已实现 |
| 按精确应用名称启动已安装应用 | 已实现；匹配不唯一时拒绝猜测 |
| 设备与电池只读诊断报告 | 已实现；通过 `su` 执行，需要 Root 授权 |
| Root 状态与 KernelSU 模块只读检查 | 已实现；需设备授予 Root 权限 |
| Android 系统日志快照（最多 500 行，需手动确认） | 已实现；需要 Root 授权 |
| JSONL 本地事件日志、筛选和手动导出 | 已实现 |
| 统一能力注册表、参数校验和受控分发 | 已实现基础版本 |
| Android 平台适配器与独立 Root 诊断执行器 | 已实现；尚待目标设备验证 |
| 任务生命周期与授权启动协调器 | 已实现基础版本；`AuthorizedTaskCoordinator` 统一执行任务/能力匹配、授权请求、敏感操作确认、一次性票据消费和进入 RUNNING；拒绝时取消待执行任务。Root 诊断支持取消授权预检与运行中进程，并将取消记录为独立终态，保留可用的部分输出。任务表容量硬限制为 100，优先淘汰最早终态任务；活动任务占满容量时拒绝新任务。Intent 被系统接收后标记为待验证，不冒报成功 |
| 执行授权中心（ExecutionAuthorizationBroker + AuthorizedCapabilityGate） | 已接入 Android 设置/应用启动与 Root 诊断路径；授权票据绑定任务/步骤/能力/参数摘要，短时一次性消费并拒绝重放；Root 能力在请求与消费前均需新鲜预检证据（5 秒有效期）；系统日志额外要求用户明确确认 |
| AI 模型接口与自然语言智能规划 | 尚未实现 |
| 语音输入、语音合成、自定义唤醒词 | 尚未实现 |
| 无障碍 UI 自动化与跨应用多步骤执行 | 尚未实现 |
| 执行结果验证、失败恢复、用户接管后续跑 | 尚未形成完整闭环 |
| SQLite 长期记忆与自动技能学习 | 尚未实现 |

### 目标工作流程

以下是项目希望逐步实现的目标架构，不代表当前版本已经具备全部能力：

```text
用户表达目标
    ↓
理解意图 / 获取必要上下文
    ↓
制定可检查的任务计划
    ↓
能力注册表与权限策略校验
    ↓
选择 Android API / Intent / 无障碍 / 受限 Root
    ↓
执行一个步骤
    ↓
重新观察并验证结果
    ├── 成功 → 继续下一步
    ├── 可恢复失败 → 诊断并有限重试
    └── 不确定 / 需要人工操作 → 暂停并交给用户
                              ↓
                         重新验证并继续
    ↓
报告真实结果
```

核心要求：**模型只能提出能力调用请求，不能自行授予权限，也不能把模型生成的文本直接当作 Shell 命令执行。**

### 安全与权限边界

- 能力 ID、参数结构、执行路线和风险元数据由应用代码定义；请求方不能自行声明权限。
- 未注册能力、参数不匹配或非法输入会被拒绝。
- 当前 Root 能力仅用于只读诊断，不提供通用 Shell 接口。
- Root 授权由 KernelSU 管理器按系统提示授予；安装 APK 不代表已经获得 Root。设备/电池报告、Root 状态、模块检查和系统日志采集均通过 `su` 执行，需要 Root 授权；打开系统设置、启动应用和本地界面等非特权功能不需要 Root。
- 未来涉及敏感状态变更的操作必须有清晰的用户确认、审计记录、超时/取消处理和结果验证。
- 破坏性操作默认禁用。
- 应用内容、网页、通知、OCR 和未来模型输出均视为不可信数据，而不是执行授权。
- 日志不应成为长期记忆；不得将密码、一次性验证码、会话令牌或支付信息写入可复用技能。

详见 [SECURITY.md](SECURITY.md) 和 [ARCHITECTURE.md](ARCHITECTURE.md)。

### 设备与兼容性

首要开发目标设备：

- OnePlus 9 Pro（设备代号：`lemonadep`）
- crDroid 13 / Android 17
- KernelSU Next

设备信息见 [DEVICE_PROFILE.md](DEVICE_PROFILE.md)。

**重要：** 目标设备配置不等于兼容性保证。CI 构建通过也不代表 Root 授权、模块安装、不同 ROM、电池节点或长期运行已经在所有设备上验证。项目应尽可能在没有 Root、KernelSU 模块或网络的情况下保留可用的非特权功能。

### 安装与使用

#### 获取 APK

1. 打开仓库的 [Actions](https://github.com/beimingyouyu62510/JARVIS-Android/actions) 页面。
2. 选择最新的成功 **Android CI** 工作流运行。
3. 在该运行的 Artifacts 中下载 Android APK。
4. 将 APK 安装到 Android 设备。

这是 CI 生成的 Debug APK，不是签名的正式 Release 包。安装时可能需要允许当前安装来源安装未知应用。

#### 首次使用

1. 打开 JARVIS Android。
2. 使用首页输入框发送当前版本支持的本地指令。
3. 需要 Root 诊断时，首次执行会触发 Root 授权流程；在 KernelSU 管理器中检查并决定是否授权。
4. 在日志页面查看本地事件，必要时手动导出诊断信息。

当前版本可尝试的指令示例：

- `打开系统设置`
- `打开微信`（设备已安装且应用名称匹配唯一时）
- `查看设备信息`
- `查看电池健康`
- `检查 Root`
- `列出 KernelSU 模块`

本地规划器只支持有限的明确表达。无法识别的请求会被拒绝，不代表 AI 理解能力已经上线。

### KernelSU 模块（可选）

仓库中的 `ksu-module/` 提供一个可选的诊断辅助模块（当前版本 V0.1.1）：

- 启动服务仅写入一个最小状态标记文件。
- 手动 Action 提供只读的内核、Android、设备型号和电池节点信息。
- 不修改系统参数、不进行性能调校、不提供通用命令执行。
- **它不是 App 与模块之间的 IPC 桥梁，也不能证明 App 已获得 Root 授权。**
- 当前 APK 的基本功能不依赖安装该模块。

CI 会单独生成可安装的 KernelSU 模块 ZIP。不要把模块 ZIP 当作 APK 安装，也不要因为安装模块就认为 App 已获得 Root 授权。

### 从源码构建

环境要求：

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9
- Android Gradle Plugin 8.7.3

仓库当前没有提交 Gradle Wrapper，因此请使用本机已安装的 Gradle 8.9。Windows PowerShell 可使用 `gradle.bat`，macOS/Linux 可使用 `gradle`。

```bash
git clone https://github.com/beimingyouyu62510/JARVIS-Android.git
cd JARVIS-Android
gradle lintDebug testDebugUnitTest assembleDebug
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`

### CI 与测试

GitHub Actions 当前执行：

- Shell 脚本语法检查。
- KernelSU 模块元数据、ZIP 文件布局和 CRC 检查。
- Android Lint、JVM 单元测试和 Debug APK 构建。
- API 35 AOSP ATD 模拟器 Instrumentation 测试：验证 AtomicFile 快照写入/回滚/损坏保护、任务恢复策略、Activity 重建后的运行时与完成消息投递，以及损坏历史下 TaskRuntime 安全启动（当前 7 项全部通过）。
- 模拟器优先启用 KVM 硬件加速；不可用时保留软件模拟回退。文档-only 变更不会触发重型模拟器任务。模拟器测试报告会作为 Actions Artifact 留存 14 天。

单元测试覆盖能力注册与参数校验、本地任务规划和分发、电池指标格式化、诊断输出格式化、任务状态机、任务持久化故障注入（包括部分任务创建失败）、安全淘汰未启动任务、Android Intent 任务关闭失败处理、Root 输出读取异常分类、授权票据绑定与重放防护等。当前 API 35 模拟器 Instrumentation 为 7 项测试，最近一次代码检查点全部通过。

**CI 通过只说明自动化检查通过。** 模拟器测试也不能替代真机 Root 授权、KernelSU 模块生命周期、系统设置跳转、应用启动、ROM 差异、Doze/息屏、发热和耗电验证。

### 开发路线

项目按可靠性优先逐步演进：

1. **智能体核心：** 统一能力注册、执行代理、权限与风险检查。
2. **任务闭环：** 多步骤任务、执行状态、取消、幂等、验证和失败恢复。
3. **人机协作：** 清晰的用户接管、暂停、恢复和重新验证。
4. **经验系统：** 本地持久化、来源与置信度、版本校验、去重和用户控制。
5. **AI 接口：** 接入可切换的本地/云端模型，模型负责理解与规划，能力层负责独立授权。
6. **手机交互：** 在安全边界内逐步增加无障碍语义操作和跨应用任务。
7. **语音交互：** 先评估按键说话与语音管线，再评估自定义唤醒词和常驻功耗。
8. **稳定发布：** 真机回归、隐私审计、性能与恢复测试，达到发布门槛后再考虑正式版本。

完整差距分析见 [PRODUCT_GAPS.md](PRODUCT_GAPS.md)。

### 常见问题

**JARVIS 现在是完整的 AI 助手吗？**  
不是。当前是带有本地指令规划、诊断能力和能力注册基础的早期原型，AI 模型、语音和完整自主执行尚未接入。

**必须 Root 或安装 KernelSU 模块吗？**  
打开系统设置、启动应用和使用本地界面等非特权功能不需要 Root。设备/电池报告、Root/KernelSU 检查及系统日志采集需要设备 Root 授权；可选模块不是 APK 运行的必要条件。

**为什么有些指令无法执行？**  
当前本地规划器只识别有限指令。未知请求会安全拒绝，避免把任意文本误当成操作。

**CI 通过是否意味着我的手机一定能运行？**  
不意味着。CI 无法替代目标 ROM、Root 管理器和真实设备上的兼容性测试。

**JARVIS 会不会自动执行危险 Root 命令？**  
当前没有通用 Shell 能力。未来也必须通过固定能力定义、独立权限策略、用户确认和结果验证，不能直接执行模型生成的命令。

### 参与项目

欢迎提交 Issue、Bug 复现、架构建议和 Pull Request。涉及设备兼容性的问题，请尽量附上设备型号、Android 版本和 ROM、Root 方案及版本（如适用）、JARVIS 版本、复现步骤和脱敏后的相关日志。

提交日志前请删除个人信息、令牌、账号、验证码和其他敏感内容。

### 项目文档

- [产品愿景与架构原则](PROJECT_VISION.md)
- [工程效率与研发协作手册](ENGINEERING_PLAYBOOK.md)
- [架构决策记录](docs/decisions/)
- [架构设计](ARCHITECTURE.md)
- [产品差距与路线图](PRODUCT_GAPS.md)
- [安全与隐私模型](SECURITY.md)
- [目标设备配置](DEVICE_PROFILE.md)

---

<a id="english"></a>

## English

> **You describe the outcome. JARVIS should understand, plan, act, verify, and hand control back whenever human input is needed.**

JARVIS Android is an early-stage Android personal-assistant project. It is not intended to be a chat interface wrapped around a collection of Root commands, nor should users have to build and maintain complex automation graphs. The long-term goal is a personal agent that understands natural-language goals, invokes phone capabilities, completes multi-step tasks, and verifies their outcomes.

The project follows a **hybrid architecture** as its long-term direction: deterministic on-device capabilities provide reliable basic operations, while optional local or cloud AI models will eventually handle more complex intent understanding and planning. **No AI provider is connected yet.** Natural-language handling currently relies on a conservative local rule-based planner.

<sub>Current stage: early development prototype · V0.5.0 · Not a complete AI assistant</sub>

### Design principles

- **Goals over commands:** users describe desired outcomes instead of learning internal commands or automation details.
- **Controlled capabilities:** every executable operation must be defined in the code-owned capability registry and receive validated arguments.
- **Fail closed:** unknown tasks, capabilities, invalid arguments, and missing permissions are rejected rather than guessed or bypassed.
- **Least privilege:** prefer official Android APIs and Intents. Consider Accessibility or narrowly scoped Root operations only when genuinely necessary.
- **Verifiable outcomes:** issuing a click or command does not prove that a task succeeded. JARVIS should inspect the resulting state whenever possible.
- **Human collaboration:** pause and request user takeover when confidence is insufficient or a step requires login, confirmation, or other human action.
- **Privacy first:** prefer local data and bounded logs. Future long-term memory should retain only necessary, verified experience—not passwords, one-time codes, or payment credentials.
- **Resource awareness:** load models and task-specific skills on demand instead of consuming battery and resources merely to appear always active.

### Current version: V0.5.0

The repository currently contains an early local-assistant prototype and agent foundations. Planned capabilities must not be mistaken for shipped functionality.

| Capability | Status |
|---|---|
| Conversational home screen, app icon, and local settings | Implemented |
| Conservative local Chinese/English command recognition | Implemented, limited coverage |
| Open Android system Settings | Implemented |
| Launch installed apps by exact app label | Implemented; ambiguous matches are rejected |
| Read-only device and battery diagnostics | Implemented; executed through `su`, Root authorization required |
| Read-only Root status and KernelSU module checks | Implemented; device Root authorization required |
| Android system log snapshot (up to 500 lines, explicit confirmation) | Implemented; classified as a sensitive action because logs may contain personal data; Root authorization required |
| Local JSONL event logs, filtering, and manual export | Implemented |
| Unified capability registry, argument validation, and guarded dispatch | Initial implementation |
| Dedicated Android framework adapter and isolated Root diagnostic executor | Implemented; not yet device-verified |
| Task lifecycle and authorized-start coordinator | Initial implementation; `AuthorizedTaskCoordinator` centralizes task/capability binding, grant consumption and cancellation on authorization failure. Root diagnostics support cancellation during preflight and active process execution, with a distinct cancelled outcome and retained partial output where available. Root diagnostics and Android Intents share the lifecycle. The task table has a hard capacity of 100; oldest terminal tasks are evicted first, and new work is rejected if all slots are active. Accepted Intents remain pending verification and are never reported as completed |
| Execution authorization broker and gate | Integrated into Android Intent and Root diagnostic execution paths; grants bind task, step, capability, and argument digest, are short-lived and one-shot, reject replay, and require fresh Root preflight evidence. Sensitive log capture requires explicit user confirmation. This is app-side authorization, not a replacement for Android or KernelSU enforcement |
| AI provider and intelligent natural-language planning | Not implemented |
| Speech input, speech synthesis, and custom wake word | Not implemented |
| Accessibility UI automation and multi-step cross-app execution | Not implemented |
| Complete result verification, recovery, and user-handoff continuation | Not implemented as an end-to-end loop |
| Persistent SQLite memory and automatic skill learning | Not implemented |

### Intended agent workflow

The following describes the target architecture. It does not mean that all stages are available in the current build.

```text
User describes a goal
        ↓
Understand intent / gather required context
        ↓
Create an inspectable task plan
        ↓
Validate capabilities and permission policy
        ↓
Choose Android API / Intent / Accessibility / scoped Root
        ↓
Execute one step
        ↓
Observe and verify the result
        ├── Success → continue
        ├── Recoverable failure → diagnose and retry within limits
        └── Uncertain / human action required → pause and hand off
                                               ↓
                                      Revalidate and resume
        ↓
Report the actual outcome
```

The central rule is: **a model may propose a capability request, but it cannot grant itself privileges or turn generated text directly into a shell command.**

### Security and permission boundaries

- Capability IDs, argument schemas, execution routes, and risk metadata are defined by application code. Callers cannot declare their own privileges.
- Unknown capabilities, mismatched arguments, and invalid input are rejected.
- Current Root capabilities are limited to read-only diagnostics; there is no general-purpose shell interface.
- Root authorization is managed by KernelSU through its system prompt. Installing the APK does not grant Root access. Device/battery reports, Root status, module checks, and system-log capture all run through `su` and therefore require Root authorization. Non-privileged features such as opening Settings, launching apps, and using the local UI do not require Root.
- Future sensitive state-changing operations must include understandable user approval, audit events, timeout/cancellation handling, and result verification.
- Destructive operations are disabled by default.
- App content, webpages, notifications, OCR, and future model output are untrusted data—not execution authority.
- Logs are not long-term memory. Passwords, one-time codes, session tokens, and payment information must never be retained as reusable skills.

See [SECURITY.md](SECURITY.md) and [ARCHITECTURE.md](ARCHITECTURE.md).

### Device and compatibility

Primary development target:

- OnePlus 9 Pro (device codename: `lemonadep`)
- crDroid 13 / Android 17
- KernelSU Next

See [DEVICE_PROFILE.md](DEVICE_PROFILE.md) for the reported device profile.

**Important:** a target-device profile is not a compatibility guarantee. A green CI build does not prove that Root authorization, module installation, different ROMs, battery sysfs nodes, or long-running behavior have been validated across devices. Non-privileged features should remain useful without Root, the KernelSU module, or network access whenever possible.

### Installation and usage

#### Get the APK

1. Open the repository's [Actions](https://github.com/beimingyouyu62510/JARVIS-Android/actions) page.
2. Select the latest successful **Android CI** workflow run.
3. Download the Android APK from that run's Artifacts.
4. Install the APK on your Android device.

This is a CI-generated Debug APK, not a signed production Release build. Android may ask you to allow installation from the selected source.

#### First run

1. Open JARVIS Android.
2. Use the home-screen input field to send a command supported by the current local planner.
3. For Root diagnostics, the first attempt triggers the Root authorization flow. Review the request in KernelSU Manager and decide whether to grant it.
4. Inspect local events in the log screen and manually export diagnostics when needed.

Example commands supported by the current prototype:

- `Open settings`
- `Open WeChat` (the app must be installed and the label must match uniquely)
- `Device information`
- `Battery health`
- `Check Root`
- `List KernelSU modules`

The local planner recognizes only a limited set of explicit phrases. An unsupported request is rejected; this is not evidence that AI understanding is available.

### Optional KernelSU module

The `ksu-module/` directory contains an optional diagnostic helper module (currently V0.1.1):

- Its boot service writes only a minimal status marker.
- Its manual Action prints read-only kernel, Android, device-model, and battery-node information.
- It does not tune system parameters, modify performance settings, or provide general command execution.
- **It is not an IPC bridge between the app and the module, and it does not prove that the app has Root authorization.**
- The APK's basic functionality does not require this module.

CI builds a separate installable KernelSU module ZIP. Do not install the module ZIP as an APK, and do not assume that installing the module grants Root access to the app.

### Build from source

Requirements:

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9
- Android Gradle Plugin 8.7.3

The repository does not currently include the Gradle Wrapper. Use a locally installed Gradle 8.9. On Windows PowerShell, use `gradle.bat`; on macOS/Linux, use `gradle`.

```bash
git clone https://github.com/beimingyouyu62510/JARVIS-Android.git
cd JARVIS-Android
gradle lintDebug testDebugUnitTest assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

### CI and tests

GitHub Actions currently performs:

- Shell script syntax checks.
- KernelSU module metadata, ZIP layout, and CRC validation.
- Android Lint, JVM unit tests, and Debug APK compilation.
- API 35 AOSP ATD emulator instrumentation for AtomicFile write/rollback/corruption, conservative recovery, Activity recreation/completion delivery, and fail-closed TaskRuntime startup on corrupt history (seven tests passed on the latest validated main workflow).
- KVM hardware acceleration is enabled when available, with software-emulation fallback. Documentation-only changes do not trigger the heavyweight emulator workflow. Instrumentation reports are uploaded as Actions artifacts and retained for 14 days.

Unit tests cover capability registration and argument validation, local planning and dispatch, battery metric formatting, diagnostic output formatting, task state transitions, persistence fault injection (including partial task creation failure), safe eviction of unstarted tasks, Android Intent task-closure failure handling, Root output-reader failure classification, authorization binding, and replay/concurrency/expiry protection. The current API 35 emulator instrumentation suite contains seven tests, all passing on the latest validated code checkpoint.

**A green CI run means that automated checks passed.** Emulator tests do not replace on-device validation of Root authorization, the KernelSU module lifecycle, Settings navigation, app launching, ROM differences, Doze/screen-off behavior, thermal conditions, or battery consumption.

### Roadmap

The project evolves incrementally, with reliability as the priority:

1. **Agent core:** unified capability registry, execution broker, permission and risk checks.
2. **Task completion loop:** multi-step tasks, execution state, cancellation, idempotency, verification, and recovery.
3. **Human collaboration:** clear handoff, pause, resume, and revalidation.
4. **Experience system:** local persistence, provenance and confidence, version checks, deduplication, and user controls.
5. **AI integration:** selectable local/cloud models; models handle understanding and planning while the capability layer independently authorizes actions.
6. **Phone interaction:** progressively add semantic Accessibility operations and cross-app tasks within strict safety boundaries.
7. **Voice interaction:** evaluate push-to-talk and the speech pipeline before custom wake words and always-on power costs.
8. **Stable release:** device regression, privacy audits, performance and recovery testing before production release.

See [PRODUCT_GAPS.md](PRODUCT_GAPS.md) for the full gap analysis.

### FAQ

**Is JARVIS already a complete AI assistant?**  
No. It is an early prototype with local command planning, diagnostics, and capability-registry foundations. AI models, voice, and full autonomous execution are not connected yet.

**Is Root or the KernelSU module required?**  
Non-privileged features such as opening Settings, launching apps, and using the local UI do not require Root. Device/battery reports, Root/KernelSU checks, and system-log capture require device Root authorization. The optional module is not required to run the APK.

**Why are some commands rejected?**  
The current local planner recognizes only a limited set of explicit commands. Unknown requests are rejected safely rather than interpreted as arbitrary operations.

**Does a successful CI run guarantee that the app works on my phone?**  
No. CI cannot replace compatibility testing on the target ROM, Root manager, and physical device.

**Can JARVIS execute dangerous Root commands automatically?**  
There is currently no general-purpose shell capability. Future operations must use fixed capability definitions, independent permission policy, user approval, and result verification. Model-generated commands must never be executed directly.

### Contributing

Issues, reproducible bug reports, architecture proposals, and pull requests are welcome. For device-specific issues, please include the device model, Android version and ROM, Root solution and version (if applicable), JARVIS version, reproduction steps, and relevant logs with sensitive information removed.

Remove personal information, tokens, account details, one-time codes, and other secrets before sharing logs.

### Project documentation

- [Product vision and architecture principles](PROJECT_VISION.md)
- [Engineering playbook](ENGINEERING_PLAYBOOK.md)
- [Architecture decision records](docs/decisions/)
- [Architecture](ARCHITECTURE.md)
- [Product gaps and roadmap](PRODUCT_GAPS.md) · [Engineering playbook](ENGINEERING_PLAYBOOK.md)
- [Security and privacy model](SECURITY.md)
- [Target device profile](DEVICE_PROFILE.md)

---

<div align="center">

**JARVIS Android · Built incrementally, with safety and reliability before autonomy.**

</div>



### 开发状态记录 / Development state

每次开发会话请先阅读 [HANDOFF.md](HANDOFF.md)，它是当前工作交接的唯一操作入口；再阅读 [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md) 查看技术历史与状态。

开发交接记录见 [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md)。进程死亡恢复规则见 [TASK_RECOVERY.md](TASK_RECOVERY.md)。当前已实现纯 Kotlin 恢复策略和单元测试：从未分发的任务可取消，可能已有副作用的任务进入待处理；**尚未实现持久化存储或启动时恢复**，恢复绝不自动重放 Root 操作。

Development handoff notes: [DEVELOPMENT_STATE.md](DEVELOPMENT_STATE.md). Process-death recovery rules: [TASK_RECOVERY.md](TASK_RECOVERY.md). The pure Kotlin recovery policy and tests exist: never-dispatched tasks can be cancelled, while tasks that may have side effects require attention. Durable persistence and startup restoration are **not implemented**; recovery never automatically replays Root operations.


## 任务验证 / Task verification

新增统一任务验证入口：根据能力注册信息选择对应验证器。Root 诊断只在退出码为 0 且输出完整时标记验证成功；超时、截断和中断需要进一步处理。Android Intent 被系统接收不等于目标页面已完成打开，仍标记为待确认。当前尚未实现 Accessibility 或目标页面状态观察。

A unified task-verification entry point selects a verifier from the canonical capability definition. Root diagnostics are verified only on exit code 0 with complete output; timeout, truncation and interruption require attention. Android accepting an Intent does not prove the destination screen opened, so it remains unverified. Accessibility and destination-state observation are not implemented yet.
