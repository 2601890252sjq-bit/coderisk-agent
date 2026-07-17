import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { getHealth } from '../api/health';
import {
  FeedbackSummary,
  Finding,
  MockReviewResult,
  PublishFindingCommentResult,
  approveFinding,
  getFeedbackSummary,
  publishFindingComment,
  runReview,
  runMockReview,
  submitFindingFeedback
} from '../api/reviewApi';
import './styles.css';

type HealthState =
  | { status: 'loading' }
  | { status: 'ready'; backendStatus: string; version: string }
  | { status: 'error'; message: string };

export function App() {
  const [health, setHealth] = useState<HealthState>({ status: 'loading' });
  const [reviewResult, setReviewResult] = useState<MockReviewResult | null>(null);
  const [findings, setFindings] = useState<Finding[]>([]);
  const [reviewError, setReviewError] = useState<string | null>(null);
  const [reviewRunning, setReviewRunning] = useState(false);
  const [actionError, setActionError] = useState<string | null>(null);
  const [publishedComments, setPublishedComments] = useState<Record<string, PublishFindingCommentResult>>({});
  const [evalCaseIds, setEvalCaseIds] = useState<Record<string, string>>({});
  const [feedbackSummary, setFeedbackSummary] = useState<FeedbackSummary | null>(null);
  const [busyFindingId, setBusyFindingId] = useState<string | null>(null);
  const [githubOwner, setGithubOwner] = useState('');
  const [githubRepository, setGithubRepository] = useState('');
  const [pullRequestNumber, setPullRequestNumber] = useState('1');

  useEffect(() => {
    let active = true;

    getHealth()
      .then((result) => {
        if (active) {
          setHealth({
            status: 'ready',
            backendStatus: result.data.status,
            version: result.data.version
          });
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setHealth({
            status: 'error',
            message: error instanceof Error ? error.message : 'Unknown health check error'
          });
        }
      });

    return () => {
      active = false;
    };
  }, []);

  function applyReviewResult(result: MockReviewResult) {
    setReviewResult(result);
    setFindings(result.report.findings);
  }

  function resetReviewState() {
    setReviewError(null);
    setActionError(null);
    setPublishedComments({});
    setEvalCaseIds({});
    setFeedbackSummary(null);
  }

  async function handleRunMockReview() {
    setReviewRunning(true);
    resetReviewState();
    try {
      const result = await runMockReview();
      applyReviewResult(result);
    } catch (error) {
      setReviewError(error instanceof Error ? error.message : 'Mock review failed');
    } finally {
      setReviewRunning(false);
    }
  }

  async function handleRunGithubReview(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const number = Number.parseInt(pullRequestNumber, 10);
    if (!githubOwner.trim() || !githubRepository.trim() || !Number.isInteger(number) || number < 1) {
      setReviewError('Enter a GitHub owner, repository name, and valid pull request number.');
      return;
    }

    setReviewRunning(true);
    resetReviewState();
    try {
      const owner = githubOwner.trim();
      const repository = githubRepository.trim();
      const result = await runReview({
        provider: 'github',
        owner,
        name: repository,
        repositoryUrl: `https://github.com/${owner}/${repository}`,
        defaultBranch: 'main',
        pullRequestNumber: number
      });
      applyReviewResult(result);
    } catch (error) {
      setReviewError(error instanceof Error ? error.message : 'GitHub review failed');
    } finally {
      setReviewRunning(false);
    }
  }

  async function refreshFeedbackSummary(reviewRunId: string) {
    setFeedbackSummary(await getFeedbackSummary(reviewRunId));
  }

  async function handleApproveFinding(finding: Finding) {
    setBusyFindingId(finding.id);
    setActionError(null);
    try {
      await approveFinding(finding.id);
      setFindings((current) =>
        current.map((item) =>
          item.id === finding.id
            ? { ...item, approval_status: 'approved', approved_by: 'lead-reviewer' }
            : item
        )
      );
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Approval failed');
    } finally {
      setBusyFindingId(null);
    }
  }

  async function handlePublishFinding(finding: Finding) {
    setBusyFindingId(finding.id);
    setActionError(null);
    try {
      const result = await publishFindingComment(finding.id);
      setPublishedComments((current) => ({ ...current, [finding.id]: result }));
      setFindings((current) =>
        current.map((item) =>
          item.id === finding.id
            ? { ...item, published_comment_id: result.published_comment_id }
            : item
        )
      );
      if (reviewResult) {
        setReviewResult({
          ...reviewResult,
          reviewRun: { ...reviewResult.reviewRun, status: 'DONE' }
        });
      }
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Publish failed');
    } finally {
      setBusyFindingId(null);
    }
  }

  async function handleSubmitFeedback(
    finding: Finding,
    label: 'useful' | 'false_positive' | 'not_relevant'
  ) {
    setBusyFindingId(finding.id);
    setActionError(null);
    try {
      const feedback = await submitFindingFeedback(finding.id, label);
      if (feedback.eval_case_id) {
        setEvalCaseIds((current) => ({ ...current, [finding.id]: feedback.eval_case_id! }));
      }
      if (reviewResult) {
        await refreshFeedbackSummary(reviewResult.reviewRun.id);
      }
    } catch (error) {
      setActionError(error instanceof Error ? error.message : 'Feedback failed');
    } finally {
      setBusyFindingId(null);
    }
  }

  const reviewReport = reviewResult?.report ?? null;

  return (
    <main className="app-shell">
      <section className="hero-panel">
        <div>
          <p className="eyebrow">AI PR Risk Review</p>
          <h1>CodeRisk Agent</h1>
          <p className="summary">
            Evidence-driven PR review with agent loops, tool harnesses, and human approval.
          </p>
        </div>
        <div className="status-panel" aria-live="polite">
          {health.status === 'loading' && <p>Backend status: checking</p>}
          {health.status === 'ready' && (
            <>
              <p>Backend status: {health.backendStatus}</p>
              <span>API {health.version}</span>
            </>
          )}
          {health.status === 'error' && <p>Backend status: unavailable</p>}
        </div>
      </section>
      <form className="workflow-panel github-workflow" onSubmit={handleRunGithubReview}>
        <div className="workflow-copy">
          <h2>Review a GitHub PR</h2>
          <p>Import a public pull request and run it through the CodeRisk review pipeline.</p>
          <div className="review-target-grid">
            <label>
              GitHub owner
              <input
                value={githubOwner}
                onChange={(event) => setGithubOwner(event.target.value)}
                placeholder="octo-org"
              />
            </label>
            <label>
              Repository name
              <input
                value={githubRepository}
                onChange={(event) => setGithubRepository(event.target.value)}
                placeholder="demo-repository"
              />
            </label>
            <label>
              Pull request number
              <input
                type="number"
                min="1"
                value={pullRequestNumber}
                onChange={(event) => setPullRequestNumber(event.target.value)}
              />
            </label>
          </div>
        </div>
        <button type="submit" disabled={reviewRunning}>
          {reviewRunning ? 'Running review' : 'Run GitHub review'}
        </button>
      </form>
      <section className="workflow-panel">
        <div>
          <h2>Mock PR Review</h2>
          <p>Run a deterministic demo review for PR #42 in the mock GitHub adapter.</p>
        </div>
        <button type="button" onClick={handleRunMockReview} disabled={reviewRunning}>
          {reviewRunning ? 'Running review' : 'Run mock review'}
        </button>
      </section>
      {reviewError && <p className="error-banner">{reviewError}</p>}
      {actionError && <p className="error-banner">{actionError}</p>}
      {reviewReport && reviewResult && (
        <section className="report-panel" aria-live="polite">
          <div className="risk-metric">
            <p>Risk level: {reviewReport.overall_risk_level}</p>
            <span>Risk score: {reviewReport.risk_score}</span>
            <span>Run status: {reviewResult.reviewRun.status}</span>
          </div>
          <p className="report-summary">{reviewReport.summary}</p>
          <section className="timeline-section" aria-label="Review timeline">
            <div className="timeline-section-header">
              <h2>Review Timeline</h2>
              <span>{reviewResult.timeline.length} events</span>
            </div>
            <ol className="timeline-list">
              {reviewResult.timeline.map((event) => (
                <li key={event.id} className="timeline-item">
                  <strong>{event.status}</strong>
                  <span>{new Date(event.created_at).toLocaleTimeString()}</span>
                </li>
              ))}
            </ol>
          </section>
          <section className="findings-section" aria-label="Findings">
            <div className="findings-section-header">
              <h2>Findings</h2>
              <span>{findings.length} verified</span>
            </div>
            <div className="findings-grid">
              {findings.map((finding) => (
                <article key={finding.id} className="finding-card">
                  <div className="finding-card-header">
                    <h3>{finding.title}</h3>
                    <span>{finding.severity}</span>
                  </div>
                  <p className="finding-category">{finding.category}</p>
                  <p>{finding.description}</p>
                  <p className="finding-recommendation">{finding.recommendation}</p>
                  <div className="finding-meta">
                    <span>{Math.round(finding.confidence * 100)}% confidence</span>
                    <span>{finding.evidence_ids.length} evidence</span>
                    <span>{finding.approval_status}</span>
                    {finding.requires_human_approval && <span>Needs approval</span>}
                  </div>
                  <div className="finding-actions">
                    {finding.requires_human_approval && finding.approval_status === 'pending' && (
                      <button
                        type="button"
                        disabled={busyFindingId === finding.id}
                        onClick={() => handleApproveFinding(finding)}
                      >
                        Approve
                      </button>
                    )}
                    {(finding.approval_status === 'approved' || !finding.requires_human_approval) &&
                      !finding.published_comment_id &&
                      !publishedComments[finding.id] && (
                        <button
                          type="button"
                          disabled={busyFindingId === finding.id}
                          onClick={() => handlePublishFinding(finding)}
                        >
                          Publish comment
                        </button>
                      )}
                    <button
                      type="button"
                      disabled={busyFindingId === finding.id}
                      onClick={() => handleSubmitFeedback(finding, 'useful')}
                    >
                      Useful
                    </button>
                    <button
                      type="button"
                      disabled={busyFindingId === finding.id}
                      onClick={() => handleSubmitFeedback(finding, 'false_positive')}
                    >
                      False positive
                    </button>
                  </div>
                  {publishedComments[finding.id] && (
                    <p className="published-url">{publishedComments[finding.id].published_url}</p>
                  )}
                  {evalCaseIds[finding.id] && (
                    <p className="eval-case-id">Eval case: {evalCaseIds[finding.id]}</p>
                  )}
                </article>
              ))}
            </div>
          </section>
          {feedbackSummary && (
            <section className="feedback-section" aria-label="Feedback summary">
              <h2>Feedback Summary</h2>
              <p>{feedbackSummary.total} feedback entries</p>
              <ul>
                {Object.entries(feedbackSummary.by_label).map(([label, count]) => (
                  <li key={label}>
                    {label}: {count}
                  </li>
                ))}
              </ul>
            </section>
          )}
          <section className="ai-section" aria-label="AI analysis">
            <div className="ai-section-header">
              <h2>AI Analysis</h2>
              <span>{reviewReport.ai_analysis.model_name}</span>
            </div>
            <p className="ai-conclusion">{reviewReport.ai_analysis.conclusion}</p>
            <div className="ai-detail-grid">
              <article>
                <h3>Recommended Action</h3>
                <p>{reviewReport.ai_analysis.recommended_action}</p>
              </article>
              <article>
                <h3>Risk Rationale</h3>
                <p>{reviewReport.ai_analysis.risk_rationale}</p>
              </article>
            </div>
            <div className="suggested-tests">
              <h3>Suggested Tests</h3>
              <ul>
                {reviewReport.ai_analysis.suggested_tests.map((test) => (
                  <li key={test}>{test}</li>
                ))}
              </ul>
            </div>
          </section>
          <section className="trace-section" aria-label="Agent trace">
            <div className="trace-section-header">
              <h2>Agent Trace</h2>
              <span>{reviewReport.agent_trace.tool_calls.length} steps</span>
            </div>
            <ol className="trace-list">
              {reviewReport.agent_trace.tool_calls.map((call) => (
                <li key={`${call.step_index}-${call.tool_name}`} className="trace-item">
                  <div className="trace-item-header">
                    <h3>{call.tool_name}</h3>
                    <span>{call.status}</span>
                  </div>
                  <p>{call.output_summary}</p>
                  <small>{call.duration_ms} ms</small>
                </li>
              ))}
            </ol>
          </section>
          <div className="rule-grid">
            {reviewReport.rule_hits.map((hit) => (
              <article key={hit.rule_id} className="rule-card">
                <h3>{hit.title}</h3>
                <p>{hit.reason}</p>
                <span>+{hit.score}</span>
              </article>
            ))}
          </div>
          <section className="evidence-section" aria-label="Evidence cards">
            <h2>Evidence</h2>
            <div className="evidence-grid">
              {reviewReport.evidence_cards.map((card) => (
                <article key={card.id} className="evidence-card">
                  <div className="evidence-card-header">
                    <h3>{card.source_title}</h3>
                    <span>{Math.round(card.confidence * 100)}%</span>
                  </div>
                  <p className="evidence-location">
                    {card.file_path}:{card.line_start}-{card.line_end}
                  </p>
                  <p>{card.summary}</p>
                  <span className="evidence-reason">{card.retrieval_reason}</span>
                </article>
              ))}
            </div>
          </section>
        </section>
      )}
    </main>
  );
}
