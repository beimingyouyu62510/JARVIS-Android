# JARVIS-Android 独立技术审查 001

## 基本信息

- 仓库：`beimingyouyu62510/JARVIS-Android`
- 审查 SHA：`7c4d09ace2aab20b3b7e71683b975952daee2124`
- SHA 提交主题：`Use monotonic time for sensitive approval expiry`
- 审查分支：`ai-review/mistral-review-001`
- 审查性质：独立源码审查；不修改生产代码，不修改 `main`，不创建 PR。
- 独立性：未读取或依赖其他 AI 的审查报告、结论或建议；结论均来自本次对指定 SHA 源码和测试的直接追踪。

## 执行摘要

本次未发现 P0 或 P1 问题。发现 6 个 P2 问题，其中 3 个是可由代码路径直接确定的缺陷，3 个是需要设备或故障注入进一步验证的设计风险。最重要的发现是：AI Proposal Registry 仍使用 wall-clock 决定审批过期，而当前 SHA 已将 SensitiveActionApprovalRegistry 改为单调时钟；另外，Root 授权证据在多个 probe 之后才使用，且 Coordinator 会取消本应可重试的 challenge。

没有发现模型直接指定 route、risk、Root shell 或绕过 CapabilityRegistry 的路径。Recovery 的普通写前边界和进程重启不自动重放设计也未发现明显突破。

## 审查范围与方法

### 固定审查范围

1. AI 提案审批、AI Proposal Approval Ticket/Proof 的签发、绑定、消费、过期和撤销。
2. SensitiveActionApprovalRegistry 的 ticket/proof 过期、容量、消费和撤销。
3. ExecutionAuthorizationBroker、AuthorizedCapabilityGate、AuthorizedTaskCoordinator 的授权和能力分发边界。
4. TaskLifecycleCoordinator、TaskOrchestrator、TaskSnapshotRepository、TaskSnapshotStorage 和 TaskRecoveryPolicy 的异常、取消、超时、持久化失败和恢复状态转换。
5. MainActivity 中 Usage Access、首次使用提示、系统设置返回、Activity 重建和进程重启流程。
6. Root Diagnostics、Android Intent、completion mailbox、worker/raw thread 和 UI 之间的异步安全。
7. 相关单元测试和 instrumentation 测试是否覆盖上述失败路径。

### 实际检查方法

- 先 `git fetch` 并核验指定 commit，再 `git checkout --detach 7c4d09ace2aab20b3b7e71683b975952daee2124`；审查期间 `HEAD` 始终等于该 SHA。
- 读取关键实现并追踪调用链，不只搜索关键词。
- 检查测试断言与实现是否一致，特别核对 broker 层“可重试”与 coordinator 层“立即取消”的冲突。
- 未读取其他 AI 审查报告；未修改任何生产源码。
- 沙箱没有 `java`、`gradle` 或 `kotlinc`，因此未执行 Gradle Unit Test、Android Lint 或 Instrumentation Test；以下结论均为静态源码审查结论，不冒充动态测试结果。

### 实际检查的主要实现文件

- `app/src/main/java/dev/jarvis/android/AiTaskPlanning.kt`
- `app/src/main/java/dev/jarvis/android/AiPlanningCoordinator.kt`
- `app/src/main/java/dev/jarvis/android/AiProvider.kt`
- `app/src/main/java/dev/jarvis/android/SensitiveActionApprovalRegistry.kt`
- `app/src/main/java/dev/jarvis/android/ExecutionAuthorizationBroker.kt`
- `app/src/main/java/dev/jarvis/android/AuthorizedCapabilityGate.kt`
- `app/src/main/java/dev/jarvis/android/AuthorizedTaskCoordinator.kt`
- `app/src/main/java/dev/jarvis/android/CapabilityRegistry.kt`
- `app/src/main/java/dev/jarvis/android/CapabilityExecutionRouter.kt`
- `app/src/main/java/dev/jarvis/android/LocalTaskPlanner.kt`
- `app/src/main/java/dev/jarvis/android/LocalTaskDispatcher.kt`
- `app/src/main/java/dev/jarvis/android/TaskExecutionCore.kt`
- `app/src/main/java/dev/jarvis/android/TaskLifecycleCoordinator.kt`
- `app/src/main/java/dev/jarvis/android/TaskOrchestrator.kt`
- `app/src/main/java/dev/jarvis/android/TaskRuntime.kt`
- `app/src/main/java/dev/jarvis/android/TaskSnapshotRepository.kt`
- `app/src/main/java/dev/jarvis/android/TaskSnapshotStorage.kt`
- `app/src/main/java/dev/jarvis/android/TaskRecoveryPolicy.kt`
- `app/src/main/java/dev/jarvis/android/TaskRecoveryPresentation.kt`
- `app/src/main/java/dev/jarvis/android/TaskVerificationCoordinator.kt`
- `app/src/main/java/dev/jarvis/android/DiagnosticTaskRunner.kt`
- `app/src/main/java/dev/jarvis/android/DiagnosticCompletionMailbox.kt`
- `app/src/main/java/dev/jarvis/android/RootAccessProbe.kt`
- `app/src/main/java/dev/jarvis/android/RootDiagnosticExecutor.kt`
- `app/src/main/java/dev/jarvis/android/RootProcessLifecycle.kt`
- `app/src/main/java/dev/jarvis/android/RootInvocationGate.kt`
- `app/src/main/java/dev/jarvis/android/RootOutputCapture.kt`
- `app/src/main/java/dev/jarvis/android/RootCommandResult.kt`
- `app/src/main/java/dev/jarvis/android/AndroidCapabilityAdapter.kt`
- `app/src/main/java/dev/jarvis/android/AndroidCapabilityTaskCompletionHandler.kt`
- `app/src/main/java/dev/jarvis/android/AndroidCapabilityCompletionMailbox.kt`
- `app/src/main/java/dev/jarvis/android/AppForegroundObserver.kt`
- `app/src/main/java/dev/jarvis/android/AppForegroundEvidence.kt`
- `app/src/main/java/dev/jarvis/android/AppForegroundVerificationPolicy.kt`
- `app/src/main/java/dev/jarvis/android/AppLaunchPreflightCoordinator.kt`
- `app/src/main/java/dev/jarvis/android/SettingsStore.kt`
- `app/src/main/java/dev/jarvis/android/RecoveryReviewStorage.kt`
- `app/src/main/java/dev/jarvis/android/ChatTranscriptMessages.kt`
- `app/src/main/java/dev/jarvis/android/AccessibilitySessionRegistry.kt`
- `app/src/main/java/dev/jarvis/android/AccessibilityWorkflowRegistry.kt`
- `app/src/main/java/dev/jarvis/android/AccessibilityPostcondition.kt`
- `app/src/main/java/dev/jarvis/android/MainActivity.kt`
- `app/src/main/AndroidManifest.xml`

### 实际检查的主要测试文件

- `app/src/test/java/dev/jarvis/android/AiPlanValidatorTest.kt`
- `app/src/test/java/dev/jarvis/android/AiPlanningCoordinatorTest.kt`
- `app/src/test/java/dev/jarvis/android/SensitiveActionApprovalRegistryTest.kt`
- `app/src/test/java/dev/jarvis/android/ExecutionAuthorizationBrokerTest.kt`
- `app/src/test/java/dev/jarvis/android/AuthorizedCapabilityGateTest.kt`
- `app/src/test/java/dev/jarvis/android/AuthorizedTaskCoordinatorTest.kt`
- `app/src/test/java/dev/jarvis/android/TaskLifecycleCoordinatorTest.kt`
- `app/src/test/java/dev/jarvis/android/TaskLifecyclePersistenceTest.kt`
- `app/src/test/java/dev/jarvis/android/TaskSnapshotRepositoryTest.kt`
- `app/src/test/java/dev/jarvis/android/TaskRetentionCoordinationTest.kt`
- `app/src/test/java/dev/jarvis/android/TaskExecutionCoreTest.kt`
- `app/src/test/java/dev/jarvis/android/TaskVerificationCoordinatorTest.kt`
- `app/src/test/java/dev/jarvis/android/AndroidCapabilityTaskCompletionHandlerTest.kt`
- `app/src/test/java/dev/jarvis/android/AppLaunchExecutionPipelineTest.kt`
- `app/src/test/java/dev/jarvis/android/AppLaunchPreflightCoordinatorTest.kt`
- `app/src/test/java/dev/jarvis/android/AppForegroundVerificationPolicyTest.kt`
- `app/src/test/java/dev/jarvis/android/AppForegroundEvidenceMatcherTest.kt`
- `app/src/test/java/dev/jarvis/android/RootProcessLifecycleTest.kt`
- `app/src/test/java/dev/jarvis/android/RootOutputCaptureTest.kt`
- `app/src/androidTest/java/dev/jarvis/android/TaskRuntimeLifecycleInstrumentedTest.kt`
- `app/src/androidTest/java/dev/jarvis/android/RootProcessLifecycleInstrumentedTest.kt`
- `app/src/androidTest/java/dev/jarvis/android/AppForegroundObserverInstrumentedTest.kt`

## 发现列表

### JARVIS-001 — AI Proposal 审批过期使用 wall-clock，时钟回拨可延长审批有效期

- 严重级别：P2
- 类型：已证实代码缺陷
- 文件和位置：
  - `app/src/main/java/dev/jarvis/android/AiTaskPlanning.kt:155-160`（默认 `nowMillis = System::currentTimeMillis`，ticket TTL 60 秒、proof TTL 30 秒）
  - `AiTaskPlanning.kt:186-196`（ticket `expiresAtMillis = nowMillis() + ticketTtlMillis`）
  - `AiTaskPlanning.kt:219-225`（proof 同样使用 wall-clock）
  - `AiTaskPlanning.kt:232-245,282-285`（consume/cleanup 使用同一 wall-clock）
  - 对比：`SensitiveActionApprovalRegistry.kt:36-43,157-172` 已使用 `SystemClock::elapsedRealtime` 和 `safeExpiry`。
- 相关调用链：
  `MainActivity.addAiPlanReviewCard` 的确认回调（`MainActivity.kt:852-877`）→ `AuthorizedTaskCoordinator.createAndAuthorize`（`AuthorizedTaskCoordinator.kt:46-59`）→ `AiProposalApprovalRegistry.bind/consume` → 授权并执行已验证的非 Root 只读能力。
- 触发条件：签发 ticket/proof 后系统 wall-clock 向后调整，真实经过时间已超过 TTL，但 wall-clock 读数仍小于原来的 `expiresAtMillis`。
- 实际影响：已过期的用户审批可能在同一 process session 内继续被接受，使之前批准的 `android.settings.open` 或 `app.launch` 在之后执行。当前 AI allowlist 只允许非 Root、READ_ONLY 能力，因此不能将其认定为任意代码执行或 Root 权限提升；同时 wall-clock 前推还会造成正常审批提前失效。
- 为什么现有机制无法阻止：ticket/proof 的 process-session 绑定和 one-shot 消费只能防止跨进程或重复消费，不能证明真实 elapsed time；cleanup 和 expiry 比较依赖同一个可回拨的 wall-clock。
- 可复现方式或测试建议：用可变 `nowMillis` 单测。在 `now=100000` 签发 60 秒 ticket，随后模拟真实经过 61 秒但把时钟设回 `now=90000`，当前 `bind` 仍会成功；proof 也可同样构造。现有 `AiPlanValidatorTest.expiresTicketsAndProofs` 只测试向前推进时间。
- 修复建议：改为 `SystemClock::elapsedRealtime`，并采用与 SensitiveActionApprovalRegistry 相同的溢出安全 expiry；增加时钟回拨、前推和溢出边界测试。
- 结论可信度：已证实（静态代码路径；实际设备时钟回拨未执行）。

### JARVIS-002 — Root evidence 在多个 probe 后统一使用，Coordinator 取消本应重试的 challenge

- 严重级别：P2
- 类型：已证实设计缺陷；触发时序高度可能，设备发生频率待验证
- 文件和位置：
  - `app/src/main/java/dev/jarvis/android/DiagnosticTaskRunner.kt:18-26`（request、confirmation、consume 三份 evidence 在进入 authorizeExisting 前全部采集）
  - `app/src/main/java/dev/jarvis/android/AuthorizedTaskCoordinator.kt:109-146`（gate.request/confirm 使用这些 evidence；RootPermissionRequired 时立即 cancelChallenge 和 revokeChallenge）
  - `app/src/main/java/dev/jarvis/android/ExecutionAuthorizationBroker.kt:127-132`（broker 明确注释应保留 challenge 供 fresh evidence 重试）
  - `app/src/main/java/dev/jarvis/android/ExecutionAuthorizationBroker.kt:251`（ROOT_EVIDENCE_TTL_MILLIS = 5000）
  - `app/src/main/java/dev/jarvis/android/RootAccessProbe.kt:28-35,50-60`（probe 及结果时间戳）
- 相关调用链：
  `MainActivity.runDiagnostic` → `TaskRuntime.worker` → `DiagnosticTaskRunner` 的三次 `probe.probe` → `AuthorizedTaskCoordinator.authorizeExisting` → `AuthorizedCapabilityGate.request/confirm/consume` → `ExecutionAuthorizationBroker` 的 freshness 检查。
- 触发条件：Root probe 或其清理耗时较长，导致 evidence 在 gate 实际使用时超过 5 秒；sensitive log capture 会连续采集三份 evidence，最容易触发。
- 实际影响：即使用户已经明确确认，也可能返回 `ROOT_PERMISSION_REQUIRED`，任务被取消，challenge/proof 被撤销，必须重新操作；不会发生未授权执行。Broker 层本来支持在 Root 预检失败后重试，Coordinator 的立即取消逻辑使该保护失效。
- 为什么现有机制无法阻止：freshness 检查本身正确地拒绝过期 evidence，但调用方没有在每次 gate 使用前重新 probe；broker 的“保留 challenge”语义又被 coordinator 的取消逻辑覆盖。
- 可复现方式或测试建议：用延迟 fake probe 或直接构造 fresh requestEvidence/stale confirmationEvidence 调用 coordinator，可得到 `Rejected(ROOT_PERMISSION_REQUIRED)` 和 `CANCELLED`。现有 `AuthorizedTaskCoordinatorTest.failedRootConfirmationCancelsItsPendingChallenge`（约 150-160 行）已经断言这个行为，而 `ExecutionAuthorizationBrokerTest.failedRootPreflightDoesNotConsumeSensitiveChallenge`（291-302 行）断言 broker 可重试，两层测试结论矛盾。
- 修复建议：将 probe 改为 evidence supplier，在 request/confirm/consume 的每次使用前立即获取新鲜 evidence；RootPermissionRequired 时在 challenge TTL 内用新 evidence 重试，不要立即撤销 proof/challenge；统一 broker 和 coordinator 的测试语义。
- 结论可信度：高度可能（代码冲突已证实，真实 Root 延迟触发需要设备验证）。

### JARVIS-003 — AI 审批 ticket 跨 Usage Access 系统设置被持有，正常等待后继续打开会失败

- 严重级别：P2
- 类型：已证实可靠性缺陷
- 文件和位置：
  - `app/src/main/java/dev/jarvis/android/MainActivity.kt:852-877`（AI 确认时签发 ticket）
  - `MainActivity.kt:929-948`（用户选择启用 Usage Access 并前往系统设置，保留原 ticket）
  - `MainActivity.kt:1912-1920` 和 `1958-1966`（返回后继续打开仍使用原 `pendingApproval`）
  - `app/src/main/java/dev/jarvis/android/AiTaskPlanning.kt:159,186-196`（ticket 固定 60 秒 TTL）
  - `app/src/main/java/dev/jarvis/android/AuthorizedTaskCoordinator.kt:46-55`（bind 失败返回 `AI_APPROVAL_INVALID` 并取消任务）
- 相关调用链：
  AI `app.launch` proposal → 用户确认并签发 ticket → first-use Usage Access prompt → `ACTION_USAGE_ACCESS_SETTINGS` → 返回后 post-settings confirmation → `executeCapability` → `createAndAuthorize` → `AiProposalApprovalRegistry.bind`。
- 触发条件：AI 提案触发 app.launch，用户在首次使用提示中选择启用 Usage Access，并在系统设置中停留超过 ticket 的 60 秒 TTL 后点击“继续打开”。本地直接指令没有 AI ticket，不受此问题影响。
- 实际影响：返回后 bind 因过期而失败，任务被取消且应用没有启动；用户必须重新发出指令。这是正常使用时序下的功能失败，不是安全绕过。
- 为什么现有机制无法阻止：ticket 在外部 Activity 中被保留，但没有在返回后的明确确认回调重新签发；Activity 重建时会撤销 ticket 是 fail-closed 的，但同一 Activity 的正常设置返回路径没有等效的 fresh-approval 机制。
- 可复现方式或测试建议：Activity/instrumentation 测试中用可控时钟模拟超过 60 秒的设置返回，或真实等待后点击继续；现有 `TaskRuntimeLifecycleInstrumentedTest` 主要覆盖重建后中断，没有覆盖“正常返回且 ticket 已过期”的成功/失败路径。
- 修复建议：在进入系统设置前结束旧审批，返回后由新的明确确认回调签发新 ticket；或者重新设计 approval context，使 post-settings 的新明确用户确认能够创建 fresh approval。不要简单无限延长 TTL。增加正常返回、超过 TTL 和 Activity 重建三种测试。
- 结论可信度：已证实（调用链和 TTL 可直接确定；未在模拟器上运行）。

### JARVIS-004 — Root 清理只处理直接 Process，清理不确定时仍可写入终态 CANCELLED

- 严重级别：P2
- 类型：设计风险及测试覆盖缺口；设备环境影响待验证
- 文件和位置：
  - `app/src/main/java/dev/jarvis/android/RootDiagnosticExecutor.kt:113-122,129-177`（stopProcess 只记录 cleanup 失败，cancellation 后仍返回 `RootCommandResult.Cancelled`）
  - `app/src/main/java/dev/jarvis/android/RootProcessLifecycle.kt:5-8,10-35`（只 destroy 直接 Process，且注释明确不处理 descendants）
  - `app/src/main/java/dev/jarvis/android/RootCommandResult.kt:17-19`（Cancelled → CANCELLED，Timeout/Interrupted → NEEDS_ATTENTION）
  - `app/src/main/java/dev/jarvis/android/DiagnosticTaskRunner.kt:55-75`（将 verification result 写入生命周期）
  - `app/src/androidTest/java/dev/jarvis/android/RootProcessLifecycleInstrumentedTest.kt:66-71`（测试使用 `exec ... sleep`，没有 shell 子进程）
- 相关调用链：
  用户取消 → `diagnosticCancellationRequested` / `RootCommandExecutor.cancelActive` → `executeFixedScript` 的 `stopProcess/closeReader` → `Cancelled` → `AuthorizedExecutionHandle.completeRootDiagnostic` → `TaskVerificationCoordinator` → `TaskLifecycleCoordinator.recordVerification(CANCELLED)`。
- 触发条件：在 `su -c` shell 已启动子进程（例如 logcat/getprop 等）时取消或超时，直接 su 进程或其子进程不能在 bounded cleanup 内退出。
- 实际影响：可能有 Root 进程/子进程在 UI 已显示 cancelled 后仍继续运行；任务也可能被持久化为 terminal `CANCELLED`，process restart 不会把它转为 `NEEDS_ATTENTION`。当前脚本都是只读诊断，因此不主张这是任意写操作漏洞，但 sensitive logcat capture 的隐私和资源影响需要真机验证。
- 为什么现有机制无法阻止：RootProcessLifecycle 明确不管理 descendants；`stopProcess` 的 false 只写日志，不会改变 result；Cancelled 被映射为终态，缺乏 cleanup-uncertain 状态。
- 可复现方式或测试建议：在真机/KernelSU 上执行包含子进程的固定脚本，取消后检查进程树和 snapshot；或注入 always-alive fake Process 到 executor。现有 instrumentation test 的 `exec` 会替换 shell，不能覆盖 descendant 场景。
- 修复建议：使用 process group/session 或 supervised wrapper 管理整个进程树；cleanup 不确定时返回 `NEEDS_ATTENTION` 或明确 failure，而不是 terminal CANCELLED；增加真实 shell-child instrumentation测试。
- 结论可信度：待验证（代码缺口已证实，实际子进程存活和影响取决于设备/KernelSU）。

### JARVIS-005 — Usage Events 只按 package/时间匹配，不能证明前台事件由 JARVIS 本次启动触发

- 严重级别：P2
- 类型：设计风险及测试覆盖缺口
- 文件和位置：
  - `app/src/main/java/dev/jarvis/android/AndroidCapabilityAdapter.kt:55-57`（在 `dispatchIntent` 之前记录 startedAt）
  - `app/src/main/java/dev/jarvis/android/AppForegroundObserver.kt:59-89`（查询从 startedAt 开始的 UsageEvents，任何匹配事件即 Observed）
  - `app/src/main/java/dev/jarvis/android/AppForegroundEvidence.kt:10-20`（只 filter package、foreground 和 `timestamp >= dispatchStartedAtMillis`）
  - `app/src/main/java/dev/jarvis/android/TaskVerificationCoordinator.kt:120-129`（observedAt >= startedAt → VERIFIED）
  - `app/src/main/java/dev/jarvis/android/MainActivity.kt:1179-1199`（Observed 被写入结果并关闭任务）
  - `app/src/test/java/dev/jarvis/android/AppLaunchExecutionPipelineTest.kt:30-55` 和 `TaskVerificationCoordinatorTest.kt` 中直接注入 foregroundObservedAtMillis 的测试。
- 相关调用链：
  `startActivity` → `AppLaunchDispatched` → 后台 `AppForegroundObserver.awaitForeground` → `AppForegroundEvidenceMatcher` → `AndroidIntentCapabilityVerifier` → `TaskLifecycleCoordinator.recordVerification` → `SUCCEEDED`。
- 触发条件：目标 package 在 4 秒观察窗口内因用户操作、其他组件或系统行为产生 unrelated `ACTIVITY_RESUMED`，或者本次 dispatch 实际未成功打开目标应用但 startActivity 没有抛出异常。
- 实际影响：可能将无关前台事件误认为本次启动成功，将任务标为 `SUCCEEDED/VERIFIED`。文档已经说明不能证明应用内操作完成，但本问题影响的是“本次启动是否成功”这一更基础的结论。
- 为什么现有机制无法阻止：UsageEvents 不提供与本次 Intent 的因果关联 ID；当前 matcher 只检查 package 和时间，startedAt 还早于 dispatch 调用，且使用 wall-clock。
- 可复现方式或测试建议：让 `appLaunchDispatchOverride` 成为 no-op，同时注入目标 package 的后续 UsageEvent，或在观察窗口内手动打开目标应用；当前代码会返回 Observed 并可到达 VERIFIED。现有测试分别验证 timestamp matcher 和真实 home 启动，没有覆盖 unrelated-event 的负面情况。
- 修复建议：至少将 UsageEvents 结果降级为支持性 evidence，保持 `NEEDS_ATTENTION`，除非能建立更强的启动关联；可记录 dispatch completion 和 pre-dispatch baseline，并明确文档限制。增加 unrelated-event 和 no-op-dispatch 测试。
- 结论可信度：高度可能（匹配逻辑已证实，真实系统事件时序需要设备验证）。

### JARVIS-006 — Android capability 授权在 UI 线程执行 fsync，并为每个任务创建无界 closure thread

- 严重级别：P2
- 类型：已证实设计缺陷；ANR/资源耗尽影响待设备验证
- 文件和位置：
  - `app/src/main/java/dev/jarvis/android/MainActivity.kt:1104-1118`（UI 调用 `createAndAuthorize`）
  - `app/src/main/java/dev/jarvis/android/MainActivity.kt:1143-1204`（每个 Android task 启动一个新的 raw `Thread`）
  - `app/src/main/java/dev/jarvis/android/TaskLifecycleCoordinator.kt:159-196`（同步 persistInitial/persistTransition）
  - `app/src/main/java/dev/jarvis/android/TaskSnapshotStorage.kt:129-140`（`stream.fd.sync()` 和 AtomicFile 写入）
  - `app/src/main/java/dev/jarvis/android/MainActivity.kt:1575`（`busy` 单飞只用于 Root diagnostic）
- 相关调用链：
  UI send/click → `executeCapability` → `executeAuthorizedAndroidCapability` → `AuthorizedTaskCoordinator.createAndAuthorize` → `TaskLifecycleCoordinator` 的 PROPOSED/VALIDATING/RUNNING 持久化 → `AtomicFileTaskSnapshotStore.save` 的 fsync；dispatch 后又 `Thread { ... }.start()` 负责 closure/UsageEvents 观察。
- 触发条件：存储较慢时执行 Android capability；或 Usage Access 开启后快速连续提交多个 app.launch/settings 请求。
- 实际影响：授权路径可能阻塞主线程并造成 jank/ANR；每个任务的 closure/观察线程没有共享单飞或上界，快速请求可能造成线程/CPU 资源压力和完成顺序混乱。没有发现因此直接绕过授权的证据。
- 为什么现有机制无法阻止：`@Synchronized` 只串行化访问，不把磁盘 I/O 移出主线程；Root 的 `busy` 不覆盖 Android capability，raw thread 也没有容量限制。
- 可复现方式或测试建议：用慢速 TaskSnapshotStore 测量主线程耗时，并连续触发多个 Android capability requests 检查 active thread 数；现有测试主要使用内存 store，不覆盖 UI 线程和并发 Android 任务。
- 修复建议：将 durable authorization/persistence 移到 worker，同时保持 grant consume、RUNNING write-ahead 和 dispatch 的严格顺序；Android closure/observation 使用有界 executor 或共享 worker，并加入 backpressure 和 UI 并发测试。
- 结论可信度：已证实设计缺陷（主线程 fsync 和 raw thread 创建均可由代码确定；ANR/资源影响需设备测量）。

## 未发现明显问题的领域

- SensitiveActionApprovalRegistry：当前 SHA 使用单调时钟，ticket/proof 的 exact challenge/task/step/capability/arguments 绑定、one-shot consume、capacity 和 revoke 路径未发现明显绕过。
- AuthorizedCapabilityGate / CapabilityExecutionRouter：request 和 consume 都重新 resolve canonical route，AI 无法直接提供 route/risk/timeout；grant 必须在 dispatch 前消费。
- TaskSnapshotRepository / TaskRecoveryPolicy：普通存储失败不会发布 uncommitted 内存状态；RUNNING write-ahead 和进程重启不自动重放的设计未发现明显突破。
- AIProvider / AiPlanValidator：响应 strict parser、allowlist 和固定 HTTPS endpoint 未发现模型直接注入权限或任意 shell 的路径。
- AccessibilitySessionRegistry：production workflow catalog 为空，当前没有可打开的 production UI workflow；未将测试专用 workflow 当作生产能力。

## 未完成的验证

1. 未执行 Gradle Unit Test、Android Lint、assembleDebug 或 Instrumentation Test：沙箱中 `java`、`gradle`、`kotlinc` 均不存在，且仓库没有 Gradle Wrapper。
2. 未在真机或模拟器上验证 KernelSU 进程树清理、Usage Access 真实事件时序、Android 15 UsageEvents 行为。
3. 未执行 wall-clock 回拨、Root probe 延迟、慢存储、写后异常（write-after-commit）和高并发 Android task 的动态故障注入。
4. 未完整运行“AI app.launch approve → Usage Access settings → return → continue”的 Activity 测试；相关结论来自代码调用链和现有测试断言分析。
5. 未读取或使用任何其他 AI 的审查结论，也未修改生产代码。

## 免费额度与任务连续性

- 界面未提供本次任务的剩余免费额度，因此本报告不编造额度数字。
- 本次未触发额度限制，未因额度或上下文限制中断；静态审查已完成并保存报告。
- 实际耗时：约数分钟至十余分钟（沙箱会话时间约 08:02–08:10 UTC；平台未提供精确计时，仅作近似记录）。
- 是否需要付费：本次未遇到付费墙；后续动态 Android 验证可使用项目 CI 或本地 JDK/Android toolchain，本会话不判断必须付费。

## 最终结论

已检查指定 SHA 的真实源码并形成上述代码证据报告。未发现 P0/P1；P2 问题需要优先处理 AI 审批时钟、Root evidence/challenge 语义和 Usage Access 返回审批生命周期。报告只新增在此分支，等待项目总协调员检查，不创建 PR。
