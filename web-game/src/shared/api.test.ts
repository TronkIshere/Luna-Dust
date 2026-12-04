import { describe, expect, it } from 'vitest';
import { ApiClient, type Call } from './api';

type Handler = (url: string, init: RequestInit) => Response | Promise<Response> | 'network';
const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const header = (init: RequestInit, name: string) => (init.headers as Record<string, string>)[name];

function client(handler: Handler, options = {}) {
  const log: { url: string; init: RequestInit }[] = [];
  const api = new ApiClient({
    backoffMs: 1,
    timeoutMs: 200,
    fetch: async (input: RequestInfo | URL, init?: RequestInit) => {
      const url = input instanceof Request ? input.url : input.toString();
      log.push({ url, init: init ?? {} });
      // Like the real fetch, an aborted signal rejects the pending call.
      const aborted = new Promise<never>((_, reject) => {
        init?.signal?.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError')), {
          once: true,
        });
      });
      const reply = await Promise.race([Promise.resolve(handler(url, init ?? {})), aborted]);
      if (reply === 'network') throw new TypeError('Failed to fetch');
      return reply;
    },
    ...options,
  });
  api.acceptTokens({ accessToken: 'a1', refreshToken: 'r1' });
  return { api, log };
}

const guild: Call<string> = {
  method: 'GET',
  path: '/sanctuary/guild',
  parse: (b) => (typeof b === 'object' && b !== null && 'named' in b ? 'ok' : undefined),
};
const claim: Call<string> = {
  method: 'PUT',
  path: '/sanctuary/guild',
  body: { name: 'Ash', emblem: 'royal' },
  idempotent: true,
  parse: () => 'ok',
};

describe('ApiClient', () => {
  it('shares one refresh between concurrent 401 replies and retries each call with the new token', async () => {
    let refreshes = 0;
    const { api, log } = client(async (url, init) => {
      if (url.endsWith('/auth/refresh')) {
        refreshes++;
        await new Promise((r) => setTimeout(r, 10));
        return json(200, { accessToken: 'a2', refreshToken: 'r2' });
      }
      return header(init, 'Authorization') === 'Bearer a2'
        ? json(200, { named: false })
        : json(401, { code: 'unauthenticated' });
    });
    const results = await Promise.all([1, 2, 3, 4, 5].map(() => api.request(guild)));
    expect(results.every((r) => r.ok)).toBe(true);
    expect(refreshes).toBe(1);
    expect(log.filter((l) => l.url.endsWith('/auth/refresh'))).toHaveLength(1);
  });

  it('signs out when the refresh is refused', async () => {
    const { api } = client((url) =>
      url.endsWith('/auth/refresh') ? json(401, { code: 'refresh_reused' }) : json(401, {}),
    );
    expect(await api.request(guild)).toEqual({ ok: false, failure: { kind: 'unauthorized' } });
    expect(api.signedIn).toBe(false);
  });

  it('resends an idempotent write with the same key and payload after a lost response', async () => {
    let calls = 0;
    const { api, log } = client(() => (++calls < 3 ? 'network' : json(200, {})));
    expect((await api.request(claim)).ok).toBe(true);
    const keys = new Set(log.map((l) => header(l.init, 'Idempotency-Key')));
    const bodies = new Set(log.map((l) => l.init.body));
    expect(log).toHaveLength(3);
    expect(keys.size).toBe(1);
    expect(bodies.size).toBe(1);
  });

  it('never resends a write the service does not deduplicate, and reports an unknown outcome', async () => {
    const { api, log } = client(() => 'network');
    const result = await api.request({ ...claim, idempotent: false });
    expect(result).toEqual({ ok: false, failure: { kind: 'unknown_outcome' } });
    expect(log).toHaveLength(1);
  });

  it('retries reads after server errors and timeouts, then reports unavailable', async () => {
    let calls = 0;
    const { api, log } = client(() => (++calls === 1 ? new Promise<Response>(() => undefined) : json(503, {})));
    expect(await api.request(guild)).toEqual({ ok: false, failure: { kind: 'unavailable' } });
    expect(log).toHaveLength(4);
  });

  it('rejects a reply that does not match the documented shape', async () => {
    const { api } = client(() => json(200, { surprise: true }));
    expect(await api.request(guild)).toEqual({
      ok: false,
      failure: { kind: 'invalid_response', detail: 'GET /sanctuary/guild' },
    });
  });

  it('maps problem+json and 426 to typed failures', async () => {
    let updates = 0;
    const { api } = client(
      (url) =>
        url.endsWith('/x')
          ? json(426, { code: 'update_required' })
          : json(409, { code: 'guild_name_taken', retryable: false }),
      {
        onUpdateRequired: () => updates++,
      },
    );
    expect(await api.request(claim)).toEqual({
      ok: false,
      failure: { kind: 'rejected', status: 409, code: 'guild_name_taken', retryable: false },
    });
    expect(await api.request({ ...guild, path: '/x' })).toEqual({ ok: false, failure: { kind: 'update_required' } });
    expect(updates).toBe(1);
  });

  it('keeps a 401 on an anonymous call as the service answer, without ending the session', async () => {
    const { api } = client(() => json(401, { code: 'invalid_credentials', retryable: false }));
    const result = await api.request({
      method: 'POST',
      path: '/auth/login',
      body: {},
      anonymous: true,
      parse: () => true,
    });
    expect(result).toEqual({
      ok: false,
      failure: { kind: 'rejected', status: 401, code: 'invalid_credentials', retryable: false },
    });
    expect(api.signedIn).toBe(true);
  });

  it('drops a late reply from the previous session after sign-out', async () => {
    const { api } = client(() => new Promise<Response>((r) => setTimeout(() => r(json(200, { named: true })), 50)));
    const pending = api.request(guild);
    api.signOut();
    api.acceptTokens({ accessToken: 'b1', refreshToken: 'rb' });
    expect(await pending).toEqual({ ok: false, failure: { kind: 'aborted' } });
  });

  it('stops when the screen aborts the call', async () => {
    const leave = new AbortController();
    const { api } = client(() => new Promise<Response>(() => undefined));
    const pending = api.request({ ...guild, signal: leave.signal });
    leave.abort();
    expect(await pending).toEqual({ ok: false, failure: { kind: 'aborted' } });
  });
});
