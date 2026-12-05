import { describe, expect, it } from 'vitest';
import { parseCoop, parseStreet } from './api';

describe('online snapshots', () => {
  it('reads the street and refuses a malformed one', () => {
    const body = {
      you: '7',
      area: { width: 384, height: 224, max_speed: 140 },
      players: [{ account: '7', x: 10, y: 20, seq: '3' }],
      invitations: [{ id: '1', from: '8', to: '7' }],
      party: null,
    };
    expect(parseStreet(body)?.players[0]).toEqual({ account: '7', x: 10, y: 20, seq: 3, name: '', friend: false });
    expect(parseStreet({ ...body, players: [{ account: 7 }] })).toBeUndefined();
    expect(parseStreet({ ...body, party: { id: '1' } })).toBeUndefined();
  });

  it('tells a forming party from a run, and rejects a run without a view', () => {
    expect(parseCoop({ status: 'forming', party_id: '1', routes: ['expedition'], ready_accounts: [] })).toMatchObject({
      status: 'forming',
      roster: [],
    });
    const run = { status: 'expedition', expedition_id: '4', revision: 2, view: { type: 'exploration' } };
    expect(parseCoop(run)).toMatchObject({ revision: 2, events: [] });
    expect(parseCoop({ ...run, view: null })).toBeUndefined();
  });
});
