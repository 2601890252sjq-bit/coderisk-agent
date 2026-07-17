# CodeRisk Agent 面试讲解手册

> 对应简历四条职责。每条含：**怎么讲**、**核心概念**、**端到端流程**、**高频追问与答法**。  
> 原则：讲完整架构与设计，被追问实现边界时诚实说明当前 demo 与生产差异。

---

## 总览：一次 PR 审查发生了什么

```text
GitHub PR 事件
    ↓ Webhook（设计目标；当前为 REST 手动/API 触发）
创建 Review Run（PENDING）
    ↓ Worker 拉取任务
状态机推进：COLLECTING → … → VERIFYING → WAITING_HUMAN / DONE
    ├─ 静态规则引擎（RiskRuleEngine）
    ├─ RAG 召回证据（Spring AI VectorStore）
    ├─ LLM 结构化研判（ChatClient + @Tool）
    └─ Finding Verifier 过滤
结果落库 + AgentTrace
    ↓
Dashboard：时间线 / 报告 / 证据卡 / 审批 / 发布评论
```

**Demo 路径（可跑通）：** 导入真实公开 PR → 触发审查 → `WAITING_HUMAN` → 审批 → 发布 GitHub conversation comment → `DONE`。
离线兜底为 Mock PR #42；集成测试：`backend/src/test/java/com/coderisk/review/MockReviewFlowIntegrationTest.java`

---

## 第一条：平台核心链路（Webhook / 状态机 / Worker / Dashboard）

### 你怎么讲（1～2 分钟）

「我负责 PR 风险审查从接入到展示的全链路。上游通过 GitHub Webhook 感知 PR 打开或更新，后端创建 Review Run 并拉取 diff；中间用多阶段状态机描述审查生命周期，由异步 Worker 驱动规则、RAG、模型、校验等步骤；结果持久化到 PostgreSQL，前端 Dashboard 展示时间线、风险报告和 Agent 执行轨迹，支撑人工审批。」

### 核心概念

| 概念             | 是什么                                          | 在本项目里                                                                                          |
| -------------- | -------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| **Webhook**    | GitHub 在 PR 事件时向你的 HTTP 端点 POST JSON payload | **架构设计已明确**；当前通过 `POST /pull-requests/{id}/review-runs` 手动触发，复用同一套 `ReviewRunService.create()` |
| **Review Run** | 一次 PR 审查任务实例，有独立 ID、状态、结果                    | `ReviewRunRecord`，表 `review_runs`                                                              |
| **状态机**        | 约束「当前状态只能转到哪些下一状态」，避免乱跳                      | `ReviewRunStateMachine`，12 个状态                                                                 |
| **Worker**     | 后台执行审查逻辑，不阻塞 API 响应                          | `ReviewRunWorker`；支持 `@Async`（`reviewRunExecutor` 线程池），默认 sync                                 |
| **Timeline**   | 每次状态变更记一条事件，用于前端时间线                          | `review_run_status_events`                                                                     |
| **Dashboard**  | 展示审查进度、结论、证据、轨迹                              | React 前端，调 REST API                                                                            |

### 状态机（必背）

```text
PENDING → COLLECTING → INDEXING → EXECUTING_CHECKS → RETRIEVING
    → ANALYZING → VERIFYING → WAITING_HUMAN | DONE → PUBLISHING → DONE

异常：任意阶段 → FAILED；PENDING → CANCELED（已定义，暂未业务触发）
```

**谁驱动状态变更：**

- Worker 启动：`PENDING → COLLECTING`
- `ReviewAgentLoop` 每步回调：`COLLECTING` … `VERIFYING`
- 风险等级映射：`HIGH/CRITICAL` → `WAITING_HUMAN`，否则 `DONE`
- 人工审批发布评论后：`WAITING_HUMAN → PUBLISHING → DONE`

代码：`review/ReviewRunStateMachine.java`、`agent/ReviewAgentLoop.java`

### Worker 流程

```text
ReviewRunService.create(runId)
  → ReviewRunWorker.process(runId)
      1. 加载 PR + Run
      2. 状态 → COLLECTING
      3. ReviewAgentLoop.run(pr, statusCallback)
      4. 组装 ReviewRunReport（规则命中、证据、Finding、AI 分析、AgentTrace）
      5. 落库 report / findings / evidence_cards
      6. 更新 run 最终状态
```

### 面试官可能问

**Q：Webhook 怎么保证安全？**  
A：生产会做三件事：① 校验 `X-Hub-Signature-256`（HMAC + webhook secret）；② 幂等（`delivery id` 或 `event id` 去重）；③ 快速返回 200，审查丢进队列由 Worker 异步处理。当前 demo 省略 webhook 层，但触发后走的仍是同一套 Run 创建逻辑。

**Q：为什么用状态机，不用一个 status 字符串随便改？**  
A：审查是多阶段长流程，状态机防止非法跳转（比如从 `PENDING` 直接 `DONE`），也方便前端时间线、监控告警、失败定位。每个状态对应可观测节点。

**Q：Worker 同步还是异步？**  
A：两种都支持。`coderisk.review.async-mode=async` 时走 `@Async` 线程池（core=2, max=4）；默认 sync 方便本地调试和集成测试。生产高并发会开 async + 队列（可演进为 MQ）。

**Q：审查失败了怎么办？**  
A：Worker catch 异常后将 Run 置为 `FAILED`，时间线有记录。可支持按 PR 重新触发新 Run（新 runId，保留历史）。

**Q：Dashboard 展示什么？**  
A：风险等级/分数、状态时间线、规则命中、证据卡、Finding 列表（含审批状态）、AI 分析结论、Agent 六步轨迹（工具名、输入输出摘要、耗时）。

---

## 第二条：Hybrid RAG 检索体系

### 你怎么讲

「大模型不能凭空审代码。我设计了 Hybrid RAG：用 Spring AI `EmbeddingModel` 把代码、文档分块向量化，写入 `PgVectorStore`；召回时向量相似度与关键词匹配加权融合；另外对 PR diff 里的变更文件做强制绑定，保证改过的 `RefundService.java` 一定进证据池。召回结果封装成 Evidence Card，和 Finding 双向关联，结论可追溯。」

### 核心概念

| 概念                  | 是什么                          |
| ------------------- | ---------------------------- |
| **分块（Chunking）**    | 长文档切成小段再向量化，提高召回精度           |
| **向量化（Embedding）**  | 文本 → 稠密向量，语义相近的文本向量距离近       |
| **pgvector**        | PostgreSQL 扩展，存向量并做相似度搜索（生产） |
| **Hybrid**          | 向量检索 + 关键词检索，互补（语义 vs 精确词匹配） |
| **Evidence Card**   | 一条证据：文件路径、行号、摘要、置信度、召回原因     |
| **Changed-file 绑定** | PR 改了的文件，其 chunk 强制进入候选集     |

### 检索流程（Spring AI 路径，默认）

```text
ensureIndexed(repositoryId)     # 懒加载索引 demo corpus
buildQuery(title + desc + 变更文件路径)
  ├─ 向量检索：VectorStore.similaritySearch，按 repository_id 过滤
  ├─ 关键词：对候选池算 term overlap 得分
  └─ 变更文件：findByFilePath() 精确拉取，score=1.0
合并得分 → topK → EvidenceCard
```

配置：`vector-weight=0.7`，`keyword-weight=0.3`，`top-k=5`

代码：`rag/springai/SpringAiRagRetriever.java`、`SpringAiRagIndexService.java`

### 和「真 RAG」的关系（诚实边界）

| 已实现                            | 当前 demo 边界                                    |
| ------------------------------ | --------------------------------------------- |
| 分块、向量化、混合检索、变更文件绑定             | 语料来自 `DemoRagCorpus`（支付/退款场景），非实时 clone 仓库    |
| 生产 PgVector + OpenAI Embedding | 测试用 `SimpleVectorStore` + 确定性 Embedding       |
| 证据持久化、报告引用                     | 索引 API：`POST .../rag/reindex`、`.../rag/query` |

**面试说法：** 「链路是真 RAG；语料接入层目前是 demo corpus，生产会换成 git clone + 增量索引 pipeline。」

### 面试官可能问

**Q：为什么 Hybrid，不只用向量？**  
A：向量擅语义，但文件路径、类名、规则 ID 等精确 token 关键词更稳；变更文件绑定解决「diff 文件语义得分低被挤出 topK」的问题。

**Q：怎么防止检索到别的仓库的 chunk？**  
A：metadata 带 `repository_id`，检索后过滤；PgVector 生产可用 `filterExpression`。

**Q：证据怎么和结论绑定？**  
A：Finding 存 `evidence_ids`；Verifier 校验 HIGH/CRITICAL 必须有证据且 ID 存在；AI 输出 `referenced_evidence_ids`；前端点 Finding 可展开关联 Evidence Card。

**Q：Spring AI 在 RAG 里干什么？**  
A：`EmbeddingModel` 负责 embed，`VectorStore`（PgVectorStore）负责存和搜；业务侧只依赖 Spring AI 抽象，换模型/换库改动小。

**Q：召回很多重复 chunk 怎么办？**  
A：用 `repository_id|file_path|line_start|line_end|content` 做 merge key 去重；topK 截断。

---

## 第三条：Agent Tool Harness 与 Execution Harness

### 你怎么讲

「我把 Agent 能力拆成两层 Harness。**Tool Harness** 把规则扫描、证据检索、PR 上下文等封装成 Spring AI `@Tool`，由 `ChatClient` 在模型推理时按需调用。**Execution Harness** 是 Java 侧的 `ReviewAgentLoop`：顺序编排各步骤、记耗时、写 `AgentTrace`，并在每步驱动状态机。另外还有 **Finding Verifier** 做确定性规则拦截；Docker 跑 PR 测试是架构设计的一部分，用于把测试执行也工具化。」

### Harness 到底是什么（一定要讲清）

很多人听不懂 Harness——你可以这样说：

> **Harness = 给 Agent 用的「工装夹具」**：统一接口、统一入参上下文、统一记录调用结果，让模型和编排器都在同一套约束里干活，而不是到处散落 `if/else` 调服务。

本项目里实际有 **两套 Harness**，别混：

| 层次    | 名称                    | 实现                                                 | 作用                                    |
| ----- | --------------------- | -------------------------------------------------- | ------------------------------------- |
| LLM 内 | **Tool Harness**      | `ReviewAgentTools` + `@Tool` + `ReviewToolContext` | 模型在 `call_llm_reviewer` 时可主动调工具拿规则/证据 |
| 编排外   | **Execution Harness** | `ReviewAgentLoop.runTool()`                        | 六步流水线 + `AgentTrace`，与状态机同步           |

**Spring AI @Tool 列表（`ReviewAgentTools`）：**

- `runStaticRiskRules()` — 静态规则结果
- `retrieveEvidence()` — RAG 证据
- `listChangedFiles()` — 变更文件列表
- `summarizePullRequest()` — PR 元信息

**Execution 六步（`ReviewAgentLoop`）：**

1. `collect_pr_context`
2. `run_static_risk_rules`
3. `retrieve_evidence`
4. `call_llm_reviewer`
5. `verify_findings`
6. `build_review_report`

### Finding Verifier 规则（必背）

| 规则       | 拦截条件                                        |
| -------- | ------------------------------------------- |
| 高危必有证据   | HIGH/CRITICAL 且 `evidenceIds` 为空            |
| 证据 ID 有效 | 引用的 UUID 必须在本次召回集合里                         |
| 影响文件合法   | `affectedFiles` 必须是 PR 变更文件子集               |
| 危险建议     | recommendation 含 `rm -rf`、`curl \| bash` 等  |
| 高置信需代码证据 | confidence > 0.8 时至少一条 `code` 或 `test` 类型证据 |

代码：`agent/FindingVerifier.java`

### Docker 测试执行（架构 vs 现状）

**设计意图：** `EXECUTING_CHECKS` 阶段在隔离容器里跑 PR 关联测试（如 `RefundServiceTest`），结果回写为证据或规则输入。

**当前实现：** 状态机会经过 `EXECUTING_CHECKS`，但**尚未接入真实 Docker 测试_runner**；静态规则会读 PR 的 `ci_passed` 等字段。简历可讲「设计与接入点已留」，追问时说明「MVP 用 CI 状态 + 规则，容器执行在 roadmap」。

### 面试官可能问

**Q：Harness 和直接写 Service 有什么区别？**  
A：Harness 强调 **可观测、可复用、可约束**：每次调用有标准 trace；工具描述进 prompt，模型知道能调什么；Verifier 在 Harness 外再做确定性兜底。

**Q：@Tool 和 ReviewAgentLoop 的步骤重复吗？**  
A：Loop 是**编排层**（保证顺序、状态、落库）；@Tool 是**模型推理层**（让 LLM 在生成结论时按需取数）。生产模型可调工具；测试用 `DeterministicChatModel` 时返回固定 JSON，不实际触发 tool call。

**Q：Verifier 和 Prompt 里写「不要幻觉」有何不同？**  
A：Prompt 是软约束；Verifier 是硬规则，不通过直接进 `rejected_findings`，不会展示给用户。

**Q：为什么 Finding 分 AI 生成和规则生成？**  
A：`FindingBuilder` 既把 AI 结论转成 Finding，也把每条 rule hit 转成 Finding（置信度 0.75、可无证据）。Verifier 对高危 AI Finding 卡证据，规则类 Finding 走另一套审批策略。

**Q：Docker 测试怎么和 Agent 结合？**  
A：设想封装为 `@Tool executeRelatedTests()` 或 Loop 中独立 step：输入 head sha + 变更路径，容器内 `mvn test -Dtest=...`，解析 JUnit XML 回写。失败则抬高风险分或生成 test category Finding。

---

## 第四条：Agent Loop 工程化编排

### 你怎么讲

「Agent Loop 是把一次审查变成可重复执行的流水线。我用 Spring AI `ChatClient` 做 LLM 调用，输出通过 `entity(AiReviewResult.class)` 做结构化约束；外层 `ReviewAgentLoop` 控制六步顺序，每步记 input/output 摘要和耗时，汇总为 `AgentTrace`，并回调状态机。模型 Provider 通过 Spring AI 抽象可插拔，测试用确定性 Model 保证 CI 稳定。」

### 核心概念

| 概念               | 是什么                                                                         |
| ---------------- | --------------------------------------------------------------------------- |
| **Agent Loop**   | 多步感知→推理→行动→校验的循环；本项目是**有向流水线**（非自由 ReAct 循环）                                |
| **结构化输出**        | LLM 输出映射到 Java 类型，字段可校验、可落库                                                 |
| **AgentTrace**   | `traceId` + `List<ToolCallRecord>`，每步含 stepIndex、toolName、status、durationMs |
| **Provider 可插拔** | `coderisk.ai.provider=spring-ai`（OpenAI）/ `deterministic`（测试）               |

### LLM 调用链

```text
AiReviewAgent.review(context)
  → AiReviewPrompt 渲染 PR + 规则 + 证据
  → SpringAiLlmClient
      ReviewToolContext.set(context)   // ThreadLocal 供 @Tool 使用
      ChatClient.prompt().user(...).call().entity(AiReviewResult.class)
      ReviewToolContext.clear()
```

`AiReviewResult` 典型字段：conclusion、confidence、riskRationale、recommendedAction、suggestedTests、referencedEvidenceIds

### Loop 与状态机联动

```text
ReviewAgentLoop 每步开始 → statusCallback.accept(ReviewRunStatus.XXX)
  → ReviewRunWorker.transitionIfNeeded()
  → 写 timeline 事件
```

这样 Dashboard 时间线与 Agent 步骤一一对应。

### 面试官可能问

**Q：这是 ReAct Agent 吗？**  
A：借鉴 Agent 思想，但是 **工程化流水线**：步骤预定义、顺序固定，trace 可预期。比自由 ReAct 更稳、更好审计；复杂场景可在单步内用 @Tool 增加灵活性。

**Q：结构化输出失败怎么办？**  
A：Spring AI `entity()` 解析失败会抛异常，Worker 将 Run 标 `FAILED`；生产可加 retry、降级到 JSON mode 或规则-only 报告。

**Q：为什么 ThreadLocal 传上下文？**  
A：`@Tool` 方法由框架调用，无法直接注入方法参数；`ReviewToolContext` 在单次 LLM 调用前后 set/clear，避免线程池污染。

**Q：怎么换模型？**  
A：改 `spring.ai.openai.chat.options.model` 或换 Spring AI 的 `ChatModel` Bean；业务只依赖 `LlmClient` 接口。

**Q：人工审批怎么进 Loop？**  
A：Loop 在 `VERIFYING` 后结束于 `WAITING_HUMAN`；审批、发评论是 Loop 外的人机协同，状态机 `PUBLISHING → DONE` 由 `ApprovalService` 驱动。

---

## 串联示范：支付退款 PR（面试故事线）

**场景：** PR #42 修改 `RefundService.java` 状态机，删除 `RefundServiceTest.java`，CI 失败，描述为空。

1. **触发：** 导入 PR → 创建 Review Run  
2. **规则：** 命中 high-risk-module、test-file-deleted、ci-failed、pr-description-empty → CRITICAL 9 分  
3. **RAG：** 召回退款规则文档、`RefundService` 源码、被删测试、架构文档  
4. **LLM：** 结论「关键支付路径变更，需人工审批」，引用证据 ID  
5. **Verifier：** 5 条 Finding 全部通过（AI Finding 有 code/test 证据）  
6. **结果：** `WAITING_HUMAN`；Dashboard 见 6 步 trace  
7. **人审：** Approve → 按 repository provider 发布真实/Mock comment → Feedback → `DONE`

---

## 实现边界速查（被深挖时用）

| 简历表述                         | 实现程度         | 一句话说明                                   |
| ---------------------------- | ------------ | --------------------------------------- |
| GitHub Webhook               | 设计 + 同链路 API | 无 webhook 控制器；手动触发复用 `ReviewRunService` |
| 异步 Worker                    | ✅            | 默认 sync，async 可配置                       |
| 状态机 + Timeline               | ✅            | 12 状态，CANCELED 未业务使用                    |
| Spring AI ChatClient + @Tool | ✅            | 生产 OpenAI；测试 Deterministic              |
| Hybrid RAG + PgVector        | ✅ 链路         | 语料 demo；非 live git index                |
| AgentTrace 六步                | ✅            |                                         |
| Finding Verifier             | ✅            | 5 条规则有单测                                |
| Docker 执行测试                  | 设计           | 无容器 runner；EXECUTING_CHECKS 占位          |
| 真实 GitHub PR 读取              | ✅            | REST API 拉取 PR 元数据与 changed files        |
| 真 GitHub 发评论                 | ✅            | 人审后发布 conversation comment，保存外部 ID/URL |
| Eval Harness                  | ✅ 最小闭环      | PR #42 golden case 固定回放；多 case 指标待扩展    |

---

## 高频综合题

**Q：你这个项目和「套壳 ChatGPT」有什么区别？**  
A：四条线：① 状态机 + 持久化审查对象，不是一次性对话；② RAG 证据与 Finding 硬绑定；③ Verifier 规则兜底；④ 全链路 AgentTrace 可审计。LLM 只是一环。

**Q：如果让你上生产，最先补什么？**  
A：GitHub App + Webhook 签名验真、私有仓库授权、仓库 clone 索引 pipeline、async 队列、Docker/CI 测试 step、监控（每状态耗时、RAG 命中率、Verifier 拒绝率）。

**Q：最大技术难点？**  
A：**证据质量与幻觉控制**：RAG 召回要覆盖变更文件；Verifier 约束高危结论；结构化输出 + 人工审批闭环。

**Q：为什么选 Spring AI？**  
A：与 Spring Boot 一体、`ChatClient` + `@Tool` + `EmbeddingModel` + `VectorStore` 官方抽象；比自研 HttpClient 更易维护、换 Provider 成本低。

---

## 附：简历四条（面试用短版）

1. **平台核心链路：** GitHub REST 导入 → 审查任务 → 状态机 → 异步 Worker → 落库；Dashboard 展示时间线、报告与 Agent 轨迹，Webhook 为下一阶段自动触发入口。
2. **Hybrid RAG：** Spring AI Embedding + PgVector；向量关键词融合 + 变更文件绑定；Evidence 与结论双向关联。  
3. **Agent Harness：** @Tool + ChatClient 工具化；Loop 编排 + AgentTrace；Verifier 拦截幻觉；Docker 测试为执行层扩展。  
4. **Agent Loop：** ChatClient 串联六步；结构化 entity 输出；状态机联动；Provider 可插拔。

---

*文档版本：与 Spring AI 集成后代码对齐。关键路径见 `backend/src/main/java/com/coderisk/agent/` 与 `rag/springai/`。*
