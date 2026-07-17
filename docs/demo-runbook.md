# CodeRisk Agent 五分钟演示手册

## 演示前准备

1. 准备一个公开 GitHub 仓库及一个未关闭的 Pull Request。
2. 创建 Fine-grained personal access token，仅授权演示仓库，并开启 Pull requests 读写权限。
3. 复制环境模板并填写 Token：

```powershell
Copy-Item .env.example .env
```

```text
GITHUB_TOKEN=github_pat_xxx
```

Token 只保存在本地 `.env`，不要提交、截图或粘贴到演示材料中。

## 启动

```powershell
.\scripts\demo-start.ps1
```

确认以下地址可访问：

- Dashboard：`http://127.0.0.1:5173`
- Backend health：`http://127.0.0.1:8080/api/v1/health`

## 五分钟讲解顺序

### 0:00–0:45 项目目标

说明 CodeRisk Agent 不是单次 LLM 对话，而是一条可追踪的 PR 风险审查流水线：

```text
GitHub PR → 确定性规则 → RAG 证据 → Agent 研判
→ Finding Verifier → 人工审批 → GitHub 评论
```

### 0:45–1:30 导入真实 PR

在 Dashboard 填写：

- GitHub owner
- Repository name
- Pull request number

点击 **Run GitHub review**。说明后端通过 GitHub REST API 拉取 PR 元数据与 changed files，并用 provider adapter 映射到统一领域模型。

### 1:30–2:45 查看审查过程

依次展示：

- Review Timeline：状态机推进过程
- Rule hits：确定性风险信号
- Evidence：RAG 召回证据
- AI Analysis：结构化模型输出
- Agent Trace：六步工具调用轨迹

强调规则、RAG、LLM 与 Verifier 各自边界，避免把所有判断交给模型。

### 2:45–3:45 人工审批与真实评论

选择一条 Finding：

1. 点击 **Approve**。
2. 点击 **Publish comment**。
3. 打开返回的 `published_url`，确认 GitHub PR 出现 conversation comment。

说明系统先调用 GitHub，成功后才保存 external comment ID/URL；失败时不会把本地记录标记成已发布，并允许重试。

### 3:45–4:30 Eval 闭环

点击 **Useful**，展示生成的 `eval_case_id`。说明线上反馈可沉淀为评测样本，当前 golden harness 固定回放 PR #42：

```powershell
.\scripts\eval-run.ps1
```

评测固定校验风险等级、风险分、Finding 数量、规则命中和 Agent 工具调用顺序。

### 4:30–5:00 工程边界

诚实说明当前边界：

- 已实现真实公开 PR 读取和真实 conversation comment。
- Webhook、GitHub App、私有仓库和代码行内评论尚未实现。
- PR #42 Mock 流程保留为离线兜底。
- GitHub Actions 会运行后端、前端和 golden eval。

## 离线兜底

如果现场网络或 GitHub Token 异常，点击 **Run mock review**。Mock PR #42 使用 deterministic 模型和固定语料，仍可完整展示规则、RAG、Agent、审批、反馈和 Eval 流程。

## 演示前自检

```powershell
.\scripts\demo-smoke.ps1
```

自检应完成 PostgreSQL 健康检查、后端测试、前端测试与前端生产构建。
