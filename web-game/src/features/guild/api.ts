// /sanctuary/guild (GuildNameController): the account's guild profile. The claim is a domain write the service
// deduplicates by Idempotency-Key and payload hash, so the transport may resend it unchanged.
import type { ApiClient, Result } from '../../shared/api';

export type Guild = { named: false } | { named: true; name: string; emblem: string };

/** Emblem ids and colours of game/src/ui/guild_profile_form.gd; the service holds the authoritative palette. */
export const EMBLEMS: Readonly<Record<string, readonly [string, string]>> = {
  royal: ['#580808', '#8C7A4A'],
  aeloria: ['#C6C6BA', '#8FA3A8'],
  church: ['#121212', '#D2D2C6'],
  adventurers: ['#584838', '#8A5A2B'],
  earthfolk: ['#424242', '#B5651D'],
  ancients: ['#3E4A32', '#B9B07A'],
  fishfolk: ['#182828', '#3FA9A0'],
  blood_basin: ['#780808', '#AEAEA2'],
  mine_brothers: ['#4E4E42', '#34352F'],
};

export function parseGuild(body: unknown): Guild | undefined {
  if (typeof body !== 'object' || body === null || !('named' in body)) return undefined;
  if (body.named === false) return { named: false };
  if (
    body.named === true &&
    'name' in body &&
    'emblem' in body &&
    typeof body.name === 'string' &&
    typeof body.emblem === 'string'
  ) {
    return { named: true, name: body.name, emblem: body.emblem };
  }
  return undefined;
}

export function getGuild(api: ApiClient, signal: AbortSignal): Promise<Result<Guild>> {
  return api.request({ method: 'GET', path: '/sanctuary/guild', signal, parse: parseGuild });
}

export function claimGuild(
  api: ApiClient,
  claim: { name: string; emblem: string },
  signal: AbortSignal,
): Promise<Result<Guild>> {
  return api.request({
    method: 'PUT',
    path: '/sanctuary/guild',
    body: claim,
    idempotent: true,
    signal,
    parse: parseGuild,
  });
}

/** GET /auth/me, read beside the guild so a reload exercises two concurrent authorised reads. */
export function getAccount(api: ApiClient, signal: AbortSignal): Promise<Result<string>> {
  return api.request({
    method: 'GET',
    path: '/auth/me',
    signal,
    parse: (body) =>
      typeof body === 'object' && body !== null && 'accountId' in body && typeof body.accountId === 'string'
        ? body.accountId
        : undefined,
  });
}
