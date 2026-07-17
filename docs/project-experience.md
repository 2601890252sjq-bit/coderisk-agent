# CodeRisk Agent — 完整项目经历（简历版）

---

## 一、简历直接粘贴版（紧凑）

**CodeRisk Agent｜AI PR 风险审查平台**  
*Java 后端开发（可改为：全栈 / 后端负责人）｜20XX.XX – 20XX.XX*

面向研发团队 PR 合并前的自动化风险审查场景，构建「事件接入 → 规则评估 → RAG 证据召回 → LLM 研判 → 人工审批」全链路平台，降低高危变更误合并与审查结论不可追溯问题。

**技术栈：** Java 21、Spring Boot 3、Spring AI（ChatClient / @Tool / EmbeddingModel / PgVectorStore）、PostgreSQL + pgvector、Flyway、React 18、TypeScript、Vite、Docker

**工作职责：**

- 负责 GitHub REST 接入 → 审查任务 → 状态机 → 异步 Worker → 落库全链路；Dashboard 展示时间线、报告与 Agent 轨迹，预留 Webhook 自动触发入口。
- 基于 Spring AI 构建 Hybrid RAG：Embedding + PgVector 分块索引，向量与关键词融合召回，变更文件强制绑定，Evidence 与结论双向关联。
- 以 @Tool + ChatClient 封装 Agent 工具集，Loop 编排 + AgentTrace 可观测；Finding Verifier 拦截无效证据与危险建议。
- ChatClient 串联多步审查 Loop，结构化输出对接 Verifier，与状态机联动；模型 Provider 可插拔。

**项目成果：** 实现 PR 审查全流程自动化与可审计闭环；高危 Finding 强制证据绑定 + 人工审批；Agent 六步轨迹全记录，支撑问题回溯与模型效果迭代。

---

## 二、完整版（投递 / 面试准备）

### 1. 基本信息

| 项        | 内容                        |
| -------- | ------------------------- |
| **项目名称** | CodeRisk Agent            |
| **项目类型** | 企业级 AI 工程平台 / DevOps 质量门禁 |
| **项目角色** | 核心后端开发（可按实际填写：独立负责 / 主程）  |
| **项目周期** | 20XX.XX – 20XX.XX（请按实际填写） |
| **团队规模** | X 人（请按实际填写）               |

---

### 2. 项目简述

CodeRisk Agent 是一套 **AI 驱动的 Pull Request 风险审查平台**，服务于代码合并前的质量与合规把关。系统在 PR 事件触发后自动拉取 diff、运行静态风险规则，并通过 Hybrid RAG 从仓库代码、业务文档、测试片段中召回相关证据，再由 Spring AI Agent 生成结构化审查结论；经 Finding Verifier 校验后进入人工审批，最终可发布审查意见并收集反馈用于持续优化。

平台采用 **前后端分离架构**：Spring Boot 提供 REST API 与 Agent 编排，React Dashboard 展示审查时间线、风险报告、证据卡与 Agent 执行轨迹，实现审查过程 **可自动化、可追溯、可审计**。

---

### 3. 业务背景与价值

**背景：** 中大型团队在 PR 审查中常遇到三类问题——  
① 高危模块（支付、权限等）变更依赖人工经验，易遗漏；  
② 审查意见缺少代码/文档依据，难以追溯；  
③ 大模型直接给结论，幻觉与误报难控制。

**价值：**

- 将 PR 审查从「纯人工」升级为「规则 + 证据 + 模型 + 人工」分层把关
- 每条高危 Finding 绑定 Evidence Card，满足审计与合规要求
- Agent 全链路轨迹落库，便于复盘与模型迭代

---

### 4. 技术栈

#### 后端

| 类别         | 技术                                                                 |
| ---------- | ------------------------------------------------------------------ |
| 语言 / 框架    | Java 21、Spring Boot 3.3                                            |
| AI / Agent | Spring AI 1.0（ChatClient、@Tool、EmbeddingModel、PgVectorStore、结构化输出） |
| 数据层        | PostgreSQL、pgvector、Spring JDBC、Flyway                             |
| 异步         | Spring @Async、自定义线程池                                               |
| 测试         | JUnit 5、Spring Boot Test、H2（PostgreSQL 兼容模式）                       |
| 构建         | Maven                                                              |

#### 前端

| 类别  | 技术                     |
| --- | ---------------------- |
| 框架  | React 18、TypeScript    |
| 构建  | Vite 5                 |
| 测试  | Vitest、Testing Library |

#### 基础设施

| 类别   | 技术                                    |
| ---- | ------------------------------------- |
| 容器   | Docker Compose（PostgreSQL + pgvector） |
| 版本管理 | Git                                   |

---

### 5. 系统架构（简述）

```text
┌─────────────┐     ┌──────────────────────────────────────────┐
│ GitHub PR   │────▶│ Spring Boot API                          │
│ Webhook     │     │  ReviewRunService → ReviewRunWorker      │
└─────────────┘     │    ├─ RiskRuleEngine（静态规则）            │
                    │    ├─ SpringAiRagRetriever（Hybrid RAG）   │
                    │    ├─ ChatClient + @Tool（LLM 研判）       │
                    │    └─ FindingVerifier（结论校验）          │
                    └──────────────┬───────────────────────────┘
                                   ▼
                    ┌──────────────────────────────────────────┐
                    │ PostgreSQL + pgvector                     │
                    │  review_runs / findings / evidence_cards  │
                    └──────────────┬───────────────────────────┘
                                   ▼
                    ┌──────────────────────────────────────────┐
                    │ React Dashboard                           │
                    │  时间线 / 报告 / 证据 / 审批 / AgentTrace  │
                    └──────────────────────────────────────────┘
```

---

### 6. 核心模块

| 模块                     | 说明                                        |
| ---------------------- | ----------------------------------------- |
| **事件接入与任务调度**          | PR 事件创建 Review Run，异步 Worker 驱动审查，不阻塞 API |
| **多阶段状态机**             | 12 态生命周期（收集中 → 检索 → 分析 → 校验 → 待人工 → 完成）   |
| **静态风险规则引擎**           | 高危模块、测试删除、CI 失败、PR 描述缺失等规则打分              |
| **Hybrid RAG**         | 分块向量化 + 向量/关键词融合 + PR 变更文件强制召回            |
| **Spring AI Agent**    | ChatClient 调度 @Tool，结构化输出 AiReviewResult  |
| **Agent Loop + Trace** | 六步流水线，每步记录输入/输出/耗时                        |
| **Finding Verifier**   | 证据有效性、影响范围、危险建议等硬规则拦截                     |
| **人机协同**               | Finding 级审批、评论发布、反馈收集                     |
| **Dashboard**          | 审查全流程可视化                                  |

---

### 7. 工作职责（详细版）

**（1）平台核心链路**  
负责 GitHub REST 导入 → 审查任务 → 状态机 → 异步 Worker → 落库全链路；真实 PR changed files 自动拉取，审查进度与结果持久化，Dashboard 展示时间线、报告与 Agent 轨迹。

**（2）Hybrid RAG**  
基于 Spring AI `EmbeddingModel` + `PgVectorStore` 做代码/文档分块向量化；向量与关键词融合召回，结合 PR 变更文件匹配证据，Evidence Card 与风险结论双向绑定，输出可追溯。

**（3）Agent Harness**  
用 Spring AI `@Tool` + `ChatClient` 封装规则扫描、证据检索、模型调用与结果校验；Finding Verifier 拦截无效证据与危险建议，控制幻觉误报。

**（4）Agent Loop**  
`ChatClient` 串联规则 → RAG → 结构化研判 → Verifier → 报告，每步记 AgentTrace 并与状态机同步；结构化输出对接校验，模型 Provider 可插拔。

---

### 8. 项目成果（可按实际调整数字）

- 打通 **PR 审查全链路**：从任务创建到报告输出、人工审批、状态完结
- 实现 **Hybrid RAG 证据召回**，向量 + 关键词 + 变更文件三路融合
- 建立 **Agent 可观测体系**：六步 AgentTrace，每步耗时与摘要可回溯
- **Finding Verifier** 对高危结论强制证据绑定，拦截危险建议类幻觉
- 后端 **30+ 单元/集成测试** 覆盖核心链路（GitHub Adapter、Agent Loop、RAG、审查流程、Golden Eval）
- Dashboard 支持 **时间线、Finding 审批、反馈** 等人机协同能力

---

### 9. 个人贡献（示例表述，请按实际删改）

- 独立设计并实现 Review Run 状态机与 Worker 编排框架
- 主导 Spring AI 接入，替换自研 HttpClient，统一 Chat / Embedding / VectorStore
- 设计 Hybrid RAG 检索策略与 changed-file 强制绑定机制
- 实现 FindingVerifier 规则体系与 AgentTrace 落库方案
- 接入真实 GitHub PR 读取与 conversation comment，保留 Mock PR 作为离线回归兜底
- 建立 PR #42 golden Eval，固定校验风险结论、规则命中与 Agent 工具轨迹

---

### 10. 面试一句话介绍

> 「这是一个 AI PR 风险审查平台。PR 进来后走状态机和 Worker，先做规则打分，再用 Spring AI 做 RAG 召回证据，ChatClient 出结构化结论，Verifier 校验后进人工审批；全程 AgentTrace 落库，前端能看时间线和证据链。」

---

### 11. 实现边界说明（仅面试自用，勿写进简历）

| 能力                                       | 状态                   |
| ---------------------------------------- | -------------------- |
| 状态机、Worker、Agent Loop、Verifier、Spring AI | ✅ 已实现                |
| Hybrid RAG + PgVector                    | ✅ 链路已实现（demo 语料）     |
| 真 GitHub API                             | ✅ 公开 PR 读取与 conversation comment |
| GitHub Webhook                            | 架构设计，当前 Dashboard/REST 手动触发 |
| Docker 内执行 PR 测试                         | 架构预留，尚未接入            |
| Eval Harness                             | ✅ 单 golden case；多 case 指标待扩展 |

---

*配套文档：[interview-guide.md](./interview-guide.md)*
