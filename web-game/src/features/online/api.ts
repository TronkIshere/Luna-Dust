// The online Sanctuary and co-op calls (SanctuaryController, CoopController). Every write the service deduplicates
// by Idempotency-Key is marked idempotent, so the transport may resend it unchanged after a lost reply; a move is
// keyed by its own seq, so a repeated move is harmless too.
import type { ApiClient, Result } from '../../shared/api';

export interface Player {
  readonly account: string;
  readonly x: number;
  readonly y: number;
  readonly seq: number;
  /** The in-game name (#505); empty for an account without a profile. */
  readonly name: string;
  readonly friend: boolean;
}

export interface Invitation {
  readonly id: string;
  readonly from: string;
  readonly to: string;
  readonly from_name: string;
  readonly to_name: string;
}

export interface Party {
  readonly id: string;
  readonly leader: string;
  readonly members: readonly string[];
  readonly status: string; // forming | embarked
}

export interface Street {
  readonly you: string;
  readonly area: { readonly width: number; readonly height: number; readonly max_speed: number };
  readonly players: readonly Player[];
  readonly invitations: readonly Invitation[];
  readonly party: Party | null;
}

/** GET /coop/v1/current, or any co-op expedition response. */
export interface Plan {
  canto?:
    | { status: 'complete' }
    | { status: 'guild_required' }
    | { status: 'ready'; route: string; roles: Record<string, 'story' | 'support'> };
  revision: string;
  paper: string;
  crew: string;
  scenario: string;
  tier: string;
  available: boolean;
  facts: Record<string, string>;
  previous: Record<string, string>;
}

function parsePlan(input: unknown): Plan | undefined {
  if (
    !record(input) ||
    !record(input['facts']) ||
    !record(input['previous']) ||
    !['revision', 'paper', 'crew', 'scenario', 'tier'].every((k) => typeof input[k] === 'string') ||
    typeof input['available'] !== 'boolean' ||
    ![...Object.values(input['facts']), ...Object.values(input['previous'])].every((v) => typeof v === 'string')
  )
    return undefined;
  const canto = input['canto'];
  if (canto !== undefined) {
    if (!record(canto)) return undefined;
    if (canto['status'] === 'ready') {
      if (
        typeof canto['route'] !== 'string' ||
        !record(canto['roles']) ||
        !Object.values(canto['roles']).every((role) => role === 'story' || role === 'support')
      )
        return undefined;
    } else if (canto['status'] !== 'complete' && canto['status'] !== 'guild_required') return undefined;
  }
  return input as unknown as Plan;
}
export type Coop =
  | { readonly status: 'unavailable' }
  | {
      readonly status: 'forming';
      readonly plan: Plan | undefined;
      readonly party_id: string;
      readonly leader: boolean;
      readonly routes: readonly string[];
      readonly ready_accounts: readonly string[];
      readonly roster: readonly string[];
      readonly preferred: readonly string[];
    }
  | CoopRun;

export interface CoopRun {
  readonly status: 'expedition';
  readonly expedition_id: string;
  readonly account: string;
  readonly revision: number;
  readonly view: Record<string, unknown>;
  readonly events: readonly Record<string, unknown>[];
  readonly peer_room_id?: string;
  readonly encounter_id?: number;
  readonly decision_id?: number;
  readonly turn_owner?: string;
  readonly remaining_ms?: number;
  /** The partner may ask for help, withdraw, or agree to an early exit (bounty assistance). */
  readonly assistance_available?: boolean;
  readonly extraction_offer?: string;
  /** An early extraction that would leave a partner in danger: resend with this confirmation to go ahead. */
  readonly bounty_warning?: { readonly confirmation: string };
}

const record = (value: unknown): value is Record<string, unknown> => typeof value === 'object' && value !== null;
const strings = (value: unknown): value is string[] =>
  Array.isArray(value) && value.every((v) => typeof v === 'string');

export function parseStreet(body: unknown): Street | undefined {
  if (!record(body) || typeof body['you'] !== 'string' || !record(body['area'])) return undefined;
  const area = body['area'];
  if (typeof area['width'] !== 'number' || typeof area['height'] !== 'number' || area['width'] <= 0) return undefined;
  if (!Array.isArray(body['players']) || !Array.isArray(body['invitations'])) return undefined;
  const players: Player[] = [];
  for (const row of body['players']) {
    if (
      !record(row) ||
      typeof row['account'] !== 'string' ||
      typeof row['x'] !== 'number' ||
      typeof row['y'] !== 'number'
    )
      return undefined;
    players.push({
      account: row['account'],
      x: row['x'],
      y: row['y'],
      seq: Number(row['seq'] ?? 0),
      name: typeof row['name'] === 'string' ? row['name'] : '',
      friend: row['friend'] === true,
    });
  }
  const invitations: Invitation[] = [];
  for (const row of body['invitations']) {
    if (
      !record(row) ||
      typeof row['id'] !== 'string' ||
      typeof row['from'] !== 'string' ||
      typeof row['to'] !== 'string'
    )
      return undefined;
    invitations.push({
      id: row['id'],
      from: row['from'],
      to: row['to'],
      from_name: typeof row['from_name'] === 'string' ? row['from_name'] : '',
      to_name: typeof row['to_name'] === 'string' ? row['to_name'] : '',
    });
  }
  const raw = body['party'];
  let party: Party | null = null;
  if (raw !== null && raw !== undefined) {
    if (!record(raw) || typeof raw['id'] !== 'string' || typeof raw['leader'] !== 'string' || !strings(raw['members']))
      return undefined;
    party = { id: raw['id'], leader: raw['leader'], members: raw['members'], status: String(raw['status']) };
  }
  return {
    you: body['you'],
    area: { width: area['width'], height: area['height'], max_speed: Number(area['max_speed'] ?? 140) },
    players,
    invitations,
    party,
  };
}

export function parseCoop(body: unknown): Coop | undefined {
  if (!record(body)) return undefined;
  if (body['status'] === 'unavailable') return { status: 'unavailable' };
  if (body['status'] === 'forming') {
    if (typeof body['party_id'] !== 'string' || !strings(body['routes']) || !strings(body['ready_accounts']))
      return undefined;
    return {
      status: 'forming',
      plan: parsePlan(body['plan']),
      party_id: body['party_id'],
      leader: body['leader'] === true,
      routes: body['routes'],
      ready_accounts: body['ready_accounts'],
      preferred: strings(body['preferred']) ? body['preferred'] : [],
      roster: strings(body['roster']) ? body['roster'] : [],
    };
  }
  if (body['status'] !== 'expedition') return undefined;
  if (typeof body['expedition_id'] !== 'string' || typeof body['revision'] !== 'number' || !record(body['view']))
    return undefined;
  return {
    ...(body as unknown as CoopRun),
    events: Array.isArray(body['events']) ? (body['events'] as Record<string, unknown>[]) : [],
  };
}

const run = (body: unknown) => {
  const coop = parseCoop(body);
  return coop?.status === 'expedition' ? coop : undefined;
};

export const street = {
  enter: (api: ApiClient, signal: AbortSignal): Promise<Result<Street>> =>
    api.request({ method: 'POST', path: '/sanctuary/enter', idempotent: true, signal, parse: parseStreet }),
  get: (api: ApiClient, signal: AbortSignal): Promise<Result<Street>> =>
    api.request({ method: 'GET', path: '/sanctuary', signal, parse: parseStreet }),
  leave: (api: ApiClient): Promise<Result<unknown>> =>
    api.request({ method: 'POST', path: '/sanctuary/leave', idempotent: true, parse: (b) => b }),
  move: (api: ApiClient, seq: number, x: number, y: number, signal: AbortSignal): Promise<Result<Street>> =>
    api.request({
      method: 'POST',
      path: '/sanctuary/moves',
      body: { seq, x, y },
      idempotent: true,
      signal,
      parse: parseStreet,
    }),
  /** An invitation, party or co-op write whose reply is re-read from the street afterwards. */
  act: (api: ApiClient, path: string, body: unknown, signal: AbortSignal): Promise<Result<unknown>> =>
    api.request({ method: 'POST', path, body, idempotent: true, signal, parse: (b) => b ?? {} }),
};

export const coop = {
  current: (api: ApiClient, signal: AbortSignal): Promise<Result<Coop>> =>
    api.request({ method: 'GET', path: '/coop/v1/current', signal, parse: parseCoop }),
  plan: (
    api: ApiClient,
    party: string,
    scenario: string,
    tier: string,
    signal: AbortSignal,
    paper?: { quest_paper_id: string; party_revision: string | number },
  ): Promise<Result<Coop>> =>
    api.request({
      method: 'POST',
      path: `/coop/v1/parties/${party}/plan`,
      body: { scenario_id: scenario, tier, ...paper },
      idempotent: true,
      signal,
      parse: parseCoop,
    }),
  /** _ready_coop: expedition roster, preferred combat pair and the personal supplies they carry ({id, quantity}, from provisions stock). */
  ready: (
    api: ApiClient,
    party: string,
    roster: readonly string[],
    preferred: readonly string[],
    supplies: readonly { id: string; quantity: number }[],
    revision: string,
    signal: AbortSignal,
  ): Promise<Result<Coop>> =>
    api.request({
      method: 'POST',
      path: `/coop/v1/parties/${party}/ready`,
      body: { roster, supplies, preferred, plan_revision: revision },
      idempotent: true,
      signal,
      parse: parseCoop,
    }),
  /** The leader embarks; a Quest Board paper adds its id and the party revision it was prepared at. */
  embark: (
    api: ApiClient,
    party: string,
    scenario: string,
    signal: AbortSignal,
    paper?: { quest_paper_id: string; party_revision: number | string },
    tier = 'easy',
  ): Promise<Result<CoopRun>> =>
    api.request({
      method: 'POST',
      path: `/coop/v1/parties/${party}/embark`,
      body: { scenario_id: scenario, tier, ...paper },
      idempotent: true,
      signal,
      parse: run,
    }),
  view: (api: ApiClient, id: string, signal: AbortSignal): Promise<Result<CoopRun>> =>
    api.request({ method: 'GET', path: `/coop/v1/expeditions/${id}`, signal, parse: run }),
  /** An exploration command, or (during a fight) the decision of the open window. */
  send: (api: ApiClient, at: CoopRun, action: unknown, signal: AbortSignal): Promise<Result<CoopRun>> => {
    // Consent does not consume the active player's decision.
    const explore =
      at.decision_id === undefined ||
      (record(action) &&
        (String(action['type']).startsWith('formation_') ||
          action['type'] === 'call_support' ||
          action['type'] === 'recall_support' ||
          action['type'] === 'allow_retreat' ||
          action['type'] === 'accept_support'));
    return api.request({
      method: 'POST',
      path: `/coop/v1/expeditions/${at.expedition_id}/${explore ? 'explore' : 'decide'}`,
      body: explore
        ? { revision: at.revision, action }
        : { encounter_id: at.encounter_id, decision_id: at.decision_id, action },
      idempotent: true,
      signal,
      parse: run,
    });
  },
};

/** POST /bounties/v1/expeditions/{id}/assistance (ranked_combat.gd _signal_bounty_assistance). */
export function assistance(api: ApiClient, run: CoopRun, kind: string, signal: AbortSignal): Promise<Result<unknown>> {
  const body: Record<string, unknown> = { kind };
  if (kind === 'agree') body['confirmation'] = run.extraction_offer;
  return api.request({
    method: 'POST',
    path: `/bounties/v1/expeditions/${run.expedition_id}/assistance`,
    body,
    idempotent: true,
    signal,
    parse: (b) => b ?? {},
  });
}

/** The online company (the hub view of the account's solo session), for choosing the two co-op characters. */
export function company(api: ApiClient, signal: AbortSignal): Promise<Result<Record<string, unknown>>> {
  return api.request({
    method: 'POST',
    path: '/expeditions/queries',
    body: {
      type: 'query_request',
      session_id: 'expedition-web-hub',
      versions: { contract: 'v2', rules: 'p3', content: 'p3' },
      request_id: crypto.randomUUID(),
      query: { type: 'get_sanctuary' },
    },
    idempotent: true, // a read: resending it changes nothing
    signal,
    parse: (b) => (record(b) && record(b['view']) ? b['view'] : undefined),
  });
}
