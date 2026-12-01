"""Run the #309 joint/split/regroup acceptance route with two packaged clients and isolated staging."""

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


def reconcile(loop, traces):
    host, guest = traces['host'], traces['guest']
    expected = ['embarked', 'first_joint', 'separate', 'later_joint', 'extracted']
    assert [row['step'] for row in host] == [row['step'] for row in guest] == expected
    assert host[0]['expedition'] == guest[0]['expedition'] and host[0]['expedition']
    assert host[1]['encounter'] == guest[1]['encounter'] and host[3]['encounter'] == guest[3]['encounter']
    assert host[1]['encounter'] != host[3]['encounter'] and host[2]['encounter'] != guest[2]['encounter']
    assert host[4]['settlement']['ending'] == guest[4]['settlement']['ending'] == 'full_extraction'
    id = int(host[0]['expedition'])
    for client, owned_loot in ((host, ['watch_relic']), (guest, [])):
        account = int(client[0]['account'])
        stored = loop.sql(f"SELECT (receipt->'secured_loot')::text FROM settlements WHERE account_id = {account}")
        assert json.loads(stored) == client[4]['settlement']['secured_loot'] == owned_loot
    membership = loop.sql(f'SELECT count(*) FROM coop_expedition_members WHERE expedition_id = {id} AND released_at IS NOT NULL')
    effects = loop.sql(f'SELECT count(*) FROM coop_company_settlements WHERE expedition_id = {id}')
    payouts = loop.sql("SELECT coalesce(sum(dust_awarded), 0) FROM settlements WHERE ending = 'full_extraction'")
    discrepancies = loop.sql("""SELECT count(*) FROM (
        SELECT a.id FROM ledger_accounts a LEFT JOIN ledger_entries e ON e.account_id = a.id
        GROUP BY a.id HAVING a.balance <> coalesce(sum(e.amount), 0)
        UNION ALL SELECT transaction_id FROM ledger_entries GROUP BY transaction_id HAVING sum(amount) <> 0) d""")
    assert membership == effects == '2' and payouts == '24' and discrepancies == '0'
    return {'clients': traces, 'released_rosters': int(membership), 'company_effects': int(effects), 'host_personal_loot': ['watch_relic'],
            'dust_awarded': int(payouts), 'ledger_discrepancies': int(discrepancies)}


def canto_v4(loop, package, output, record):
    report = {}
    for boss in ('moonwatch_beast', 'tide_eye_matriarch', 'tidewarden'):
        folder = output / boss
        folder.mkdir()
        traces = play(loop, package, folder, record, mode='coop', scenario=f'canto1:{boss}')
        host, guest = traces['host'], traces['guest']
        expected = ['embarked', 'v4-joint-boss', 'v4-objective', 'v4-extracted']
        assert [row['step'] for row in host] == [row['step'] for row in guest] == expected
        assert host[0]['expedition'] == guest[0]['expedition'] and host[0]['expedition']
        assert host[1]['encounter'] == guest[1]['encounter'] and host[1]['encounter']
        assert host[-1]['settlement']['ending'] == guest[-1]['settlement']['ending'] == 'full_extraction'
        expedition = int(host[0]['expedition'])
        settled = loop.sql(f'SELECT count(*) FROM coop_company_settlements WHERE expedition_id = {expedition}')
        assert settled == '2'
        report[boss] = traces
        print(f'PASS hosted V4 {boss}: both clients reached the objective and extracted')
    return report


def ossuary(loop, package, output, record):
    traces = play(loop, package, output, record, mode='coop', scenario='canto1:root_mother')
    host, guest = traces['host'], traces['guest']
    assert [row['step'] for row in host] == [row['step'] for row in guest] == ['embarked', 'shared-rope']
    expedition = int(host[0]['expedition'])
    assert all(int(row['expedition']) == expedition and row['room'] == 'a1' for row in host + guest)
    assert loop.sql(f"SELECT pinned_inputs->>'layout_version' FROM coop_expeditions WHERE id = {expedition}") == '12'
    print('PASS two exported clients shared all three rope pulses and entered operation two')
    return traces


def quest_board(loop, package, output, record):
    route = 'canto1:root_mother'
    pair = output / 'board-party'
    pair.mkdir()
    traces = play(loop, package, pair, record, mode='quest-board', scenario=route)
    host, guest = traces['host'], traces['guest']
    assert [row['step'] for row in host] == [row['step'] for row in guest] == ['prepared', 'embarked']
    assert host[-1] == guest[-1] and host[-1]['expedition']
    run = int(host[-1]['expedition'])
    assert loop.sql(f"SELECT pinned_inputs->>'scenario' FROM coop_expeditions WHERE id = {run}") == route
    assert loop.sql(f'SELECT count(*) FROM coop_expedition_members WHERE expedition_id = {run}') == '2'
    assert loop.sql("SELECT count(*) FROM quest_party_applications WHERE state = 'confirmed'") == '1'
    print('PASS two exported clients: recruitment, board preparation, one shared Ossuary Well run')

    solo = output / 'board-solo'
    solo.mkdir()
    email, password = f'quest-solo-{secrets.token_hex(6)}@example.test', secrets.token_urlsafe(20)
    player = int(loop.post('/auth/register', {'email': email, 'password': password})['accountId'])
    loop.sql(f"UPDATE accounts SET roles = array_append(roles, 'ADMIN') WHERE id = {player}")
    trace = play(loop, package, solo, record, mode='quest-solo', scenario=route, players={'host': (email, password, player)})
    assert [row['step'] for row in trace['host']] == ['prepared', 'embarked']
    assert loop.sql(f"""SELECT count(*) FROM command_log WHERE resource_type = 'expedition'
                        AND resource_id = '{player}' AND command::text LIKE '%{route}%'""") == '1'
    print('PASS exported solo client: prepared and embarked from the Ossuary Well paper')
    return {'party': traces, 'solo': trace}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('package', type=Path)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--record', action='store_true')
    parser.add_argument('--canto-v4', action='store_true', help='Verify the remaining seeded Canto I routes instead of the generic co-op fixture')
    parser.add_argument('--ossuary', action='store_true', help='Verify the shared Ossuary rope station with two exported clients')
    parser.add_argument('--quest-board', action='store_true', help='Verify party and solo embark from the live Quest Board')
    args = parser.parse_args()
    output = args.output.resolve()
    output.mkdir(parents=True, exist_ok=False)
    with socket.socket() as port:
        port.bind(('127.0.0.1', 0))
        os.environ['LUNA_STAGING_PORT'] = str(port.getsockname()[1])
    os.environ['LUNA_DB_PASSWORD'] = secrets.token_urlsafe(24)
    os.environ['LUNA_JWT_SECRET'] = base64.b64encode(secrets.token_bytes(32)).decode()
    import validate_online_loop as loop

    override = output / 'coop-compose.yml'
    override.write_text('services:\n  service:\n    environment:\n      LUNA_COOP_FIXTURE_SEED: "417"\n', encoding='utf-8')
    loop.COMPOSE[loop.COMPOSE.index('-p') + 1] = 'luna-dust-coop-' + secrets.token_hex(6)
    loop.COMPOSE.extend(['-f', str(override)])
    try:
        subprocess.run(loop.COMPOSE + ['up', '-d', '--build'], check=True)
        for _ in range(60):
            try:
                with urllib.request.urlopen(loop.URL + '/actuator/health', timeout=2):
                    break
            except OSError:
                time.sleep(1)
        else:
            raise RuntimeError('Isolated co-op staging did not start')
        package = args.package.resolve()
        if args.quest_board:
            report = quest_board(loop, package, output, args.record)
        elif args.ossuary:
            report = ossuary(loop, package, output, args.record)
        elif args.canto_v4:
            report = canto_v4(loop, package, output, args.record)
        else:
            report = reconcile(loop, play(loop, package, output, args.record, mode='coop'))
            print('PASS two packaged clients: joint, separate, later joint and two reconciled settlements')
        (output / 'summary.json').write_text(json.dumps(report, indent=2) + '\n', encoding='utf-8')
    finally:
        subprocess.run(loop.COMPOSE + ['down', '-v'], check=True)


if __name__ == '__main__':
    main()
