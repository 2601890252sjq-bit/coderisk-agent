import { cleanup, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from './App';

describe('App', () => {
  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('renders the dashboard shell and health status', async () => {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: true,
      json: async () => ({
        data: {
          status: 'ok',
          version: '0.1.0',
          time: '2026-06-30T09:00:00Z'
        },
        request_id: 'req_test'
      })
    });
    vi.stubGlobal('fetch', fetchMock);

    render(<App />);

    expect(screen.getByRole('heading', { name: 'CodeRisk Agent' })).toBeInTheDocument();
    expect(await screen.findByText('Backend status: ok')).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith('/api/v1/health');
  });

  it('renders inputs for a real GitHub pull request', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: true,
        json: async () => ({
          data: { status: 'ok', version: '0.1.0', time: '2026-06-30T09:00:00Z' },
          request_id: 'req_health'
        })
      })
    );

    render(<App />);
    await screen.findByText('Backend status: ok');

    expect(screen.getByLabelText('GitHub owner')).toBeInTheDocument();
    expect(screen.getByLabelText('Repository name')).toBeInTheDocument();
    expect(screen.getByLabelText('Pull request number')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Run GitHub review' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Run mock review' })).toBeInTheDocument();
  });

  it('runs the mock review flow and renders findings with actions', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: { status: 'ok', version: '0.1.0', time: '2026-06-30T09:00:00Z' },
          request_id: 'req_health'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: { id: 'repo_1', provider: 'github_mock' },
          request_id: 'req_repo'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: { id: 'pr_1', number: 42, title: 'Change refund state transition' },
          request_id: 'req_pr'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: { id: 'rr_1', status: 'WAITING_HUMAN' },
          request_id: 'req_run'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: { id: 'rr_1', status: 'WAITING_HUMAN', risk_score: 9, risk_level: 'CRITICAL' },
          request_id: 'req_poll'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: {
            review_run_id: 'rr_1',
            overall_risk_level: 'CRITICAL',
            risk_score: 9,
            summary: 'Rule-based review completed for PR #42.',
            rule_hits: [
              { rule_id: 'high-risk-module', title: 'High-risk module changed', score: 3, reason: 'payment' }
            ],
            evidence_cards: [
              {
                id: 'ev_1',
                source_type: 'doc',
                source_title: 'Payment refund business rules',
                file_path: 'docs/payment-refund.md',
                line_start: 12,
                line_end: 24,
                summary: 'Refunds must pass APPROVED before SETTLED.',
                confidence: 0.92,
                retrieval_reason: 'PR changed refund state transition logic.'
              }
            ],
            findings: [
              {
                id: 'fd_1',
                review_run_id: 'rr_1',
                title: 'This PR changes refund state transition logic in a critical payment path.',
                severity: 'CRITICAL',
                category: 'correctness',
                description: 'This PR changes refund state transition logic in a critical payment path.',
                recommendation: 'Require human approval before merge.',
                confidence: 0.88,
                approval_status: 'pending',
                affected_files: ['src/payment/RefundService.java'],
                evidence_ids: ['ev_1'],
                requires_human_approval: true,
                published_comment_id: null
              }
            ],
            rejected_findings: [],
            ai_analysis: {
              model_provider: 'mock',
              model_name: 'mock-risk-reviewer-v1',
              prompt_version: 'ai-review-agent-v1',
              conclusion: 'This PR changes refund state transition logic in a critical payment path.',
              risk_rationale: 'Static rules and evidence show a critical payment workflow risk.',
              recommended_action: 'Require human approval before merge.',
              suggested_tests: [
                'Add a refund transition regression test that verifies APPROVED is required before SETTLED.'
              ],
              referenced_evidence_ids: ['ev_1'],
              confidence: 0.88
            },
            agent_trace: {
              trace_id: 'trace_1',
              tool_calls: [
                {
                  step_index: 0,
                  tool_name: 'collect_pr_context',
                  status: 'success',
                  input_summary: 'PR #42 from feature/refund-state to main',
                  output_summary: 'PR #42 loaded with 2 changed files at mock-head-payment',
                  duration_ms: 0
                }
              ]
            }
          },
          request_id: 'req_report'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: [
            { id: 'evt_1', review_run_id: 'rr_1', status: 'PENDING', created_at: '2026-06-30T09:00:00Z' },
            { id: 'evt_2', review_run_id: 'rr_1', status: 'WAITING_HUMAN', created_at: '2026-06-30T09:00:01Z' }
          ],
          request_id: 'req_timeline'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: {
            id: 'feedback_1',
            finding_id: 'fd_1',
            label: 'useful',
            comment: 'Marked as useful from dashboard.',
            eval_case_id: 'eval_1',
            created_at: '2026-06-30T09:00:02Z'
          },
          request_id: 'req_feedback'
        })
      })
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          data: {
            review_run_id: 'rr_1',
            total: 1,
            by_label: { useful: 1 }
          },
          request_id: 'req_feedback_summary'
        })
      });
    vi.stubGlobal('fetch', fetchMock);

    render(<App />);
    await screen.findByText('Backend status: ok');

    await userEvent.click(screen.getByRole('button', { name: 'Run mock review' }));

    expect(await screen.findByText('Risk level: CRITICAL')).toBeInTheDocument();
    expect(screen.getByText('Review Timeline')).toBeInTheDocument();
    expect(screen.getByText('WAITING_HUMAN')).toBeInTheDocument();
    expect(screen.getByText('Findings')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Approve' })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Useful' }));
    expect(await screen.findByText('Eval case: eval_1')).toBeInTheDocument();
  });
});
