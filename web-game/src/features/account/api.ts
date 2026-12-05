import type { ApiClient, Result } from '../../shared/api';

type Credentials = { email: string; password: string };
/** The player profile every account completes before it plays (#503): name, date of birth (13+) and the terms. */
export type Profile = { displayName: string; birthDate: string; acceptTerms: boolean };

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

/** POST /auth/register with the profile, created together (201, no body needed). */
export async function register(
  api: ApiClient,
  account: Credentials & Profile,
  signal: AbortSignal,
): Promise<Result<true>> {
  return api.request({
    method: 'POST',
    path: '/auth/register',
    body: account,
    anonymous: true,
    signal,
    parse: () => true,
  });
}

const profileOf = (body: unknown): { complete: boolean; displayName: string } | undefined => {
  const b = body as { complete?: unknown; displayName?: unknown } | null;
  if (typeof b?.complete !== 'boolean') return undefined;
  return { complete: b.complete, displayName: typeof b.displayName === 'string' ? b.displayName : '' };
};

/** GET /account/v1/profile: whether this account still has to complete its profile. */
export function getProfile(api: ApiClient, signal: AbortSignal) {
  return api.request({ method: 'GET', path: '/account/v1/profile', signal, parse: profileOf });
}

/** PUT /account/v1/profile: completes the profile of an account made before #503. */
export function completeProfile(api: ApiClient, profile: Profile, signal: AbortSignal) {
  return api.request({ method: 'PUT', path: '/account/v1/profile', body: profile, signal, parse: profileOf });
}
