<div align="center">

# JARVIS

**面向 Android 的设备端个人智能体 · JARVIS for Android**  
**An open, device-resident personal agent · JARVIS for Android**

[中文](#中文) · [English](#english) · [产品愿景](PROJECT_VISION.md) · [架构设计](ARCHITECTURE.md) · [安全模型](SECURITY.md) · [产品路线图](PRODUCT_GAPS.md) · [完整项目审计](docs/audits/COMPREHENSIVE_AUDIT_2026-12-25.md)

</div>

---

<a id="中文"></a>

## 中文

> **长期目标：用户表达想要的结果，JARVIS 理解目标、规划步骤、调用受控的设备能力、检查真实结果；遇到不确定或需要人工操作时，暂停并把控制权交还给用户。**

JARVIS Android 是一个仍在积极开发、公开协作的 Android 个人助手项目。它从 Android 手机开始，长期方向是构建一个由用户掌控、可替换 AI 模型、以个人目标为中心，并逐步连接手机能力与其他设备的智能体系统。

它不是 Root 命令启动器，也不是把聊天界面套在脚本上。项目优先建设可靠的本地执行、安全授权、持久化任务状态、结果验证和失败处理，再逐步引入 AI、语音和跨应用能力。

> **许可证状态：** 当前仓库尚未添加 `LICENSE` 文件。公开可见不等于已经授予复制、修改或再分发许可；正式对外协作或发布前需要明确选择许可证。

<sub>当前应用版本：V0.5.0 · 项目阶段：早期原型 / 智能体基础设施建设中</sub>

### 当前状态一览

| 项目 | 当前真实状态 |
|---|---|
| Android 应用 | 有可构建的 Debug APK |
| 最低 Android 版本 | Android 8.0（API 26） |
| 编译目标 | Android 15（API 35） |
| 主要开发语言 | Kotlin |
| 构建环境 | JDK 17、Gradle 8.9、Android Gradle Plugin 8.7.3 |
| 本地指令理解 | 有限的中英文规则式规划器，不是 AI 模型 |
| AI 模型接口 | 可选 OpenAI 云端规划；单步提案需用户确认；本地规则 fallback |
| Root 能力 | 仅限当前注册的只读诊断，不提供通用 Shell |
| 任务与恢复 | 已有受控任务生命周期、持久化快照和保守恢复基础 |
| 结果验证 | Android 15+ 可选验证目标应用是否进入前台；不验证应用内目标是否完成 |
| 语音 / 唤醒词 | 尚未实现 |
| 无障碍自动化 / 跨应用编排 | 尚未实现 |
| 正式 Release | 尚未建立正式签名发布流程 |
| 真机兼容性 | 目标设备测试仍待完成 |

**请注意：** 仓库中的架构设计和路线图描述的是长期目标，不代表当前 APK 已经具备这些能力。下面将“已经实现”和“尚未实现”分开说明。

### 当前已实现的功能

- **基础交互界面：** 首页对话式输入、应用设置和本地日志界面。
- **有限的本地指令规划：** 支持部分明确的中文/英文表达；不能理解任意自然语言请求。
- **打开系统设置：** 通过 Android Settings Intent 发起。
- **启动已安装应用：** 根据精确应用标签匹配；没有匹配或出现歧义时不猜测启动。
- **只读设备诊断：** 读取设备与电池相关信息。
- **Root / KernelSU 诊断：** 检查 Root 状态和 KernelSU 模块信息。
- **系统日志快照：** 在用户明确确认后采集有限日志；日志可能包含个人信息，应谨慎导出和分享。
- **本地事件日志：** JSONL 事件记录、筛选和手动导出。
- **统一能力注册基础：** 能力 ID、参数结构、执行路线和风险等级由应用代码定义；未知能力和非法参数会被拒绝。
- **受控授权：** 一次性授权与任务、步骤、能力和参数摘要绑定；Root 操作执行前进行新鲜预检；敏感日志采集需要额外明确确认。
- **任务生命周期：** 有任务状态协调、取消处理、持久化快照和执行前写入边界。
- **保守任务恢复：** 对可能已经产生副作用的任务，不会在进程重启后自动重放。
- **恢复历史与用户反馈：** 可以查看需要人工确认的历史记录，并单独记录用户反馈；用户报告不会被伪装成系统验证结果，也不会自动触发重试。
- **可选应用前台验证：** 默认关闭；仅在用户启用并授予 Usage Access 后，于 Android 15（API 35）及以上按目标包名和前台事件类型进行系统级过滤。它只证明目标应用进入过前台，不证明应用内操作完成。

### 当前能力范围

| 能力 | 是否需要 Root | 说明 |
|---|---:|---|
| 打开系统设置 | 否 | 仅确认 Intent 分发，不代表设置页面内的目标操作已完成 |
| 启动已安装应用 | 否 | 按精确标签匹配；可选验证目标应用是否进入前台（Android 15+） |
| 本地界面与设置 | 否 | 使用应用自身功能 |
| 设备 / 电池只读诊断 | 是 | 通过受控 Root 诊断路径读取信息 |
| Root 状态检查 | 是 | 只读检查 |
| KernelSU 模块列表检查 | 是 | 只读检查 |
| 系统日志快照 | 是 + 明确确认 | 有界采集；日志可能包含敏感信息 |

当前代码注册的能力 ID 包括：

- `android.settings.open`
- `app.launch`
- `device.report`
- `root.status`
- `kernelsu.modules`
- `system.logcat.capture`

Root 只读诊断需要设备上的 Root 管理器授权。安装 APK 不会自动获得 Root 权限。打开系统设置、启动应用和使用本地界面不需要 Root。

### 安全设计

安全不是附加功能，而是执行架构的一部分：

1. **能力由代码定义。** 调用方不能自行声明新的权限、风险等级或执行路线。
2. **参数必须经过校验。** 未注册能力、参数不匹配或无效输入会被拒绝。
3. **授权独立于规划。** 即使未来接入 AI，模型也不能给自己授权、绕过权限策略或生成任意 Shell 命令。
4. **Root 范围受限。** 当前只注册只读诊断能力，不提供通用 Root Shell。
5. **先持久化再执行。** 关键任务状态在允许副作用发生前写入持久化存储；存储异常时采取 fail-closed 策略。
6. **不自动重放不确定任务。** 进程中断后，可能已经执行过的任务进入待确认状态，不自动再次执行。
7. **用户反馈不等于事实验证。** 用户可以报告结果，但这不会把任务状态伪装成系统验证成功。
8. **最小权限优先。** Accessibility 不默认开启；Usage Access 仅在用户明确选择后用于 Android 15+ 的 `app.launch` 前台验证，并由系统查询按目标包名和 `ACTIVITY_RESUMED` 过滤；不使用 `QUERY_ALL_PACKAGES`。

未启用前台验证时，Android Intent 适配器只能确认系统接受了启动请求。启用后，Android 15+ 可验证指定应用是否在本次请求后进入前台；这仍不能证明目标页面或应用内操作已经完成。缺少匹配事件时，任务继续保持待确认状态。

详见 [SECURITY.md](SECURITY.md)、[ARCHITECTURE.md](ARCHITECTURE.md) 和 [TASK_RECOVERY.md](TASK_RECOVERY.md)。

### 目标架构（路线图，不是当前功能清单）

```text
用户表达目标
    ↓
意图理解与上下文收集
    ↓
生成可检查的任务计划
    ↓
能力注册 / 参数校验 / 风险与权限策略
    ↓
用户授权（必要时）
    ↓
调用 Android API、受限 Root 或未来的其他适配器
    ↓
观察设备实际状态并验证
    ├── 已验证成功 → 继续下一步
    ├── 可恢复失败 → 在策略允许范围内处理
    └── 结果不确定 / 需要人工操作 → 暂停并交还控制权
    ↓
记录真实结果与经验证的经验
```

长期方向是 Hybrid（混合式）架构：

- **确定性本地引擎：** 执行明确指令、校验参数、管理授权和任务状态。
- **可选本地模型：** 在设备资源允许时处理隐私敏感或离线场景。
- **可选云端模型：** 在用户允许数据出端时处理复杂理解与规划。
- **执行与验证层：** 独立于模型，负责权限、安全执行和证据判断。

模型只能提出受约束的能力请求，不能直接执行模型生成的命令，也不能自行认定任务成功。

### 安装与使用

#### 获取 Debug APK

1. 打开仓库的 [GitHub Actions](https://github.com/beimingyouyu62510/JARVIS-Android/actions)。
2. 选择最新一次成功的 **Android CI** 运行。
3. 在 Artifacts 中下载 `jarvis-android-apk-v0.5.0`。
4. 将 APK 安装到 Android 设备。

这是 CI 构建的 Debug APK，**不是正式签名 Release**。Artifact 有保留期限；如果已过期，请使用最新成功的 CI 运行或自行构建。

#### 首次使用

1. 安装并打开 JARVIS Android。
2. 在首页输入框中尝试当前版本支持的明确指令。
3. 使用 Root 诊断功能时，按系统提示在 Root 管理器中审查并决定是否授权。
4. 在本地日志界面查看事件；分享日志前请先检查并脱敏。
5. 如需自动确认应用是否进入前台，可在「设置 → 应用前台验证」主动开启，并按系统提示授予 Usage Access。该选项默认关闭，仅支持 Android 15（API 35）及以上；不开启不影响启动应用。

当前可尝试的指令示例（实际识别范围以当前代码为准）：

- `打开系统设置`
- `打开微信`（设备已安装且应用标签唯一匹配时）
- `查看设备信息`
- `查看电池健康`
- `检查 Root`
- `列出 KernelSU 模块`

本地规划器仍支持有限的明确表达。可在设置 → 语音与 AI 中配置 OpenAI API Key，启用单步云端规划；AI 只能提出打开系统设置或启动指定应用的建议，必须先展示计划并由用户确认，再进入本机授权与任务流程。未配置密钥、网络失败或提案未通过校验时，会回退到本地规则规划。聊天任务文本会发送到 OpenAI；本地日志、Root 输出、任务历史和设备遥测不会上传。API 调用可能单独收费，ChatGPT 订阅不包含 API 额度。

### 可选 KernelSU 诊断辅助模块

仓库的 `ksu-module/` 提供独立的可选模块：

- 模块 ID：`jarvis_android`
- 模块版本：`v0.1.1`
- 安装包：CI 生成的 `JARVIS-KSU-V0.1.1.zip`
- 启动服务只写入最小状态标记。
- 手动 Action 提供只读的设备、内核、Android 和电池节点信息。
- 不修改系统参数、不做性能调校、不提供通用命令执行。

**模块不是 APK 的运行依赖，也不是 App 与模块之间的 IPC 桥梁。** 安装模块不等于授予 App Root 权限；请勿将 ZIP 当作 APK 安装。Root 授权仍由设备上的 Root 管理器单独控制。

### 从源码构建

#### 环境要求

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9
- Android Gradle Plugin 8.7.3

当前仓库未提交 Gradle Wrapper，请使用本机 Gradle 8.9。

#### 构建命令

```bash
git clone https://github.com/beimingyouyu62510/JARVIS-Android.git
cd JARVIS-Android

gradle --no-daemon lintDebug testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug
```

Windows PowerShell 可使用 `gradle.bat` 替代 `gradle`。

Debug APK 输出位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

### CI 与测试状态

项目将快速验证和完整 Android 模拟器验证分开，以减少重复启动模拟器，同时保留测试覆盖。

**普通 Android CI（push / pull request）包括：**

- Shell 脚本语法检查。
- KernelSU 模块元数据、ZIP 文件布局和 CRC 检查。
- Android Lint。
- JVM 单元测试。
- Android Instrumentation 测试源码编译。
- Debug APK 构建与 APK / KernelSU ZIP Artifact 上传。

**完整 Instrumentation（手动批次触发）包括：**

- API 35 AOSP ATD Android 模拟器。
- Android AtomicFile 写入、回滚和损坏保护。
- 任务快照恢复和存储故障隔离。
- Activity 生命周期与完成消息投递。
- Android 进程终止和输出读取线程清理。
- Android 能力适配器行为。

最新验证证据：

| 验证项目 | 结果 |
|---|---|
| 最新快速 Android CI #336，代码 SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` | 通过；Lint、JVM tests、Instrumentation 源码编译、Debug APK 与 KernelSU ZIP 构建及上传均成功 |
| Android CI #335，代码 SHA `92a4ece` | 通过；修复前台观察期间的任务状态持久化顺序 |
| 最近一次完整 API 35 AOSP ATD 模拟器测试 #33，代码 SHA `ec74b7df90438c347d8b88098beae03d6995f76d` | 26 项通过，0 失败、0 错误、0 跳过 |
| 当前代码 SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` 的完整 API 35 模拟器测试 | 尚待手动触发；#33 早于后续 Accessibility ticket/receipt 与最新验证器改动 |
| OnePlus 9 Pro / crDroid Android 17 / KernelSU Next 真机验证 | 待完成 |

API 35 的 26 项结果来自旧代码 SHA `ec74b7df90438c347d8b88098beae03d6995f76d`，不能当作当前 SHA 的完整模拟器验证。当前快速 CI 通过也不等于真机兼容。
打开 [Android CI](https://github.com/beimingyouyu62510/JARVIS-Android/actions/workflows/android-ci.yml) 查看快速构建；打开 [Android Instrumentation](https://github.com/beimingyouyu62510/JARVIS-Android/actions/workflows/android-instrumentation.yml) 手动启动完整模拟器测试。测试报告作为 Actions Artifact 保存 14 天。

### 目标设备与兼容性

当前主要开发/计划验证设备：

- OnePlus 9 Pro
- 设备代号：`lemonadep`
- crDroid / Android 17
- KernelSU Next

设备档案见 [DEVICE_PROFILE.md](DEVICE_PROFILE.md)。

这只是目标测试环境，不是兼容性承诺。当前尚不能宣称已在该设备组合上完成验证。不同设备的 Root 管理器、ROM、内核、权限提示、电池节点和进程管理行为都可能不同。

### 开发路线

项目按依赖顺序推进，而不是先堆叠 AI、语音和自动化功能：

1. **可靠执行基础：** 能力注册、参数校验、权限门控、任务状态与持久化。
2. **任务闭环：** 可观察的执行结果、取消、验证、失败处理和安全恢复。
3. **人机协作：** 暂停、用户接管、反馈与重新验证。
4. **AI 接口：** 可替换的本地 / 云端模型，模型负责理解和规划，执行层独立授权。
5. **经验与技能：** 本地优先、来源可追溯、可检查和可撤销。
6. **跨应用能力：** 在最小权限和可验证前提下逐步扩展。
7. **语音交互：** 先评估按键说话，再评估唤醒词和常驻功耗。
8. **跨设备生态：** 手机作为第一个宿主，逐步连接用户拥有的其他设备。

详见 [PRODUCT_GAPS.md](PRODUCT_GAPS.md) 和 [PROJECT_VISION.md](PROJECT_VISION.md)。

### 参与贡献

欢迎通过 Issue 和 Pull Request 提交：

- Bug 报告和可复现步骤。
- 设备 / ROM / Root 兼容性反馈。
- 架构、安全和产品建议。
- 文档、测试和代码改进。

报告问题时请尽量提供 JARVIS 版本、设备型号、Android 版本、ROM、Root 方案及版本、复现步骤和脱敏日志。不要提交密码、访问令牌、验证码、账号信息或未经脱敏的系统日志。

### 项目文档

- [产品愿景与架构原则](PROJECT_VISION.md)
- [架构设计](ARCHITECTURE.md)
- [安全与隐私模型](SECURITY.md)
- [产品差距与路线图](PRODUCT_GAPS.md)
- [工程效率与协作手册](ENGINEERING_PLAYBOOK.md)
- [任务恢复设计](TASK_RECOVERY.md)
- [设备档案](DEVICE_PROFILE.md)
- [架构决策记录](docs/decisions/)

---

<a id="english"></a>

## English

> **Long-term goal: describe an outcome; JARVIS should understand it, plan the work, invoke controlled device capabilities, inspect the real result, and hand control back whenever uncertainty or human input is involved.**

JARVIS Android is a publicly developed personal-assistant project for Android. Android is its first host. The long-term direction is a user-controlled personal agent that can work with replaceable AI models and gradually coordinate capabilities across the phone and other user-owned devices.

This is not a Root command launcher or a chat wrapper around scripts. The project prioritizes reliable local execution, explicit authorization, durable task state, outcome verification, and safe failure handling before expanding into AI, voice, or cross-app automation.

> **License status:** The repository currently has no `LICENSE` file. Public visibility does not grant permission to copy, modify or redistribute the code; an explicit license must be selected before external contributions or distribution.

<sub>Current app version: V0.5.0 · Project stage: early prototype / agent foundations</sub>

### Current status

| Area | Actual status |
|---|---|
| Android app | Buildable Debug APK |
| Minimum Android version | Android 8.0 (API 26) |
| Compile SDK | Android 15 (API 35) |
| Main language | Kotlin |
| Build toolchain | JDK 17, Gradle 8.9, Android Gradle Plugin 8.7.3 |
| Local intent handling | Limited Chinese/English rule-based planner; not an AI model |
| AI provider | Optional OpenAI remote planning; one-action proposal review; deterministic local fallback |
| Root capabilities | Registered read-only diagnostics only; no general-purpose shell |
| Task and recovery | Controlled lifecycle, durable snapshots, and conservative recovery foundations |
| Outcome verification | Optional Android 15+ foreground observation for app launch; no semantic in-app verification |
| Voice / wake word | Not implemented |
| Accessibility automation / cross-app orchestration | Not implemented |
| Production release | No production signing/release pipeline yet |
| Physical-device compatibility | Target-device validation remains pending |

Architecture documents describe the intended direction, not necessarily features available in the current APK. Implemented and planned capabilities are separated below.

### Implemented capabilities

- **Basic UI:** conversational home input, app settings, and local event-log screens.
- **Limited local command planning:** a conservative rule-based planner for a subset of explicit Chinese and English phrases; not general natural-language intelligence.
- **Open Android Settings:** dispatches an Android Settings Intent.
- **Launch installed apps:** matches an exact app label and refuses to guess when there is no unique match.
- **Read-only device diagnostics:** collects device and battery information.
- **Root / KernelSU diagnostics:** checks Root status and KernelSU module information.
- **System log snapshot:** bounded capture after explicit user confirmation; logs may contain personal information.
- **Local event logs:** JSONL event records, filtering, and manual export.
- **Capability registry foundation:** capability IDs, argument schemas, execution routes, and risk metadata are code-owned; unknown capabilities and invalid arguments are rejected.
- **Controlled authorization:** one-shot grants are bound to task, step, capability, and argument digest; Root operations require fresh preflight evidence; sensitive log capture requires explicit confirmation.
- **Task lifecycle:** coordinated task states, cancellation handling, durable snapshots, and a write-ahead boundary before dispatch.
- **Conservative recovery:** potentially side-effecting work is never automatically replayed after process restart.
- **Recovery history and user feedback:** unresolved history can be inspected and user feedback recorded separately. A user report is not treated as system verification and never triggers an automatic retry.
- **Optional app foreground verification:** disabled by default; after explicit opt-in and Usage Access grant, Android 15 (API 35)+ filters the system query by the exact target package and foreground event type. It proves only that the target app entered foreground, not that an in-app action completed.

### Current capability scope

| Capability | Root required? | Notes |
|---|---:|---|
| Open Android Settings | No | Confirms Intent dispatch only, not completion of an action inside Settings |
| Launch an installed app | No | Exact label matching; optional target foreground observation on Android 15+ |
| Local UI and settings | No | App-local functionality |
| Read-only device / battery diagnostics | Yes | Uses the controlled Root diagnostic path |
| Root status check | Yes | Read-only |
| KernelSU module listing | Yes | Read-only |
| System log snapshot | Yes + explicit confirmation | Bounded capture; logs may contain sensitive data |

Currently registered capability IDs:

- `android.settings.open`
- `app.launch`
- `device.report`
- `root.status`
- `kernelsu.modules`
- `system.logcat.capture`

Root diagnostics require authorization from the device's Root manager. Installing the APK does not grant Root. Opening Settings, launching apps, and using the local UI do not require Root.

### Security model

Security is part of the execution architecture:

1. **Code-owned capabilities.** Callers cannot declare their own privileges, risk levels, or execution routes.
2. **Validated arguments.** Unknown capabilities, mismatched schemas, and invalid input are rejected.
3. **Authorization independent from planning.** Even after AI integration, a model cannot authorize itself, bypass policy, or execute arbitrary generated shell commands.
4. **Restricted Root scope.** Only registered read-only diagnostics are available; there is no general-purpose Root shell.
5. **Persist before side effects.** Critical task state is durably written before dispatch; storage failures fail closed.
6. **No blind replay.** Potentially dispatched tasks become unresolved after interruption and are not automatically executed again.
7. **User reports are not verification.** A user may report an outcome, but that report does not become trusted system evidence.
8. **Least privilege by default.** Accessibility is not enabled by default. Usage Access is used only after explicit opt-in for `app.launch` foreground verification on Android 15+; Android's query filters by target package and `ACTIVITY_RESUMED`. App discovery does not rely on `QUERY_ALL_PACKAGES`.

Without foreground verification, the Android Intent adapter proves only that Android accepted a launch request. With opt-in enabled on Android 15+, JARVIS can verify that the exact target app entered the foreground after this request. It still cannot prove that the intended screen appeared or that the user's in-app goal was completed. Missing evidence remains unresolved.

See [SECURITY.md](SECURITY.md), [ARCHITECTURE.md](ARCHITECTURE.md), and [TASK_RECOVERY.md](TASK_RECOVERY.md).

### Intended architecture (roadmap, not current feature list)

```text
User goal
    ↓
Intent understanding and context gathering
    ↓
Inspectable task plan
    ↓
Capability registry / schema / risk and permission policy
    ↓
User authorization when required
    ↓
Android APIs, scoped Root, or future adapters
    ↓
Observe device state and verify
    ├── Verified success → continue
    ├── Recoverable failure → handle within policy
    └── Uncertain / human action required → pause and hand off
    ↓
Record truthful outcomes and validated experience
```

The long-term architecture is hybrid:

- **Deterministic local engine:** explicit commands, validation, authorization, and task state.
- **Optional local model:** private or offline assistance when device resources allow.
- **Optional cloud model:** complex reasoning and planning when the user permits data egress.
- **Execution and verification layer:** independent from models; owns authorization, controlled dispatch, and evidence evaluation.

A model may propose constrained capability requests. It must never directly execute generated commands or declare success without evidence.

### Install and use

#### Download a Debug APK

1. Open [GitHub Actions](https://github.com/beimingyouyu62510/JARVIS-Android/actions).
2. Select the latest successful **Android CI** run.
3. Download the `jarvis-android-apk-v0.5.0` artifact.
4. Install the APK on your Android device.

This is a CI-built Debug APK, **not a production-signed release**. Artifacts expire; use a newer successful run or build from source if the artifact is no longer available.

#### First run

1. Install and open JARVIS Android.
2. Try an explicit command currently supported by the local planner.
3. For Root diagnostics, review and approve the request in your device's Root manager if you choose to.
4. Inspect local events in the log screen. Review and redact logs before sharing.
5. If you want JARVIS to confirm that a launched app entered the foreground, explicitly enable Settings → App foreground verification and grant Usage Access in Android Settings. This is off by default, requires Android 15 (API 35)+, and is not needed to launch apps.

Example commands (recognition is limited and depends on the current implementation):

- `Open Settings`
- `Open WeChat` (only when installed and uniquely matched by app label)
- `Show device information`
- `Check battery health`
- `Check Root`
- `List KernelSU modules`

The local planner still supports a limited set of explicit phrases. Configure an OpenAI API key under Settings → Voice & AI to enable one-step remote planning. AI may propose only opening Android Settings or launching a specifically named app; every proposal is shown for explicit user approval before entering the local authorization and task pipeline. If no key is configured, the network fails, or a proposal fails validation, JARVIS falls back to the deterministic local planner. Chat task text is sent to OpenAI; local logs, Root output, task history and device telemetry are not uploaded. API usage may incur separate charges and is not included with a ChatGPT subscription.

### Optional KernelSU diagnostics helper

The repository's `ksu-module/` contains an optional module:

- Module ID: `jarvis_android`
- Module version: `v0.1.1`
- CI package: `JARVIS-KSU-V0.1.1.zip`
- Its service writes only a minimal status marker.
- Its manual Action provides read-only device, kernel, Android, and battery-node information.
- It does not modify system parameters, tune performance, or provide general-purpose command execution.

**The module is not required by the APK and is not an IPC bridge between the app and the module.** Installing it does not grant the app Root access. Do not install the ZIP as an APK. Root authorization remains separately controlled by the device's Root manager.

### Build from source

#### Requirements

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Gradle 8.9
- Android Gradle Plugin 8.7.3

The repository currently does not include the Gradle Wrapper. Use a locally installed Gradle 8.9 distribution.

#### Build

```bash
git clone https://github.com/beimingyouyu62510/JARVIS-Android.git
cd JARVIS-Android

gradle --no-daemon lintDebug testDebugUnitTest compileDebugAndroidTestKotlin assembleDebug
```

On Windows PowerShell, use `gradle.bat` instead of `gradle`.

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### CI and test status

Fast validation and full Android emulator instrumentation are intentionally separated. This reduces repeated emulator startup while retaining source and test coverage.

**Regular Android CI (push / pull request) runs:**

- Shell syntax checks.
- KernelSU module metadata, ZIP layout, and CRC validation.
- Android Lint.
- JVM unit tests.
- Android Instrumentation source compilation.
- Debug APK build and APK / KernelSU ZIP artifact uploads.

**Full Instrumentation (manually batch-triggered) runs:**

- API 35 AOSP ATD Android emulator.
- Android AtomicFile write, rollback, and corruption handling.
- Task snapshot recovery and storage-failure isolation.
- Activity lifecycle and completion delivery.
- Android process termination and output-reader cleanup.
- Android capability adapter behavior.

Latest verification evidence:

| Check | Result |
|---|---|
| Latest fast Android CI #336, code SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` | Passed: lint, JVM tests, instrumentation-source compilation, Debug APK and KernelSU ZIP build/upload |
| Previous Android CI #335, code SHA `92a4ece` | Passed: fixed task-state persistence ordering during foreground observation |
| Latest full API 35 AOSP ATD emulator run #33, code SHA `ec74b7df90438c347d8b88098beae03d6995f76d` | 26 passed, 0 failed, 0 errors, 0 skipped |
| Full API 35 emulator run for current code SHA `c1ff14d14ae57a806dd3ee8a0bed98b137f8c486` | Pending manual trigger; run #33 predates later Accessibility ticket/receipt and latest verifier changes |
| OnePlus 9 Pro / crDroid Android 17 / KernelSU Next physical-device validation | Pending |

The 26-test API 35 result belongs to the older SHA `ec74b7df90438c347d8b88098beae03d6995f76d`; it is not full emulator validation of the current code. A green fast CI run is not proof of physical-device compatibility.
See [Android CI](https://github.com/beimingyouyu62510/JARVIS-Android/actions/workflows/android-ci.yml) for fast validation. Start the full emulator suite manually from [Android Instrumentation](https://github.com/beimingyouyu62510/JARVIS-Android/actions/workflows/android-instrumentation.yml). Test reports are retained as Actions artifacts for 14 days.

### Target device and compatibility

The current primary development / planned validation target is:

- OnePlus 9 Pro
- Device codename: `lemonadep`
- crDroid / Android 17
- KernelSU Next

See [DEVICE_PROFILE.md](DEVICE_PROFILE.md).

This is a target test environment, not a compatibility guarantee. Root managers, ROMs, kernels, permission prompts, battery interfaces, and process-management behavior vary across devices.

### Roadmap

Development follows dependency order rather than adding AI, voice, and automation features prematurely:

1. **Reliable execution foundations:** capability registry, argument validation, permission gates, task state, and persistence.
2. **Task closure:** observable outcomes, cancellation, verification, failure handling, and safe recovery.
3. **Human collaboration:** pause, user takeover, feedback, and revalidation.
4. **AI integration:** replaceable local / cloud models for understanding and planning, with independent execution authorization.
5. **Memory and skills:** local-first, provenance-aware, inspectable, and revocable.
6. **Cross-app capabilities:** expand only with least privilege and verifiable outcomes.
7. **Voice:** evaluate push-to-talk before wake words and always-on power costs.
8. **Multi-device ecosystem:** Android phone as the first host, gradually connecting other user-owned devices.

See [PRODUCT_GAPS.md](PRODUCT_GAPS.md) and [PROJECT_VISION.md](PROJECT_VISION.md).

### Contributing

Issues and pull requests are welcome, including:

- Reproducible bug reports.
- Device / ROM / Root compatibility feedback.
- Architecture, security, and product proposals.
- Documentation, tests, and code improvements.

When reporting a problem, include the JARVIS version, device model, Android version, ROM, Root solution and version, reproduction steps, and redacted logs where relevant. Never submit passwords, access tokens, one-time codes, account information, or unredacted system logs.

### Project documentation

- [Product vision and architecture principles](PROJECT_VISION.md)
- [Architecture](ARCHITECTURE.md)
- [Security and privacy model](SECURITY.md)
- [Product gaps and roadmap](PRODUCT_GAPS.md)
- [Engineering playbook](ENGINEERING_PLAYBOOK.md)
- [Task recovery](TASK_RECOVERY.md)
- [Device profile](DEVICE_PROFILE.md)
- [Architecture decision records](docs/decisions/)



### 可选 AI 规划 / Optional AI planning

- 在「设置 → 语音与 AI」保存 OpenAI API Key 后启用远程规划；密钥通过 Android Keystore 加密，设置界面可移除密钥。
- 每条聊天任务文本会发送至固定 OpenAI HTTPS API；本地日志、Root 输出、任务历史和设备遥测不会发送。
- AI 仅能提出单步「打开系统设置」或「启动指定应用」建议。计划先展示，用户明确确认后才进入现有授权流程。
- 未配置密钥、网络失败或提案校验失败时使用本地规则规划器。AI 规划目前不支持 Root、Shell、多步骤任务或完整结果验证。
- OpenAI API 可能单独收费；ChatGPT 订阅不包含 API 额度。

After saving an OpenAI API key under Settings → Voice & AI, JARVIS can use the fixed OpenAI HTTPS endpoint for remote planning. The key is encrypted with Android Keystore. Only chat task text and the fixed planner instructions are sent; local logs, Root output, task history and device telemetry are not. The model can propose only one Settings-open or exact app-launch action. JARVIS previews the proposal and requires explicit approval before normal local authorization. Local deterministic planning remains the fallback. Root, shell, multi-step execution and end-to-end outcome verification are not part of this AI slice. OpenAI API usage may incur separate charges and is not included with a ChatGPT subscription.
