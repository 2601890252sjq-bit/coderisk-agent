import { afterEach, describe, expect, it, vi } from 'vitest';
import { runReview } from './reviewApi';

function okResponse(data: unknown) {
  return {
    ok: true,
    json: async () => ({ data, request_id: 'req_test' })
  };
}

describe('runReview', () => {
  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it('creates and reviews a real GitHub pull request', async () => {
    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(okResponse({ id: 'repo_1' }))
      .mockResolvedValueOnce(okResponse({ id: 'pr_1', number: 7, title: 'Real PR' }))
      .mockResolvedValueOnce(okResponse({ id: 'run_1', status: 'PENDING' }))
      .mockResolvedValueOnce(okResponse({ id: 'run_1', status: 'DONE' }))
      .mockResolvedValueOnce(okResponse({ findings: [], rule_hits: [], evidence_cards: [] }))
      .mockResolvedValueOnce(okResponse([]));
    vi.stubGlobal('fetch', fetchMock);

    await runReview({
      provider: 'github',
      owner: 'octo',
      name: 'demo',
      repositoryUrl: 'https://github.com/octo/demo',
      defaultBranch: 'main',
      pullRequestNumber: 7
    });

    expect(fetchMock).toHaveBeenNthCalledWith(
      1,
      '/api/v1/repositories',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({
          provider: 'github',
          owner: 'octo',
          name: 'demo',
          url: 'https://github.com/octo/demo',
          default_branch: 'main'
        })
      })
    );
    expect(fetchMock).toHaveBeenNthCalledWith(
      2,
      '/api/v1/repositories/repo_1/pull-requests/import',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ number: 7 })
      })
    );
  });

  it('surfaces structured backend error messages', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue({
        ok: false,
        json: async () => ({
          error: {
            code: 'GITHUB_RATE_LIMITED',
            message: 'GitHub API rate limit exceeded. Reset epoch: 1784250000.'
          },
          request_id: 'req_error'
        })
      })
    );

    await expect(
      runReview({
        provider: 'github',
        owner: 'octo',
        name: 'demo',
        repositoryUrl: 'https://github.com/octo/demo',
        defaultBranch: 'main',
        pullRequestNumber: 7
      })
    ).rejects.toThrow('GitHub API rate limit exceeded. Reset epoch: 1784250000.');
  });
});
