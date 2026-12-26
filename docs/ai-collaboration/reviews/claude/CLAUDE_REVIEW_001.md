# CLAUDE-001 独立技术审查

## 1. 元数据

- 日期：2026-12-26；审查者：Claude
- 仓库：beimingyouyu62510/JARVIS-Android
- 审查源码 SHA：`7c4d09ace2aab20b3b7e71683b975952daee2124`（`work/ai-transcript-process-recovery`）
- 审查分支：`ai-review/claude-review-001`（基于 `ai-review/claude-preparation`）
- 报告提交 SHA：文件无法包含自身提交哈希，见交付说明
- 范围：任务书列出的授权、审批、任务生命周期、AI 规划、前台验证与测试。只读，未改生产代码或测试。
- 审查开始时 PR #1：open / Draft / 未合并（GitHub API）

## 2. 结论与理解

JARVIS 是本地优先的 Android 个人助手。当前切片是“单步提案 → 用户确认 → 一次性授权 → 分发 → 可选前台验证”。 在已检查路径中**未发现 P0/P1**，也未发现伪造敏感审批的途径。发现 3 个 P2、3 个 P3。CI 失败根因是测试夹具使用了 Android 时钟，不是授权逻辑错误。

## 3. 验证边界

| 层级         | 状态                                                  |
| ---------- | --------------------------------------------------- |
| 已实现        | 见源码                                                 |
| JVM（项目 CI） | 失败：314 项中 1 项（任务书记录）                                |
| JVM（本次本地）  | 部分子集 61 项（含 3 个临时复现用例），1 项失败即 CI 所报测试。非完整 Gradle 构建 |
| 模拟器        | run 51857333306 成功（任务书与 API 记录）；未下载其报告              |
| 真机         | 未验证                                                 |
| 完整用户旅程     | 未验证                                                 |

本地方法：Kotlin 1.9.24 + JDK 17 + JUnit 4.13.2；`SystemClock` 用抛异常的桩模拟 android.jar，`AppLogger` 用空桩。

## 4. 已确认发现

路径省略前缀 `app/src/main/java/dev/jarvis/android/`。

### CLAUDE-001-P2-01 CI 失败：测试用 registry 调用了未 mock 的 SystemClock

- 证据：`SensitiveActionApprovalRegistry.kt:38` 默认 `SystemClock::elapsedRealtime`；`app/src/test/.../AuthorizedCapabilityGateTest.kt:64` 未注入时钟，`:76` 调用 `issue()` → `cleanupExpired()`（`:158`）。
- 复现：同一异常 `Method elapsedRealtime in android.os.SystemClock not mocked`，栈顶到测试第 76 行。仅注入 `nowMillis = { now }` 的副本通过。
- “Broker 与 registry 时钟不一致”的猜测**不成立**：两者不比较彼此的时间戳。
- 影响：CI 红灯；该断言之后的 bind/confirm 在此测试中从未执行。
- 建议：测试里向 registry 注入同一假时钟。不要开启 `returnDefaultValues`，不要削弱断言。
- 验证：修复后精确 SHA 的完整 CI。状态：UNRESOLVED。

### CLAUDE-001-P2-02 首次授权引导中，AI 审批会在 60 秒后过期

- 证据：`MainActivity.kt:853` 点击确认时签发 ticket；`:909`、`:944` 在弹窗和系统设置期间只保存 ticket；绑定发生在之后的 `AuthorizedTaskCoordinator.kt:142`。`AiTaskPlanning.kt` 中 `ticketTtlMillis = 60_000`。
- 触发：AI 提案启动应用 + 首次前台验证引导，从确认到点“继续”超过 60 秒。阅读说明、去系统设置授权很容易超时。
- 复现：注入时钟推进到 61 秒，结果 `AI_APPROVAL_INVALID`。UI 整条路径为代码推理，未在设备运行。
- 影响：用户点“继续打开”后只看到“操作未获得有效授权”，应用不启动。失败方向安全。
- 建议：超时后明确提示并要求重新确认（生成新提案确认）。延长 TTL 属于安全策略变更，需用户批准。
- 回归测试：引导停留超过 TTL，断言不分发且提示清楚。

### CLAUDE-001-P2-03 持久化失败时，异常会从协调器逃逸

- 证据：`AuthorizedTaskCoordinator.kt:301-307` 的 catch 调用 `reject()`，`:314` 的 `lifecycle.cancel()` 会再次写存储；`:139`、`:150` 同样无保护。调用方 `MainActivity.kt:1110` 没有 try。
- 复现：存储在前两次写入后持续抛 `IOException`，`createAndAuthorize` 向外抛出该异常，快照停在 `VALIDATING`。
- 影响：Android 能力路径在 UI 线程上，预计导致应用崩溃（崩溃本身为推断，未在设备复现）。仍是 fail-closed：没有分发。
- 建议：让 `reject()` 捕获取消写入失败，返回 Rejected 并记录运行时故障；不得伪装为已持久化。

### CLAUDE-001-P3-01 诊断结果前缀显示字面量 `\\n`

- 证据：`MainActivity.kt:2042` 中为 `\\n`。触发：聊天发起的诊断完成。建议改为 `\n`。

### CLAUDE-001-P3-02 AI 审批 TTL 使用墙上时钟

- 证据：`AiProposalApprovalRegistry` 默认 `System::currentTimeMillis`，而敏感审批与 Broker 用 `elapsedRealtime`。
- 影响：时间回拨会延长有效期，前拨会提前失效。仍为一次性且限本进程。建议改用单调时钟，测试注入。

### CLAUDE-001-P3-03 协作与缺口文档过时

- `docs/process/AI_COLLABORATION_PROTOCOL.md` 只写了 ChatGPT 与 Grok，未定义 Claude。
- `PRODUCT_GAPS.md` P1 称 `createAndAuthorize` 硬编码 `approveSensitiveAction=false`；固定 SHA 的 API 已无此参数。

## 5. 假设与设计观察（未列为缺陷）

- **H1（真机待测）：**`DiagnosticTaskRunner` 先取 requestEvidence，再跑两次 probe，之后才授权；Broker 要求证据不超过 5 秒。临时用例确认两次各 3 秒时返回 `ROOT_PERMISSION_REQUIRED`。真实 KernelSU 的 probe 耗时未知。
- **D1（需决定）：**AI 来源的审批在协调器层是可选参数。 `app.launch` 和打开设置为 `READ_ONLY`，省略 `aiProposalApproval` 也会执行；`toCommandAfterUserReview` 只靠布尔值。现有唯一 AI 调用点会传 ticket，未发现绕过。若要结构性保证，应让命令携带来源并在缺少证明时拒绝。
- **测试缺口（P2 级建议）：**`androidTest` 中未搜到“确认并继续”、`showAiPlanReview` 或 `aiProposalApproval`，AI 确认按钮到分发的路径没有插桩测试。

## 6. 检查后未发现实质问题

- 两类证明类型不同；绑定/消费核对进程会话、task、step、能力与参数摘要（敏感审批另核对 challenge），消费即移除。仅阅读代码并运行 registry 测试。
- Broker：Root 预检在消费证明之前；grant 一次性。运行了 Broker 测试。
- Usage Access 同意只写设置项，不进入授权输入。
- 任务 ID 含 UUID；ticket、proof 不持久化。
- AI 校验：独立的 allowlist、Root 与风险检查；端点固定、禁用重定向、响应有上限。
- 验证语义：Intent 接受与前台观察在提示文案中区分，未声称应用内任务完成。

## 7. CI 分析

见 P2-01。GitHub 匿名 API 限流，**未读取到 CI 原始日志**；结论依据源码与本地复现（测试名、行号一致）。插桩成功不能覆盖 JVM 失败。仓库 `@Test` 计数为 314，与 CI 记录一致。

## 8. 与以往结论的差异

- 任务书中“合成时钟不一致”的线索：实际是未注入时钟导致调用 Android 桩。
- 2026-12-25 综合审计的 CI 通过结论针对更早 SHA，不适用于本 SHA。
- PRODUCT_GAPS 的审批缺口描述部分过时（P3-03），但 D1 仍成立。

## 9. 建议下一步（按收益排序）

| # | 动作                                    | 收益       | 风险  | 成本/复杂度 |
| - | ------------------------------------- | -------- | --- | ------ |
| 1 | 修复 P2-01 测试夹具并跑完整 CI                  | 恢复基线     | 低   | 很小     |
| 2 | 处理 P2-02 过期体验并加插桩测试                   | 首个核心旅程可用 | 低到中 | 小      |
| 3 | 处理 P2-03                              | 避免崩溃     | 低   | 小      |
| 4 | 在 OnePlus 9 Pro 跑完整启动应用旅程并记录 probe 耗时 | 补最大证据缺口  | 低   | 中      |
| 5 | 决定 D1 的来源模型                           | 防止今后回归   | 中   | 中      |

架构复杂度相对当前用户可见能力偏高，建议完成第 1–4 项前不扩展 Accessibility 或多步规划。

## 10. 需用户明确批准

TTL 或确认策略变更；风险分类或来源模型变更（D1）；任何权限、持久化、网络或自主性扩展。

## 11. 未检查及原因

- 完整 Gradle 构建、Lint、插桩测试：环境无法访问 Android SDK / Google Maven。
- CI 日志与插桩报告产物：API 限流。
- 真机、KernelSU、真实 Usage Access、真实 OpenAI 请求：无条件。
- Accessibility 脚手架、恢复评审存储、日志导出、UI 样式、KSU 模块、工作流脚本：未深入审查。
- 部分长项目记录只读了开头；ADR 与 README 未在本 SHA 逐篇复核。
