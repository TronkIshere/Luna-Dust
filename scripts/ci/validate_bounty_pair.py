"""Record a valid #310 hunt and reconcile its payout against disposable PostgreSQL staging."""

import argparse
import base64
import json
import os
from pathlib import Path
import secrets
import socket
import subprocess
import time
import urllib.request

from validate_trade_pair import play


def prior_incident(sql, wanted, abandoned):
    # Seed only the historical incident. Both clients must opt in, claim, fight and settle through the game.
    sql(f"""BEGIN;
        CREATE TEMPORARY TABLE incident_fixture (expedition bigint, assistance bigint) ON COMMIT DROP;
        WITH party AS (
            INSERT INTO parties (leader_account_id, status, disbanded_at)
            VALUES ({wanted}, 'disbanded', now()) RETURNING id
        ), run AS (
            INSERT INTO coop_expeditions (sanctuary_party_id, content_version, layout_seed, pinned_inputs, revision, phase)
            SELECT id, 1, 417, '{{"fixture":"prior abandonment"}}', 1, 'settled' FROM party RETURNING id
        ) INSERT INTO incident_fixture (expedition) SELECT id FROM run;
        INSERT INTO coop_expedition_members (expedition_id, account_id, roster, account_after_seq, account_effect_id, released_at)
        SELECT expedition, account, '["prior-a","prior-b"]', 0, 0, now()
        FROM incident_fixture CROSS JOIN (VALUES ({wanted}), ({abandoned})) AS member(account);
        INSERT INTO coop_encounters (id, expedition_id, room_id, triggering_account, frozen_actors)
        SELECT 1, expedition, 'fixture-room', {abandoned}, '["prior-a","prior-b"]' FROM incident_fixture;
        INSERT INTO coop_events (expedition_id, revision, source, event)
        SELECT expedition, 1, 'exploration', '{{"fixture":"already confirmed early extraction"}}' FROM incident_fixture;
        WITH request AS (
            INSERT INTO bounty_assistance_events (expedition_id, encounter_id, account_id, kind, observed_revision)
            SELECT expedition, 1, {abandoned}, 'request', 0 FROM incident_fixture RETURNING id
        ) UPDATE incident_fixture SET assistance = request.id FROM request;
        INSERT INTO bounty_contracts (expedition_id, extraction_revision, assistance_event_id, wanted, abandoned)
        SELECT expedition, 1, assistance, {wanted}, {abandoned} FROM incident_fixture;
        COMMIT;""")


def reconcile(loop, traces):
    host, guest = traces['host'], traces['guest']
    for trace in traces.values():
        assert [row['step'] for row in trace] == ['board', 'hunt', 'settled']
        assert trace[-1]['state'] == 'hunter_won'
    assert host[-1]['hunt'] == guest[-1]['hunt'] and host[-1]['hunt'].isdigit()
    assert (host[-1]['payout_gold'], guest[-1]['payout_gold']) == (40, 0)
    outcome = json.loads(loop.sql("""SELECT json_build_object(
        'payouts', (SELECT count(*) FROM bounty_payouts),
        'reward', (SELECT coalesce(sum(amount), 0) FROM bounty_payouts),
        'budget_remaining', (SELECT remaining_gold FROM bounty_budget),
        'ledger_discrepancies', (SELECT count(*) FROM (
            SELECT a.id FROM ledger_accounts a LEFT JOIN ledger_entries e ON a.id = e.account_id
            GROUP BY a.id HAVING a.balance <> coalesce(sum(e.amount), 0)
            UNION ALL SELECT transaction_id FROM ledger_entries GROUP BY transaction_id HAVING sum(amount) <> 0) d)
    )::text"""))
    assert outcome == {'payouts': 1, 'reward': 40, 'budget_remaining': 200, 'ledger_discrepancies': 0}
    return {'prior_incident': 'staging fixture', 'clients': traces, **outcome}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--record', action='store_true')
    args = parser.parse_args()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    with socket.socket() as port:
        port.bind(('127.0.0.1', 0))
        os.environ['LUNA_STAGING_PORT'] = str(port.getsockname()[1])
    os.environ['LUNA_DB_PASSWORD'] = secrets.token_urlsafe(24)
    os.environ['LUNA_JWT_SECRET'] = base64.b64encode(secrets.token_bytes(32)).decode()
    import validate_online_loop as loop

    loop.COMPOSE[loop.COMPOSE.index('-p') + 1] = 'luna-dust-bounty-' + secrets.token_hex(6)
    try:
        subprocess.run(loop.COMPOSE + ['up', '-d', '--build'], check=True)
        for _ in range(60):
            try:
                with urllib.request.urlopen(loop.URL + '/actuator/health', timeout=2):
                    break
            except OSError:
                time.sleep(1)
        else:
            raise RuntimeError('Isolated bounty staging did not start')
        traces = play(loop, args.package.resolve(), output, args.record, mode='bounty', prepare=prior_incident)
        (output / 'summary.json').write_text(json.dumps(reconcile(loop, traces), indent=2) + '\n', encoding='utf-8')
        print('PASS two packaged clients: visible board, two-company hunt, one 40 gold payout, zero ledger discrepancies')
    finally:
        subprocess.run(loop.COMPOSE + ['down', '-v'], check=True)


if __name__ == '__main__':
    main()
