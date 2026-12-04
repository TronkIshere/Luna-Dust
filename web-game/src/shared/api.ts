// The one browser HTTP transport to the Java service (ADR-14, CONVENTIONS.md §5). It owns the session tokens,
// timeouts, cancellation, retries, response validation and the typed failures every screen renders.

export type Failure =
  | { kind: 'aborted' } // the screen left or the session changed; render nothing
  | { kind: 'unauthorized' } // no session, or the refresh failed: sign in again
  | { kind: 'update_required' } // 426 from the service, or a newer build is live
  | { kind: 'rejected'; status: number; code: string; retryable: boolean } // problem+json 4xx
  | { kind: 'unavailable' } // a read got no usable answer after its retries
  | { kind: 'unknown_outcome' } // a write got no definitive answer: query state before repeating it
  | { kind: 'invalid_response'; detail: string };

export type Result<T> = { ok: true; value: T } | { ok: false; failure: Failure };

export interface Call<T> {
  readonly method: 'GET' | 'POST' | 'PUT' | 'DELETE';
  readonly path: string;
  readonly body?: unknown;
  /** Returns the typed value, or undefined when the body does not have the documented shape. */
  readonly parse: (body: unknown) => T | undefined;
  /** A write the service deduplicates by Idempotency-Key, so it may be resent with the same key and payload. */
  readonly idempotent?: boolean;
  readonly anonymous?: boolean;
  readonly signal?: AbortSignal;
}

export interface ClientOptions {
  readonly base?: string;
  readonly packs?: string;
  readonly timeoutMs?: number;
  readonly attempts?: number;
  readonly backoffMs?: number;
  readonly fetch?: typeof fetch;
  readonly onUpdateRequired?: () => void;
}

type Reply = { status: number; body: unknown } | { error: 'network' | 'timeout' | 'aborted' };

const isRecord = (value: unknown): value is Record<string, unknown> => typeof value === 'object' && value !== null;

export class ApiClient {
  private access = '';
  private refreshToken = '';
  private refreshing: Promise<boolean> | undefined;
  private epoch = 0;
  private readonly inFlight = new Set<AbortController>();
  private readonly base: string;
  private readonly timeoutMs: number;
  private readonly attempts: number;
  private readonly backoffMs: number;
  private readonly fetch: typeof fetch;

  constructor(private readonly options: ClientOptions = {}) {
    this.base = options.base ?? '/api';
    this.timeoutMs = options.timeoutMs ?? 5000;
    this.attempts = options.attempts ?? 4;
    this.backoffMs = options.backoffMs ?? 250;
    this.fetch = options.fetch ?? globalThis.fetch.bind(globalThis);
  }

  get signedIn(): boolean {
    return this.access !== '';
  }

  /** Stores tokens from /auth/login or /auth/refresh. Tokens live in memory only (ADR-14). */
  acceptTokens(body: unknown): boolean {
    if (!isRecord(body) || typeof body['accessToken'] !== 'string' || typeof body['refreshToken'] !== 'string') {
      return false;
    }
    this.access = body['accessToken'];
    this.refreshToken = body['refreshToken'];
    return true;
  }

  /** Clears the tokens and cancels every request of the old session, so no late reply reaches the next one. */
  signOut(): void {
    this.epoch++;
    this.access = '';
    this.refreshToken = '';
    this.refreshing = undefined;
    for (const controller of this.inFlight) controller.abort();
    this.inFlight.clear();
  }

  async request<T>(call: Call<T>): Promise<Result<T>> {
    const epoch = this.epoch;
    const write = call.method !== 'GET';
    const resend = !write || call.idempotent === true;
    if (!call.anonymous && !this.signedIn) return { ok: false, failure: { kind: 'unauthorized' } };
    const key = call.anonymous ? undefined : crypto.randomUUID(); // one key for every attempt of this call
    const payload = call.body === undefined ? undefined : JSON.stringify(call.body); // and the same bytes
    let refreshed = false;
    for (let attempt = 0; attempt < this.attempts; attempt++) {
      if (attempt > 0 && !(await this.pause(this.backoffMs * 2 ** (attempt - 1), call.signal))) break;
      const token = this.access;
      const last = await this.send(call, payload, key);
      if (epoch !== this.epoch || ('error' in last && last.error === 'aborted')) {
        return { ok: false, failure: { kind: 'aborted' } };
      }
      if ('error' in last || last.status >= 500) {
        if (resend) continue;
        break;
      }
      if (last.status === 401 && !call.anonymous && !refreshed) {
        refreshed = true;
        // A reply to an older token does not need a new refresh: another call already rotated the pair.
        if (token === this.access && !(await this.refresh())) {
          if (epoch === this.epoch) this.signOut();
          return { ok: false, failure: { kind: 'unauthorized' } };
        }
        if (epoch !== this.epoch) return { ok: false, failure: { kind: 'aborted' } };
        attempt--;
        continue;
      }
      return this.settle(call, last);
    }
    if (call.signal?.aborted) return { ok: false, failure: { kind: 'aborted' } };
    return { ok: false, failure: { kind: write ? 'unknown_outcome' : 'unavailable' } };
  }

  private settle<T>(call: Call<T>, reply: { status: number; body: unknown }): Result<T> {
    // On a signed-in call a 401 ends the session; on /auth/login it is an ordinary answer (invalid_credentials).
    if (reply.status === 401 && !call.anonymous) {
      this.signOut();
      return { ok: false, failure: { kind: 'unauthorized' } };
    }
    if (reply.status === 426) {
      this.options.onUpdateRequired?.();
      return { ok: false, failure: { kind: 'update_required' } };
    }
    if (reply.status >= 400) {
      const problem = isRecord(reply.body) ? reply.body : {};
      const code = typeof problem['code'] === 'string' ? problem['code'] : 'unknown';
      return {
        ok: false,
        failure: { kind: 'rejected', status: reply.status, code, retryable: problem['retryable'] === true },
      };
    }
    const value = call.parse(reply.body);
    if (value === undefined) {
      return { ok: false, failure: { kind: 'invalid_response', detail: `${call.method} ${call.path}` } };
    }
    return { ok: true, value };
  }

  /** One refresh per session at a time: concurrent 401s wait for the same rotation (Java revokes a reused token). */
  private refresh(): Promise<boolean> {
    const epoch = this.epoch;
    this.refreshing ??= (async () => {
      const reply = await this.send(
        { method: 'POST', path: '/auth/refresh', parse: () => undefined, anonymous: true },
        JSON.stringify({ refreshToken: this.refreshToken }),
        undefined,
      );
      return epoch === this.epoch && 'status' in reply && reply.status === 200 && this.acceptTokens(reply.body);
    })().finally(() => {
      if (epoch === this.epoch) this.refreshing = undefined;
    });
    return this.refreshing;
  }

  private async send(call: Call<unknown>, payload: string | undefined, key: string | undefined): Promise<Reply> {
    const controller = new AbortController();
    const timer = setTimeout(() => {
      controller.abort(new DOMException('timeout', 'TimeoutError'));
    }, this.timeoutMs);
    const cancel = () => {
      controller.abort();
    };
    call.signal?.addEventListener('abort', cancel, { once: true });
    this.inFlight.add(controller);
    const headers: Record<string, string> = { Accept: 'application/json, application/problem+json' };
    if (payload !== undefined) headers['Content-Type'] = 'application/json';
    if (key !== undefined) {
      headers['Authorization'] = `Bearer ${this.access}`;
      headers['Idempotency-Key'] = key;
      if (this.options.packs) headers['X-Content-Packs'] = this.options.packs;
    }
    try {
      const response = await this.fetch(this.base + call.path, {
        method: call.method,
        headers,
        ...(payload === undefined ? {} : { body: payload }),
        signal: controller.signal,
        redirect: 'error',
        credentials: 'same-origin',
      });
      const text = await response.text();
      let body: unknown = null;
      if (text !== '') {
        try {
          body = JSON.parse(text);
        } catch {
          body = undefined; // not JSON: settle() still reads the status, and parse() rejects a 2xx
        }
      }
      return { status: response.status, body };
    } catch {
      const reason: unknown = controller.signal.reason;
      if (reason instanceof DOMException && reason.name === 'TimeoutError') return { error: 'timeout' };
      return { error: controller.signal.aborted ? 'aborted' : 'network' };
    } finally {
      clearTimeout(timer);
      call.signal?.removeEventListener('abort', cancel);
      this.inFlight.delete(controller);
    }
  }

  private pause(ms: number, signal: AbortSignal | undefined): Promise<boolean> {
    return new Promise((resolve) => {
      if (signal?.aborted) {
        resolve(false);
        return;
      }
      const timer = setTimeout(() => {
        signal?.removeEventListener('abort', stop);
        resolve(true);
      }, ms);
      const stop = () => {
        clearTimeout(timer);
        resolve(false);
      };
      signal?.addEventListener('abort', stop, { once: true });
    });
  }
}
