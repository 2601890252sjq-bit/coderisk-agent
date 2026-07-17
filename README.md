# CodeRisk Agent

AI PR risk review platform built with a separated Java/Spring Boot backend and React frontend.

## Structure

```text
coderisk-agent/
  backend/    Spring Boot API
  frontend/   React Dashboard
  scripts/    local helper scripts
```

## Current Slice

Implemented:

- Backend Spring Boot skeleton.
- `/api/v1/health` endpoint.
- Review Run status enum, state machine, async worker, and timeline events.
- Deterministic risk rule engine.
- Mock GitHub adapter and mock PR import flow.
- Review Run creation with risk report output.
- Spring AI RAG with `EmbeddingModel`, `VectorStore` (PgVector in production, in-memory in tests), hybrid vector + keyword retrieval, and changed-file evidence binding.
- Spring AI Agent with `ChatClient`, `@Tool`, and structured output (`AiReviewResult`).
- Java agent loop with tool-call trace and Finding verifier.
- Structured Findings with evidence links.
- Finding-level approval, mock comment publishing, and feedback.
- Eval case stub creation from useful feedback.
- PostgreSQL/Flyway persistence for repositories, PRs, review runs, reports, evidence cards, findings, feedback, and published comments.
- React Dashboard shell.
- Frontend mock review flow with timeline, findings, approval, publish, and feedback actions.

## Local Tooling

This workspace keeps Java and Maven local to the project:

```text
.tools/jdk-21
.tools/maven
```

They are ignored by git and do not require global installation.

## Commands

Start local infrastructure:

```powershell
docker compose up -d postgres
```

Run backend tests:

```powershell
.\scripts\backend-test.ps1
```

Run frontend tests:

```powershell
cd frontend
npm test
```

Build frontend:

```powershell
cd frontend
npm run build
```

Start backend:

```powershell
.\scripts\backend-dev.ps1
```

The backend defaults to:

```text
DATABASE_URL=jdbc:postgresql://localhost:5432/coderisk
DATABASE_USERNAME=coderisk
DATABASE_PASSWORD=coderisk
```

Flyway applies schema migrations automatically on startup. Backend tests use H2 in PostgreSQL compatibility mode.

Start frontend:

```powershell
cd frontend
npm run dev
```

Frontend dev server defaults to:

```text
http://127.0.0.1:5173
```

Backend API defaults to:

```text
http://127.0.0.1:8080/api/v1/health
```

## AI Provider (Spring AI)

Production uses Spring AI OpenAI integration:

```text
CODERISK_AI_PROVIDER=spring-ai
OPENAI_API_KEY=your-api-key
OPENAI_MODEL=gpt-4o-mini
```

Tests use a deterministic `ChatModel` so no external API calls are required:

```text
CODERISK_AI_PROVIDER=deterministic
```

The review agent is built on Spring AI `ChatClient` with `@Tool` methods for PR context, static rules, and evidence retrieval. Structured review output is parsed via `ChatClient.call().entity(AiReviewResult.class)`.

## RAG Provider (Spring AI)

Production defaults to Spring AI vector store backed by PostgreSQL pgvector:

```text
CODERISK_RAG_PROVIDER=spring-ai
CODERISK_RAG_VECTOR_STORE=pgvector
```

Tests use an in-memory `SimpleVectorStore`:

```text
CODERISK_RAG_PROVIDER=spring-ai
CODERISK_RAG_VECTOR_STORE=memory
```

Retrieval combines vector similarity, keyword overlap, and mandatory changed-file binding from the indexed corpus.

Legacy hybrid JDBC/pgvector mode remains available as a fallback:

```text
CODERISK_RAG_PROVIDER=hybrid
```

Manual corpus operations:

```text
POST /api/v1/repositories/{repositoryId}/rag/reindex
POST /api/v1/repositories/{repositoryId}/rag/query
```

## Architecture Direction

The MVP will grow in this order:

1. Mock GitHub adapter and mock PR dataset.
2. Review Run creation and state timeline.
3. Risk rule report.
4. Spring AI review agent (`ChatClient` + `@Tool` + structured output).
5. Java Agent Loop and Tool Harness.
6. Finding verifier, approval, mock comment publishing, and feedback.
7. Evidence-driven RAG with Spring AI + PostgreSQL pgvector.
8. Real GitHub API and webhook integration.
9. Eval Harness.
