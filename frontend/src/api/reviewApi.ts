interface ApiResponse<T> {
  data: T;
  request_id: string;
}

interface ApiErrorResponse {
  error?: {
    code?: string;
    message?: string;
  };
  request_id?: string;
}

interface RepositoryResponse {
  id: string;
}

interface PullRequestResponse {
  id: string;
  number: number;
  title: string;
}

interface ReviewRunResponse {
  id: string;
  status: string;
}

export interface RuleHit {
  rule_id: string;
  title: string;
  score: number;
  reason: string;
}

export interface EvidenceCard {
  id: string;
  source_type: string;
  source_title: string;
  file_path: string;
  line_start: number;
  line_end: number;
  summary: string;
  confidence: number;
  retrieval_reason: string;
}

export interface AiAnalysis {
  model_provider: string;
  model_name: string;
  prompt_version: string;
  conclusion: string;
  risk_rationale: string;
  recommended_action: string;
  suggested_tests: string[];
  referenced_evidence_ids: string[];
  confidence: number;
}

export interface ToolCallRecord {
  step_index: number;
  tool_name: string;
  status: string;
  input_summary: string;
  output_summary: string;
  duration_ms: number;
}

export interface AgentTrace {
  trace_id: string;
  tool_calls: ToolCallRecord[];
}

export interface ReviewRunSummary {
  id: string;
  status: string;
  risk_score: number;
  risk_level: string;
}

export interface ReviewRunStatusEvent {
  id: string;
  review_run_id: string;
  status: string;
  created_at: string;
}

export interface PublishedComment {
  id: string;
  provider: string;
  pull_request_id: string;
  review_run_id: string;
  finding_id?: string | null;
  body: string;
  published_at: string;
}

export interface ReviewApprovalResult {
  review_run: ReviewRunSummary;
  published_comment: PublishedComment;
}

export interface Finding {
  id: string;
  review_run_id: string;
  title: string;
  severity: string;
  category: string;
  description: string;
  recommendation: string;
  confidence: number;
  approval_status: string;
  affected_files: string[];
  evidence_ids: string[];
  requires_human_approval: boolean;
  published_comment_id: string | null;
  approved_by?: string | null;
}

export interface RejectedFinding {
  id: string;
  review_run_id: string;
  title: string;
  severity: string;
  category: string;
  description: string;
  recommendation: string;
  confidence: number;
  rejection_reason: string;
  affected_files: string[];
  evidence_ids: string[];
}

export interface ReviewReport {
  review_run_id: string;
  overall_risk_level: string;
  risk_score: number;
  summary: string;
  rule_hits: RuleHit[];
  evidence_cards: EvidenceCard[];
  findings: Finding[];
  rejected_findings: RejectedFinding[];
  ai_analysis: AiAnalysis;
  agent_trace: AgentTrace;
}

export interface FindingApprovalResult {
  id: string;
  approval_status: string;
  approved_by: string;
  approved_at: string;
  comment: string;
}

export interface PublishFindingCommentResult {
  finding_id: string;
  published_comment_id: string;
  published_url: string;
}

export interface FeedbackRecord {
  id: string;
  finding_id: string;
  label: string;
  comment: string;
  eval_case_id: string | null;
  created_at: string;
}

export interface FeedbackSummary {
  review_run_id: string;
  total: number;
  by_label: Record<string, number>;
}

export interface MockReviewResult {
  reviewRun: ReviewRunSummary;
  report: ReviewReport;
  timeline: ReviewRunStatusEvent[];
}

export interface ReviewTarget {
  provider: 'github' | 'github_mock';
  owner: string;
  name: string;
  repositoryUrl: string;
  defaultBranch: string;
  pullRequestNumber: number;
}

async function requireOk(response: Response, url: string): Promise<void> {
  if (response.ok) {
    return;
  }
  let payload: ApiErrorResponse | null = null;
  try {
    payload = (await response.json()) as ApiErrorResponse;
  } catch {
    // Fall back to a URL-specific error when the response body is not JSON.
  }
  if (payload?.error?.message) {
    throw new Error(payload.error.message);
  }
  throw new Error(`Request failed: ${url}`);
}

async function postJson<T>(url: string, body: unknown): Promise<T> {
  const response = await fetch(url, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(body)
  });
  await requireOk(response, url);
  const payload = (await response.json()) as ApiResponse<T>;
  return payload.data;
}

async function patchJson<T>(url: string, body: unknown): Promise<T> {
  const response = await fetch(url, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(body)
  });
  await requireOk(response, url);
  const payload = (await response.json()) as ApiResponse<T>;
  return payload.data;
}

async function getJson<T>(url: string): Promise<T> {
  const response = await fetch(url);
  await requireOk(response, url);
  const payload = (await response.json()) as ApiResponse<T>;
  return payload.data;
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, ms);
  });
}

async function waitForReviewRun(reviewRunId: string): Promise<ReviewRunSummary> {
  for (let attempt = 0; attempt < 50; attempt += 1) {
    const run = await getJson<ReviewRunSummary>(`/api/v1/review-runs/${reviewRunId}`);
    if (['WAITING_HUMAN', 'DONE', 'FAILED', 'CANCELED'].includes(run.status)) {
      return run;
    }
    await sleep(100);
  }
  throw new Error('Review run timed out');
}

export async function runReview(target: ReviewTarget): Promise<MockReviewResult> {
  const repository = await postJson<RepositoryResponse>('/api/v1/repositories', {
    provider: target.provider,
    owner: target.owner,
    name: target.name,
    url: target.repositoryUrl,
    default_branch: target.defaultBranch
  });

  const pullRequest = await postJson<PullRequestResponse>(
    `/api/v1/repositories/${repository.id}/pull-requests/import`,
    { number: target.pullRequestNumber }
  );

  const reviewRun = await postJson<ReviewRunResponse>(
    `/api/v1/pull-requests/${pullRequest.id}/review-runs`,
    { trigger_type: 'manual' }
  );

  const completedRun = await waitForReviewRun(reviewRun.id);
  const [report, timeline] = await Promise.all([
    getJson<ReviewReport>(`/api/v1/review-runs/${reviewRun.id}/report`),
    getJson<ReviewRunStatusEvent[]>(`/api/v1/review-runs/${reviewRun.id}/timeline`)
  ]);

  return {
    reviewRun: completedRun,
    report,
    timeline
  };
}

export async function runMockReview(): Promise<MockReviewResult> {
  return runReview({
    provider: 'github_mock',
    owner: 'demo',
    name: 'coderisk-demo-shop',
    repositoryUrl: 'https://github.com/demo/coderisk-demo-shop',
    defaultBranch: 'main',
    pullRequestNumber: 42
  });
}

export async function approveFinding(findingId: string): Promise<FindingApprovalResult> {
  return patchJson<FindingApprovalResult>(`/api/v1/findings/${findingId}/approval`, {
    status: 'approved',
    approved_by: 'lead-reviewer',
    comment: 'Approved from CodeRisk dashboard.'
  });
}

export async function publishFindingComment(
  findingId: string
): Promise<PublishFindingCommentResult> {
  return postJson<PublishFindingCommentResult>(`/api/v1/findings/${findingId}/publish-comment`, {
    comment_type: 'conversation'
  });
}

export async function submitFindingFeedback(
  findingId: string,
  label: 'useful' | 'false_positive' | 'not_relevant'
): Promise<FeedbackRecord> {
  return postJson<FeedbackRecord>(`/api/v1/findings/${findingId}/feedback`, {
    label,
    comment: `Marked as ${label} from dashboard.`,
    add_to_eval_dataset: label === 'useful'
  });
}

export async function getFeedbackSummary(reviewRunId: string): Promise<FeedbackSummary> {
  return getJson<FeedbackSummary>(`/api/v1/review-runs/${reviewRunId}/feedback-summary`);
}

export async function approveReviewRun(reviewRunId: string): Promise<ReviewApprovalResult> {
  return postJson<ReviewApprovalResult>(`/api/v1/review-runs/${reviewRunId}/approval`, {
    approved_by: 'lead-reviewer',
    note: 'Approved from CodeRisk dashboard.'
  });
}
