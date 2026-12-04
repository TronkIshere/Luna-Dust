import type { ApiClient, Result } from '../../shared/api';

type Credentials = { email: string; password: string };

/** POST /auth/login. On success the client holds the new tokens. */
export async function signIn(api: ApiClient, credentials: Credentials, signal: AbortSignal): Promise<Result<true>> {
  return api.request({
    method: 'POST',
    path: '/auth/login',
    body: credentials,
    anonymous: true,
    signal,
    parse: (body) => (api.acceptTokens(body) ? true : undefined),
  });
}

/** POST /auth/register (201, no body needed). */
export async function register(api: ApiClient, credentials: Credentials, signal: AbortSignal): Promise<Result<true>> {
  return api.request({
    method: 'POST',
    path: '/auth/register',
    body: credentials,
    anonymous: true,
    signal,
    parse: () => true,
  });
}
